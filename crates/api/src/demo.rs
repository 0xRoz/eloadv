use axum::{
    Json,
    extract::{State, rejection::JsonRejection},
    http::{HeaderMap, HeaderValue, StatusCode, header},
    response::{IntoResponse, Response},
};
use cookie::{Cookie, SameSite};
use eloadv_core::{
    AuthDecision, ChannelView, CheckResult, ClientRequest, DEMO_REGION, DEMO_REGISTRATION,
    DomainError, LawyerRequest, PairStatus, PairingView, Scenario,
};
use serde::{Deserialize, Serialize};
use std::{
    collections::HashMap,
    fmt::Write,
    sync::{Arc, Mutex},
    time::{Duration, Instant, SystemTime, UNIX_EPOCH},
};
use subtle::ConstantTimeEq;

const SESSION_COOKIE: &str = "eloadv_demo";
const CSRF_HEADER: &str = "x-eloadv-csrf";
const SESSION_IDLE_SECONDS: u64 = 7200;
const MAX_SESSIONS: usize = 128;
const CHECKS_PER_MINUTE: u16 = 240;

#[derive(Clone)]
pub(crate) struct AppState {
    store: Arc<Mutex<Store>>,
    secure_cookie: bool,
}

struct Store {
    sessions: HashMap<String, Session>,
    check_window: Instant,
    check_count: u16,
}

impl AppState {
    pub(crate) fn new(secure_cookie: bool) -> Self {
        Self {
            store: Arc::new(Mutex::new(Store {
                sessions: HashMap::new(),
                check_window: Instant::now(),
                check_count: 0,
            })),
            secure_cookie,
        }
    }
}

impl Store {
    fn expire_sessions(&mut self, now: u64) {
        self.sessions
            .retain(|_, session| now.saturating_sub(session.last_activity) < SESSION_IDLE_SECONDS);
    }

    fn allow_check(&mut self) -> bool {
        if self.check_window.elapsed() >= Duration::from_secs(60) {
            self.check_window = Instant::now();
            self.check_count = 0;
        }
        if self.check_count >= CHECKS_PER_MINUTE {
            return false;
        }
        self.check_count += 1;
        true
    }
}

struct Session {
    role: Role,
    csrf: String,
    last_activity: u64,
    scenario: Scenario,
}

impl Session {
    fn new(now: u64) -> Result<Self, ApiError> {
        Ok(Self {
            role: Role::Lawyer,
            csrf: random_hex::<32>()?,
            last_activity: now,
            scenario: Scenario::default(),
        })
    }

    fn response(&self, now: u64) -> Response {
        let view = match self.role {
            Role::Lawyer => View::Lawyer {
                registration: DEMO_REGISTRATION,
                region: DEMO_REGION,
                channels: self.scenario.channels(),
                pairing: self.scenario.pairing_for_lawyer(now),
                requests: self.scenario.auth_for_lawyer(now),
            },
            Role::Client => View::Client {
                pairing: self.scenario.pair_status(now),
                requests: self.scenario.auth_for_client(now),
            },
        };
        Json(DemoResponse {
            mode: "demo",
            csrf: &self.csrf,
            view,
        })
        .into_response()
    }

    fn apply(&mut self, action: Action, now: u64) -> Result<(), ApiError> {
        if action.required_role().is_some_and(|role| role != self.role) {
            return Err(ApiError::forbidden());
        }

        match action {
            Action::SwitchRole { role } => self.role = role,
            Action::Reset => *self = Self::new(now)?,
            Action::AddChannel { number } => self.scenario.add_channel(&number)?,
            Action::ObserveChannel { channel_id } => {
                self.scenario.simulate_channel_observation(channel_id)?;
            }
            Action::AuthorizeChannel { channel_id } => {
                self.scenario.authorize_channel(channel_id)?
            }
            Action::SuspendChannel { channel_id } => self.scenario.suspend_channel(channel_id)?,
            Action::SuspendAllChannels => self.scenario.suspend_all_channels(),
            Action::CreateInvite => self.scenario.invite(random_hex::<8>()?, now)?,
            Action::RedeemInvite { code } => self.scenario.redeem(&code, now)?,
            Action::ApprovePairing => self.scenario.approve_pairing()?,
            Action::SuspendPairing => self.scenario.suspend_pairing()?,
            Action::RequestAuth { number } => {
                self.scenario.request_auth(&number, now)?;
            }
            Action::ObserveAuth {
                request_id,
                channel_id,
            } => {
                self.scenario
                    .simulate_auth_observation(request_id, channel_id, now)?;
            }
            Action::DecideAuth {
                request_id,
                decision,
            } => {
                self.scenario.decide_auth(request_id, decision, now)?;
            }
        }
        self.last_activity = now;
        Ok(())
    }
}

#[derive(Clone, Copy, PartialEq, Eq, Deserialize)]
#[serde(rename_all = "snake_case")]
pub(crate) enum Role {
    Lawyer,
    Client,
}

#[derive(Serialize)]
struct DemoResponse<'a> {
    mode: &'static str,
    csrf: &'a str,
    #[serde(flatten)]
    view: View<'a>,
}

#[derive(Serialize)]
#[serde(tag = "role", rename_all = "snake_case")]
enum View<'a> {
    Lawyer {
        registration: &'static str,
        region: &'static str,
        channels: Vec<ChannelView>,
        pairing: PairingView<'a>,
        requests: Vec<LawyerRequest>,
    },
    Client {
        pairing: PairStatus,
        requests: Vec<ClientRequest>,
    },
}

#[derive(Deserialize)]
#[serde(tag = "action", rename_all = "snake_case", deny_unknown_fields)]
pub(crate) enum Action {
    SwitchRole {
        role: Role,
    },
    Reset,
    AddChannel {
        number: String,
    },
    ObserveChannel {
        channel_id: u16,
    },
    AuthorizeChannel {
        channel_id: u16,
    },
    SuspendChannel {
        channel_id: u16,
    },
    SuspendAllChannels,
    CreateInvite,
    RedeemInvite {
        code: String,
    },
    ApprovePairing,
    SuspendPairing,
    RequestAuth {
        number: String,
    },
    ObserveAuth {
        request_id: u32,
        channel_id: u16,
    },
    DecideAuth {
        request_id: u32,
        decision: AuthDecision,
    },
}

impl Action {
    fn required_role(&self) -> Option<Role> {
        match self {
            Self::SwitchRole { .. } | Self::Reset => None,
            Self::RedeemInvite { .. } | Self::RequestAuth { .. } => Some(Role::Client),
            Self::AddChannel { .. }
            | Self::ObserveChannel { .. }
            | Self::AuthorizeChannel { .. }
            | Self::SuspendChannel { .. }
            | Self::SuspendAllChannels
            | Self::CreateInvite
            | Self::ApprovePairing
            | Self::SuspendPairing
            | Self::ObserveAuth { .. }
            | Self::DecideAuth { .. } => Some(Role::Lawyer),
        }
    }
}

#[derive(Deserialize)]
#[serde(deny_unknown_fields)]
pub(crate) struct CheckInput {
    registration: String,
    region: String,
    number: String,
}

#[derive(Serialize)]
struct CheckResponse {
    result: CheckResult,
}

pub(crate) async fn check(
    State(app): State<AppState>,
    headers: HeaderMap,
    payload: Result<Json<CheckInput>, JsonRejection>,
) -> Response {
    let result = |status, result| (status, Json(CheckResponse { result })).into_response();
    let Ok(mut store) = app.store.lock() else {
        return result(StatusCode::SERVICE_UNAVAILABLE, CheckResult::Unavailable);
    };
    if !store.allow_check() {
        return result(StatusCode::TOO_MANY_REQUESTS, CheckResult::Unavailable);
    }
    let Ok(Json(input)) = payload else {
        return result(StatusCode::BAD_REQUEST, CheckResult::Unavailable);
    };

    let now = now_seconds();
    store.expire_sessions(now);
    let outcome = match session_id(&headers) {
        Some(id) => {
            let Some(session) = store.sessions.get_mut(&id) else {
                return result(StatusCode::UNAUTHORIZED, CheckResult::Unavailable);
            };
            session.last_activity = now;
            session
                .scenario
                .check(&input.registration, &input.region, &input.number)
        }
        None => Scenario::default().check(&input.registration, &input.region, &input.number),
    };
    result(StatusCode::OK, outcome)
}

pub(crate) async fn demo_session(
    State(app): State<AppState>,
    headers: HeaderMap,
) -> Result<Response, ApiError> {
    let now = now_seconds();
    let mut store = app.store.lock().map_err(|_| ApiError::unavailable())?;
    store.expire_sessions(now);

    if let Some(session) = session_id(&headers).and_then(|id| store.sessions.get_mut(&id)) {
        session.last_activity = now;
        return Ok(session.response(now));
    }
    if store.sessions.len() >= MAX_SESSIONS {
        return Err(ApiError::new(
            StatusCode::SERVICE_UNAVAILABLE,
            "demo_busy",
            "O ambiente de demonstração atingiu o limite de sessões. Tente novamente mais tarde.",
        ));
    }

    let id = random_hex::<32>()?;
    let session = Session::new(now)?;
    let mut response = session.response(now);
    let cookie = Cookie::build((SESSION_COOKIE, id.as_str()))
        .http_only(true)
        .secure(app.secure_cookie)
        .same_site(SameSite::Strict)
        .path("/")
        .build();
    let value = HeaderValue::from_str(&cookie.to_string()).map_err(|_| ApiError::unavailable())?;
    response.headers_mut().insert(header::SET_COOKIE, value);
    store.sessions.insert(id, session);
    Ok(response)
}

pub(crate) async fn run_action(
    State(app): State<AppState>,
    headers: HeaderMap,
    payload: Result<Json<Action>, JsonRejection>,
) -> Result<Response, ApiError> {
    let now = now_seconds();
    let id = session_id(&headers).ok_or_else(ApiError::session_expired)?;
    let mut store = app.store.lock().map_err(|_| ApiError::unavailable())?;
    store.expire_sessions(now);
    let session = store
        .sessions
        .get_mut(&id)
        .ok_or_else(ApiError::session_expired)?;
    let csrf = headers
        .get(CSRF_HEADER)
        .map(HeaderValue::as_bytes)
        .unwrap_or_default();
    if !bool::from(session.csrf.as_bytes().ct_eq(csrf)) {
        return Err(ApiError::new(
            StatusCode::FORBIDDEN,
            "invalid_csrf",
            "Atualize a sessão antes de tentar novamente.",
        ));
    }
    let Json(action) = payload.map_err(|_| {
        ApiError::new(
            StatusCode::BAD_REQUEST,
            "invalid_input",
            "Confira os campos e tente novamente.",
        )
    })?;

    session.apply(action, now)?;
    Ok(session.response(now))
}

fn now_seconds() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap_or_default()
        .as_secs()
}

fn session_id(headers: &HeaderMap) -> Option<String> {
    headers
        .get_all(header::COOKIE)
        .iter()
        .filter_map(|value| value.to_str().ok())
        .flat_map(Cookie::split_parse)
        .filter_map(Result::ok)
        .find(|cookie| cookie.name() == SESSION_COOKIE && cookie.value().len() == 64)
        .map(|cookie| cookie.value().to_owned())
}

fn random_hex<const SIZE: usize>() -> Result<String, ApiError> {
    let mut bytes = [0; SIZE];
    getrandom::fill(&mut bytes).map_err(|_| ApiError::unavailable())?;
    let mut encoded = String::with_capacity(SIZE * 2);
    for byte in bytes {
        write!(&mut encoded, "{byte:02x}").expect("writing to String cannot fail");
    }
    Ok(encoded)
}

pub(crate) struct ApiError {
    status: StatusCode,
    details: ErrorDetails,
}

#[derive(Serialize)]
struct ErrorDetails {
    code: &'static str,
    message: &'static str,
}

#[derive(Serialize)]
struct ErrorResponse {
    error: ErrorDetails,
}

impl ApiError {
    fn new(status: StatusCode, code: &'static str, message: &'static str) -> Self {
        Self {
            status,
            details: ErrorDetails { code, message },
        }
    }

    fn forbidden() -> Self {
        Self::new(
            StatusCode::FORBIDDEN,
            "forbidden",
            "Esta ação pertence ao outro perfil da demo.",
        )
    }

    fn session_expired() -> Self {
        Self::new(
            StatusCode::UNAUTHORIZED,
            "session_expired",
            "A sessão terminou. Atualize para abrir um cenário.",
        )
    }

    fn unavailable() -> Self {
        Self::new(
            StatusCode::SERVICE_UNAVAILABLE,
            "unavailable",
            "A demo está indisponível no momento.",
        )
    }
}

impl IntoResponse for ApiError {
    fn into_response(self) -> Response {
        (
            self.status,
            Json(ErrorResponse {
                error: self.details,
            }),
        )
            .into_response()
    }
}

impl From<DomainError> for ApiError {
    fn from(error: DomainError) -> Self {
        use DomainError::*;
        let (status, code, message) = match error {
            InvalidPhone => (
                StatusCode::BAD_REQUEST,
                "invalid_phone",
                "Informe um número da demo no formato +55 (00) 00000-0001.",
            ),
            ChannelExists => (
                StatusCode::CONFLICT,
                "channel_exists",
                "Esse canal já está cadastrado no cenário.",
            ),
            ChannelMissing => (
                StatusCode::NOT_FOUND,
                "channel_missing",
                "O canal não está disponível.",
            ),
            InvalidTransition => (
                StatusCode::CONFLICT,
                "invalid_transition",
                "A ação não está disponível no estado atual. Atualize a sessão.",
            ),
            CapacityReached => (
                StatusCode::CONFLICT,
                "capacity_reached",
                "O cenário atingiu o limite. Reinicie a demo para continuar.",
            ),
            InviteInvalid => (
                StatusCode::BAD_REQUEST,
                "invite_invalid",
                "O código é inválido ou expirou. Solicite um novo convite.",
            ),
            PairingRequired => (
                StatusCode::FORBIDDEN,
                "pairing_required",
                "Conclua o pareamento antes de solicitar Auth.",
            ),
            RequestMissing => (
                StatusCode::NOT_FOUND,
                "request_missing",
                "A solicitação não está disponível.",
            ),
            RequestClosed => (
                StatusCode::CONFLICT,
                "request_closed",
                "Esta solicitação já foi encerrada ou expirou.",
            ),
            EvidenceMissing => (
                StatusCode::CONFLICT,
                "evidence_missing",
                "Conclua a verificação simulada do canal para continuar.",
            ),
        };
        Self::new(status, code, message)
    }
}
