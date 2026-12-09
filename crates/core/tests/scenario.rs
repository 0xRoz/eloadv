use eloadv_core::{AuthDecision, AuthStatus, CheckResult, DomainError, PairStatus, Scenario};

const FIRST_NUMBER: &str = "+55 (00) 00000-0001";
const SECOND_NUMBER: &str = "+55 (00) 00000-0002";
const TEST_INVITE: &str = "convite-ficticio";

fn paired_scenario() -> Scenario {
    let mut scenario = Scenario::default();
    scenario.invite(TEST_INVITE.into(), 10).unwrap();
    scenario.redeem(TEST_INVITE, 11).unwrap();
    scenario.approve_pairing().unwrap();
    scenario
}

#[test]
fn check_uses_the_current_authorized_registry() {
    let mut scenario = Scenario::default();
    let check = |scenario: &Scenario| scenario.check("demo-1001", "sp", SECOND_NUMBER);
    assert_eq!(check(&scenario), CheckResult::Unconfirmed);
    scenario.add_channel(SECOND_NUMBER).unwrap();
    assert_eq!(
        scenario.authorize_channel(2),
        Err(DomainError::EvidenceMissing)
    );
    assert_eq!(check(&scenario), CheckResult::Unconfirmed);
    scenario.simulate_channel_observation(2).unwrap();
    assert_eq!(check(&scenario), CheckResult::Unconfirmed);
    scenario.authorize_channel(2).unwrap();
    assert_eq!(check(&scenario), CheckResult::Authorized);
    scenario.suspend_channel(2).unwrap();
    assert_eq!(check(&scenario), CheckResult::Unconfirmed);
    assert_eq!(
        scenario.check("DEMO-1001", "SP", FIRST_NUMBER),
        CheckResult::Authorized
    );
    scenario.suspend_all_channels();
    assert_eq!(
        scenario.check("DEMO-1001", "SP", FIRST_NUMBER),
        CheckResult::Unconfirmed
    );
}

#[test]
fn check_returns_unconfirmed_for_unknown_demo_registration_and_unavailable_for_invalid_input() {
    let scenario = Scenario::default();
    assert_eq!(
        scenario.check("DEMO-9999", "SP", FIRST_NUMBER),
        CheckResult::Unconfirmed
    );
    assert_eq!(
        scenario.check("DEMO-1001", "RJ", FIRST_NUMBER),
        CheckResult::Unconfirmed
    );
    assert_eq!(
        scenario.check("sem-prefixo", "SP", FIRST_NUMBER),
        CheckResult::Unavailable
    );
    assert_eq!(
        scenario.check("DEMO-1001", "SP", "número inválido"),
        CheckResult::Unavailable
    );
}

#[test]
fn invitation_expires_and_can_be_redeemed_only_once() {
    let mut scenario = Scenario::default();
    assert_eq!(
        scenario.request_auth(FIRST_NUMBER, 10),
        Err(DomainError::PairingRequired)
    );
    scenario.invite(TEST_INVITE.into(), 10).unwrap();
    assert_eq!(
        scenario.redeem(TEST_INVITE, 610),
        Err(DomainError::InviteInvalid)
    );
    scenario.invite(TEST_INVITE.into(), 700).unwrap();
    scenario.redeem(TEST_INVITE, 701).unwrap();
    assert_eq!(scenario.pair_status(701), PairStatus::AwaitingApproval);
    assert_eq!(
        scenario.redeem(TEST_INVITE, 702),
        Err(DomainError::InviteInvalid)
    );
    assert_eq!(
        scenario.request_auth(FIRST_NUMBER, 702),
        Err(DomainError::PairingRequired)
    );
    scenario.approve_pairing().unwrap();
    assert_eq!(scenario.pair_status(702), PairStatus::Paired);
}

#[test]
fn invitation_is_invalidated_after_the_attempt_limit() {
    let mut scenario = Scenario::default();
    scenario.invite(TEST_INVITE.into(), 100).unwrap();
    for _ in 0..5 {
        assert_eq!(
            scenario.redeem("outro-convite", 101),
            Err(DomainError::InviteInvalid)
        );
    }
    assert_eq!(scenario.pair_status(101), PairStatus::Unpaired);
    assert_eq!(
        scenario.redeem(TEST_INVITE, 102),
        Err(DomainError::InviteInvalid)
    );
}

#[test]
fn matching_evidence_produces_a_temporary_footprint_and_consumes_the_request() {
    let mut scenario = paired_scenario();
    let id = scenario.request_auth(FIRST_NUMBER, 30).unwrap();
    assert_eq!(
        scenario.decide_auth(id, AuthDecision::Approve, 31),
        Err(DomainError::EvidenceMissing)
    );
    scenario.simulate_auth_observation(id, 1, 32).unwrap();
    scenario.decide_auth(id, AuthDecision::Approve, 33).unwrap();
    let response = &scenario.auth_for_client(33)[0];
    assert_eq!(response.status, AuthStatus::Confirmed);
    let footprint = response.footprint.as_ref().unwrap();
    assert_eq!(footprint.number, FIRST_NUMBER);
    assert_eq!(footprint.approved_at, 33);
    assert_eq!(footprint.valid_until, 330);
    assert_eq!(
        scenario.decide_auth(id, AuthDecision::Reject, 34),
        Err(DomainError::RequestClosed)
    );
    let expired = &scenario.auth_for_client(330)[0];
    assert_eq!(expired.status, AuthStatus::Expired);
    assert!(expired.footprint.is_none());
}

#[test]
fn divergent_and_rejected_requests_disclose_no_footprint() {
    let mut scenario = paired_scenario();
    let divergent = scenario.request_auth(SECOND_NUMBER, 30).unwrap();
    scenario
        .simulate_auth_observation(divergent, 1, 31)
        .unwrap();
    assert_eq!(
        scenario.decide_auth(divergent, AuthDecision::Approve, 32),
        Err(DomainError::RequestClosed)
    );
    let rejected = scenario.request_auth(FIRST_NUMBER, 33).unwrap();
    scenario
        .decide_auth(rejected, AuthDecision::Reject, 34)
        .unwrap();

    let responses = scenario.auth_for_client(35);
    assert_eq!(responses[0].status, AuthStatus::Rejected);
    assert_eq!(responses[1].status, AuthStatus::Inconclusive);
    assert!(responses.iter().all(|request| request.footprint.is_none()));
}

#[test]
fn reauthorizing_a_suspended_channel_cannot_reuse_previous_evidence() {
    let mut scenario = paired_scenario();
    let id = scenario.request_auth(FIRST_NUMBER, 30).unwrap();
    scenario.simulate_auth_observation(id, 1, 31).unwrap();
    scenario.suspend_channel(1).unwrap();
    scenario.simulate_channel_observation(1).unwrap();
    scenario.authorize_channel(1).unwrap();

    assert_eq!(
        scenario.decide_auth(id, AuthDecision::Approve, 35),
        Err(DomainError::RequestClosed)
    );
    assert_eq!(
        scenario.auth_for_client(35)[0].status,
        AuthStatus::Inconclusive
    );
}

#[test]
fn replacing_pairing_invalidates_existing_footprint() {
    let mut scenario = paired_scenario();
    let id = scenario.request_auth(FIRST_NUMBER, 30).unwrap();
    scenario.simulate_auth_observation(id, 1, 31).unwrap();
    scenario.decide_auth(id, AuthDecision::Approve, 32).unwrap();
    scenario.suspend_pairing().unwrap();
    scenario.invite(TEST_INVITE.into(), 33).unwrap();
    scenario.redeem(TEST_INVITE, 34).unwrap();
    scenario.approve_pairing().unwrap();

    let response = &scenario.auth_for_client(35)[0];
    assert_eq!(response.status, AuthStatus::Inconclusive);
    assert!(response.footprint.is_none());
}
