use super::{DemoPhone, DomainError, Pairing, Scenario};
use serde::{Deserialize, Serialize};

const REQUEST_LIFETIME_SECONDS: u64 = 300;
const MAX_REQUESTS: usize = 32;

#[derive(Debug, Clone, Copy, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum AuthDecision {
    Approve,
    Reject,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
#[serde(rename_all = "snake_case")]
pub enum AuthStatus {
    Pending,
    Confirmed,
    Rejected,
    Expired,
    Inconclusive,
}

pub(super) struct AuthRequest {
    id: u32,
    phone: DemoPhone,
    pairing_version: u32,
    created_at: u64,
    expires_at: u64,
    observed_revision: Option<u32>,
    resolution: Option<Resolution>,
}

enum Resolution {
    Confirmed { approved_at: u64 },
    Rejected,
    Inconclusive,
}

#[derive(Debug, Serialize)]
pub struct LawyerRequest {
    pub id: u32,
    pub number: String,
    pub status: AuthStatus,
    pub created_at: u64,
    pub expires_at: u64,
    pub channel_observed: bool,
}

#[derive(Debug, Serialize)]
pub struct ClientRequest {
    pub id: u32,
    pub status: AuthStatus,
    pub created_at: u64,
    pub expires_at: u64,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub footprint: Option<Footprint>,
}

#[derive(Debug, Serialize)]
pub struct Footprint {
    pub number: String,
    pub platform: &'static str,
    pub approved_at: u64,
    pub valid_until: u64,
}

impl Scenario {
    pub fn request_auth(&mut self, number: &str, now: u64) -> Result<u32, DomainError> {
        if !matches!(self.pairing, Pairing::Paired) {
            return Err(DomainError::PairingRequired);
        }
        let phone = DemoPhone::parse(number)?;
        if self.requests.len() >= MAX_REQUESTS {
            return Err(DomainError::CapacityReached);
        }

        let id = self.requests.len() as u32 + 1;
        self.requests.push(AuthRequest {
            id,
            phone,
            pairing_version: self.pairing_version,
            created_at: now,
            expires_at: now.saturating_add(REQUEST_LIFETIME_SECONDS),
            observed_revision: None,
            resolution: None,
        });
        Ok(id)
    }

    pub fn simulate_auth_observation(
        &mut self,
        request_id: u32,
        source_channel_id: u16,
        now: u64,
    ) -> Result<(), DomainError> {
        let index = self.pending_request_index(request_id, now)?;
        if self.requests[index].observed_revision.is_some() {
            return Err(DomainError::InvalidTransition);
        }

        let channel = self
            .authorized_channel(DemoPhone(source_channel_id))
            .ok_or(DomainError::EvidenceMissing)?;
        if channel.phone == self.requests[index].phone {
            self.requests[index].observed_revision = Some(channel.revision);
        } else {
            self.requests[index].resolution = Some(Resolution::Inconclusive);
        }
        Ok(())
    }

    pub fn decide_auth(
        &mut self,
        request_id: u32,
        decision: AuthDecision,
        now: u64,
    ) -> Result<(), DomainError> {
        let index = self.pending_request_index(request_id, now)?;
        let resolution = match decision {
            AuthDecision::Approve if self.observation_current(&self.requests[index]) => {
                Resolution::Confirmed { approved_at: now }
            }
            AuthDecision::Approve => return Err(DomainError::EvidenceMissing),
            AuthDecision::Reject => Resolution::Rejected,
        };
        self.requests[index].resolution = Some(resolution);
        Ok(())
    }

    pub fn auth_for_lawyer(&self, now: u64) -> Vec<LawyerRequest> {
        self.requests
            .iter()
            .rev()
            .map(|request| LawyerRequest {
                id: request.id,
                number: request.phone.to_string(),
                status: self.request_status(request, now),
                created_at: request.created_at,
                expires_at: request.expires_at,
                channel_observed: self.observation_current(request),
            })
            .collect()
    }

    pub fn auth_for_client(&self, now: u64) -> Vec<ClientRequest> {
        self.requests
            .iter()
            .rev()
            .map(|request| {
                let status = self.request_status(request, now);
                let footprint = match (&request.resolution, status) {
                    (Some(Resolution::Confirmed { approved_at }), AuthStatus::Confirmed) => {
                        Some(Footprint {
                            number: request.phone.to_string(),
                            platform: "WhatsApp",
                            approved_at: *approved_at,
                            valid_until: request.expires_at,
                        })
                    }
                    _ => None,
                };
                ClientRequest {
                    id: request.id,
                    status,
                    created_at: request.created_at,
                    expires_at: request.expires_at,
                    footprint,
                }
            })
            .collect()
    }

    fn pending_request_index(&self, id: u32, now: u64) -> Result<usize, DomainError> {
        let index = self
            .requests
            .iter()
            .position(|request| request.id == id)
            .ok_or(DomainError::RequestMissing)?;
        if self.request_status(&self.requests[index], now) != AuthStatus::Pending {
            return Err(DomainError::RequestClosed);
        }
        Ok(index)
    }

    fn request_status(&self, request: &AuthRequest, now: u64) -> AuthStatus {
        match request.resolution {
            Some(Resolution::Rejected) => return AuthStatus::Rejected,
            Some(Resolution::Inconclusive) => return AuthStatus::Inconclusive,
            _ => {}
        }
        if now >= request.expires_at {
            return AuthStatus::Expired;
        }
        if !matches!(self.pairing, Pairing::Paired)
            || self.pairing_version != request.pairing_version
            || (request.observed_revision.is_some() && !self.observation_current(request))
        {
            return AuthStatus::Inconclusive;
        }
        match request.resolution {
            Some(Resolution::Confirmed { .. }) => AuthStatus::Confirmed,
            _ => AuthStatus::Pending,
        }
    }

    fn observation_current(&self, request: &AuthRequest) -> bool {
        request.observed_revision.is_some_and(|revision| {
            self.authorized_channel(request.phone)
                .is_some_and(|channel| channel.revision == revision)
        })
    }
}
