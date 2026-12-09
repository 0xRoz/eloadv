use axum::{
    Router,
    body::{Body, to_bytes},
    http::{Request, StatusCode, header},
    response::Response,
};
use eloadv_api::router;
use serde_json::{Value, json};
use tower::ServiceExt;

const PHONE: &str = "+55 (00) 00000-0001";
const OTHER_PHONE: &str = "+55 (00) 00000-0002";

struct DemoBrowser {
    cookie: String,
    csrf: String,
}

async fn send(app: &Router, request: Request<Body>) -> Response {
    app.clone().oneshot(request).await.unwrap()
}

async fn json_body(response: Response) -> Value {
    let body = to_bytes(response.into_body(), 65_536).await.unwrap();
    serde_json::from_slice(&body).unwrap()
}

async fn new_browser(app: &Router) -> DemoBrowser {
    let response = send(
        app,
        Request::get("/api/v1/demo").body(Body::empty()).unwrap(),
    )
    .await;
    assert_eq!(response.status(), StatusCode::OK);
    let cookie = response.headers()[header::SET_COOKIE].to_str().unwrap();
    assert!(cookie.contains("HttpOnly"));
    assert!(cookie.contains("SameSite=Strict"));
    let cookie = cookie.split(';').next().unwrap().to_owned();
    let state = json_body(response).await;
    assert_eq!(state["mode"], "demo");
    assert_eq!(state["role"], "lawyer");
    DemoBrowser {
        cookie,
        csrf: state["csrf"].as_str().unwrap().to_owned(),
    }
}

async fn check(app: &Router, browser: Option<&DemoBrowser>, registration: &str) -> Response {
    let mut request =
        Request::post("/api/v1/check").header(header::CONTENT_TYPE, "application/json");
    if let Some(browser) = browser {
        request = request.header(header::COOKIE, &browser.cookie);
    }
    send(
        app,
        request
            .body(Body::from(
                json!({ "registration": registration, "region": "SP", "number": PHONE })
                    .to_string(),
            ))
            .unwrap(),
    )
    .await
}

async fn action(app: &Router, browser: &DemoBrowser, payload: Value) -> Response {
    send(
        app,
        Request::post("/api/v1/demo/actions")
            .header(header::CONTENT_TYPE, "application/json")
            .header(header::COOKIE, &browser.cookie)
            .header("X-Eloadv-CSRF", &browser.csrf)
            .body(Body::from(payload.to_string()))
            .unwrap(),
    )
    .await
}

async fn apply(app: &Router, browser: &DemoBrowser, payload: Value) -> Value {
    let response = action(app, browser, payload).await;
    assert_eq!(response.status(), StatusCode::OK);
    json_body(response).await
}

async fn switch(app: &Router, browser: &DemoBrowser, role: &str) -> Value {
    apply(
        app,
        browser,
        json!({ "action": "switch_role", "role": role }),
    )
    .await
}

async fn pair(app: &Router, browser: &DemoBrowser) {
    let invite = apply(app, browser, json!({ "action": "create_invite" })).await;
    let code = &invite["pairing"]["invitation"]["code"];
    let client = switch(app, browser, "client").await;
    assert_eq!(client["pairing"], "invited");
    assert!(client.get("channels").is_none());
    assert!(client.get("registration").is_none());
    apply(
        app,
        browser,
        json!({ "action": "redeem_invite", "code": code }),
    )
    .await;
    switch(app, browser, "lawyer").await;
    let lawyer = apply(app, browser, json!({ "action": "approve_pairing" })).await;
    assert_eq!(lawyer["pairing"]["status"], "paired");
}

#[tokio::test]
async fn public_check_discloses_only_the_result_and_respects_session_isolation() {
    let app = router(false);
    let guest = check(&app, None, "DEMO-1001").await;
    assert!(guest.headers().get(header::SET_COOKIE).is_none());
    assert_eq!(json_body(guest).await, json!({ "result": "authorized" }));
    assert_eq!(
        json_body(check(&app, None, "DEMO-9999").await).await,
        json!({ "result": "unconfirmed" })
    );
    assert_eq!(
        json_body(check(&app, None, "inválida").await).await,
        json!({ "result": "unavailable" })
    );

    let first = new_browser(&app).await;
    let second = new_browser(&app).await;
    apply(
        &app,
        &first,
        json!({ "action": "suspend_channel", "channel_id": 1 }),
    )
    .await;
    assert_eq!(
        json_body(check(&app, Some(&first), "DEMO-1001").await).await,
        json!({ "result": "unconfirmed" })
    );
    assert_eq!(
        json_body(check(&app, Some(&second), "DEMO-1001").await).await,
        json!({ "result": "authorized" })
    );

    let restarted = router(false);
    let stale = check(&restarted, Some(&first), "DEMO-1001").await;
    assert_eq!(stale.status(), StatusCode::UNAUTHORIZED);
    assert_eq!(json_body(stale).await, json!({ "result": "unavailable" }));
}

#[tokio::test]
async fn demo_actions_require_right_role_and_csrf() {
    let app = router(true);
    let secure = send(
        &app,
        Request::get("/api/v1/demo").body(Body::empty()).unwrap(),
    )
    .await;
    assert!(
        secure.headers()[header::SET_COOKIE]
            .to_str()
            .unwrap()
            .contains("; Secure")
    );
    let browser = new_browser(&app).await;
    let stale = DemoBrowser {
        cookie: browser.cookie.clone(),
        csrf: "invalid".into(),
    };
    let response = action(&app, &stale, json!({ "action": "suspend_all_channels" })).await;
    assert_eq!(response.status(), StatusCode::FORBIDDEN);
    assert_eq!(json_body(response).await["error"]["code"], "invalid_csrf");

    switch(&app, &browser, "client").await;
    let forbidden = action(&app, &browser, json!({ "action": "suspend_all_channels" })).await;
    assert_eq!(forbidden.status(), StatusCode::FORBIDDEN);
    let unpaired = action(
        &app,
        &browser,
        json!({ "action": "request_auth", "number": PHONE }),
    )
    .await;
    assert_eq!(unpaired.status(), StatusCode::FORBIDDEN);
    assert_eq!(
        json_body(unpaired).await["error"]["code"],
        "pairing_required"
    );
}

#[tokio::test]
async fn auth_returns_a_footprint_only_for_the_current_matching_channel() {
    let app = router(false);
    let browser = new_browser(&app).await;
    pair(&app, &browser).await;
    switch(&app, &browser, "client").await;
    let state = apply(
        &app,
        &browser,
        json!({ "action": "request_auth", "number": PHONE }),
    )
    .await;
    let id = &state["requests"][0]["id"];
    assert!(state["requests"][0].get("footprint").is_none());
    switch(&app, &browser, "lawyer").await;
    let early = action(
        &app,
        &browser,
        json!({ "action": "decide_auth", "request_id": id, "decision": "approve" }),
    )
    .await;
    assert_eq!(early.status(), StatusCode::CONFLICT);
    apply(
        &app,
        &browser,
        json!({ "action": "observe_auth", "request_id": id, "channel_id": 1 }),
    )
    .await;

    let approval = json!({ "action": "decide_auth", "request_id": id, "decision": "approve" });
    let duplicate = approval.clone();
    let (first, second) = tokio::join!(
        action(&app, &browser, approval),
        action(&app, &browser, duplicate)
    );
    let mut statuses = [first.status(), second.status()];
    statuses.sort();
    assert_eq!(statuses, [StatusCode::OK, StatusCode::CONFLICT]);

    let confirmed = switch(&app, &browser, "client").await;
    assert_eq!(confirmed["requests"][0]["status"], "confirmed");
    assert_eq!(confirmed["requests"][0]["footprint"]["number"], PHONE);
    let divergent = apply(
        &app,
        &browser,
        json!({ "action": "request_auth", "number": OTHER_PHONE }),
    )
    .await;
    let divergent_id = &divergent["requests"][0]["id"];
    switch(&app, &browser, "lawyer").await;
    apply(
        &app,
        &browser,
        json!({ "action": "observe_auth", "request_id": divergent_id, "channel_id": 1 }),
    )
    .await;
    let inconclusive = switch(&app, &browser, "client").await;
    assert_eq!(inconclusive["requests"][0]["status"], "inconclusive");
    assert!(inconclusive["requests"][0].get("number").is_none());
    assert!(inconclusive["requests"][0].get("footprint").is_none());
}

#[tokio::test]
async fn check_keeps_the_result_shape_when_rate_limited() {
    let app = router(false);
    for _ in 0..240 {
        assert_eq!(
            check(&app, None, "DEMO-1001").await.status(),
            StatusCode::OK
        );
    }
    let limited = check(&app, None, "DEMO-1001").await;
    assert_eq!(limited.status(), StatusCode::TOO_MANY_REQUESTS);
    assert_eq!(json_body(limited).await, json!({ "result": "unavailable" }));
}

#[tokio::test]
async fn reset_rotates_csrf_and_restores_the_initial_scenario() {
    let app = router(false);
    let browser = new_browser(&app).await;
    apply(&app, &browser, json!({ "action": "suspend_all_channels" })).await;
    let state = apply(&app, &browser, json!({ "action": "reset" })).await;
    assert_eq!(state["channels"][0]["status"], "authorized");
    assert_ne!(state["csrf"].as_str().unwrap(), browser.csrf);
    let stale = action(&app, &browser, json!({ "action": "suspend_all_channels" })).await;
    assert_eq!(stale.status(), StatusCode::FORBIDDEN);
}
