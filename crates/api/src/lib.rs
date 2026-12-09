mod demo;

use axum::{
    Router,
    extract::DefaultBodyLimit,
    http::{HeaderValue, header},
    middleware,
    response::{Html, IntoResponse, Response},
    routing::{get, post},
};
use demo::{AppState, check, demo_session, run_action};

pub fn router(secure_cookie: bool) -> Router {
    Router::new()
        .route("/", get(index))
        .route("/assets/eloadv.css", get(stylesheet))
        .route("/assets/eloadv.js", get(script))
        .route("/healthz", get(|| async { "ok" }))
        .route("/api/v1/check", post(check))
        .route("/api/v1/demo", get(demo_session))
        .route("/api/v1/demo/actions", post(run_action))
        .layer(DefaultBodyLimit::max(4096))
        .layer(middleware::map_response(security_headers))
        .with_state(AppState::new(secure_cookie))
}

async fn index() -> Html<&'static str> {
    Html(include_str!("../../../apps/web/index.html"))
}

async fn stylesheet() -> impl IntoResponse {
    (
        [(header::CONTENT_TYPE, "text/css; charset=utf-8")],
        include_str!("../../../apps/web/eloadv.css"),
    )
}

async fn script() -> impl IntoResponse {
    (
        [(header::CONTENT_TYPE, "text/javascript; charset=utf-8")],
        include_str!("../../../apps/web/eloadv.js"),
    )
}

async fn security_headers(mut response: Response) -> Response {
    let headers = response.headers_mut();
    headers.insert(header::CACHE_CONTROL, HeaderValue::from_static("no-store"));
    headers.insert(
        header::REFERRER_POLICY,
        HeaderValue::from_static("no-referrer"),
    );
    headers.insert(
        header::X_CONTENT_TYPE_OPTIONS,
        HeaderValue::from_static("nosniff"),
    );
    headers.insert(
        header::CONTENT_SECURITY_POLICY,
        HeaderValue::from_static(
            "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; \
             connect-src 'self'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'",
        ),
    );
    response
}
