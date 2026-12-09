mod auth;

use auth::AuthRequest;
pub use auth::{AuthDecision, AuthStatus, ClientRequest, LawyerRequest};
use serde::Serialize;
use std::fmt;

pub const DEMO_REGISTRATION: &str = "DEMO-1001";
pub const DEMO_REGION: &str = "SP";
const DEMO_PHONE_PREFIX: &str = "550000000";
const INVITE_LIFETIME_SECONDS: u64 = 600;
const INVITE_ATTEMPTS: u8 = 5;
const MAX_CHANNELS: usize = 12;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
struct DemoPhone(u16);

impl DemoPhone {
    fn parse(input: &str) -> Result<Self, DomainError> {
        if input.len() > 32
            || !input.bytes().all(|byte| {
                byte.is_ascii_digit() || matches!(byte, b'+' | b' ' | b'(' | b')' | b'-')
            })
        {
            return Err(DomainError::InvalidPhone);
        }

        let digits: String = input.chars().filter(char::is_ascii_digit).collect();
        let suffix = digits
            .strip_prefix(DEMO_PHONE_PREFIX)
            .filter(|suffix| suffix.len() == 4)
            .ok_or(DomainError::InvalidPhone)?;

        suffix
            .parse()
            .map(Self)
            .map_err(|_| DomainError::InvalidPhone)
    }
}

impl fmt::Display for DemoPhone {
    fn fmt(&self, formatter: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(formatter, "+55 (00) 00000-{:04}", self.0)
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum DomainError {
    InvalidPhone,
    ChannelExists,
    ChannelMissing,
    InvalidTransition,
    CapacityReached,
    InviteInvalid,
    PairingRequired,
    RequestMissing,
    RequestClosed,
    EvidenceMissing,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
#[serde(rename_all = "snake_case")]
pub enum CheckResult {
    Authorized,
    Unconfirmed,
    Unavailable,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
#[serde(rename_all = "snake_case")]
pub enum ChannelStatus {
    Pending,
    Observed,
    Authorized,
    Suspended,
}

struct Channel {
    phone: DemoPhone,
    status: ChannelStatus,
    revision: u32,
}

#[derive(Debug, Serialize)]
pub struct ChannelView {
    pub id: u16,
    pub number: String,
    pub status: ChannelStatus,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
#[serde(rename_all = "snake_case")]
pub enum PairStatus {
    Unpaired,
    Invited,
    AwaitingApproval,
    Paired,
    Suspended,
}

enum Pairing {
    Unpaired,
    Invited(Invitation),
    AwaitingApproval,
    Paired,
    Suspended,
}

struct Invitation {
    code: String,
    expires_at: u64,
    attempts_left: u8,
}

#[derive(Debug, Serialize)]
pub struct PairingView<'a> {
    pub status: PairStatus,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub invitation: Option<InvitationView<'a>>,
}

#[derive(Debug, Serialize)]
pub struct InvitationView<'a> {
    pub code: &'a str,
    pub expires_at: u64,
}

pub struct Scenario {
    channels: Vec<Channel>,
    pairing: Pairing,
    pairing_version: u32,
    requests: Vec<AuthRequest>,
}

impl Default for Scenario {
    fn default() -> Self {
        Self {
            channels: vec![Channel {
                phone: DemoPhone(1),
                status: ChannelStatus::Authorized,
                revision: 1,
            }],
            pairing: Pairing::Unpaired,
            pairing_version: 0,
            requests: Vec::new(),
        }
    }
}

impl Scenario {
    pub fn check(&self, registration: &str, region: &str, number: &str) -> CheckResult {
        const REGIONS: [&str; 27] = [
            "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA",
            "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO",
        ];

        let registration = registration.trim().to_ascii_uppercase();
        let region = region.trim().to_ascii_uppercase();
        let valid_registration = registration.strip_prefix("DEMO-").is_some_and(|suffix| {
            suffix.len() == 4 && suffix.bytes().all(|byte| byte.is_ascii_digit())
        });
        let Ok(phone) = DemoPhone::parse(number) else {
            return CheckResult::Unavailable;
        };

        if !valid_registration || !REGIONS.contains(&region.as_str()) {
            return CheckResult::Unavailable;
        }

        if registration == DEMO_REGISTRATION
            && region == DEMO_REGION
            && self.authorized_channel(phone).is_some()
        {
            CheckResult::Authorized
        } else {
            CheckResult::Unconfirmed
        }
    }

    pub fn channels(&self) -> Vec<ChannelView> {
        self.channels
            .iter()
            .map(|channel| ChannelView {
                id: channel.phone.0,
                number: channel.phone.to_string(),
                status: channel.status,
            })
            .collect()
    }

    pub fn add_channel(&mut self, number: &str) -> Result<(), DomainError> {
        let phone = DemoPhone::parse(number)?;
        if self.channels.iter().any(|channel| channel.phone == phone) {
            return Err(DomainError::ChannelExists);
        }
        if self.channels.len() >= MAX_CHANNELS {
            return Err(DomainError::CapacityReached);
        }
        self.channels.push(Channel {
            phone,
            status: ChannelStatus::Pending,
            revision: 0,
        });
        Ok(())
    }

    pub fn simulate_channel_observation(&mut self, id: u16) -> Result<(), DomainError> {
        let channel = self.channel_mut(id)?;
        if !matches!(
            channel.status,
            ChannelStatus::Pending | ChannelStatus::Suspended
        ) {
            return Err(DomainError::InvalidTransition);
        }
        channel.status = ChannelStatus::Observed;
        Ok(())
    }

    pub fn authorize_channel(&mut self, id: u16) -> Result<(), DomainError> {
        let channel = self.channel_mut(id)?;
        if channel.status != ChannelStatus::Observed {
            return Err(DomainError::EvidenceMissing);
        }
        channel.status = ChannelStatus::Authorized;
        channel.revision += 1;
        Ok(())
    }

    pub fn suspend_channel(&mut self, id: u16) -> Result<(), DomainError> {
        self.channel_mut(id)?.suspend();
        Ok(())
    }

    pub fn suspend_all_channels(&mut self) {
        for channel in &mut self.channels {
            channel.suspend();
        }
    }

    fn authorized_channel(&self, phone: DemoPhone) -> Option<&Channel> {
        self.channels
            .iter()
            .find(|channel| channel.phone == phone && channel.status == ChannelStatus::Authorized)
    }

    fn channel_mut(&mut self, id: u16) -> Result<&mut Channel, DomainError> {
        self.channels
            .iter_mut()
            .find(|channel| channel.phone.0 == id)
            .ok_or(DomainError::ChannelMissing)
    }

    pub fn pair_status(&self, now: u64) -> PairStatus {
        match &self.pairing {
            Pairing::Unpaired => PairStatus::Unpaired,
            Pairing::Invited(invite) if now < invite.expires_at => PairStatus::Invited,
            Pairing::Invited(_) => PairStatus::Unpaired,
            Pairing::AwaitingApproval => PairStatus::AwaitingApproval,
            Pairing::Paired => PairStatus::Paired,
            Pairing::Suspended => PairStatus::Suspended,
        }
    }

    pub fn pairing_for_lawyer(&self, now: u64) -> PairingView<'_> {
        let invitation = match &self.pairing {
            Pairing::Invited(invite) if now < invite.expires_at => Some(InvitationView {
                code: &invite.code,
                expires_at: invite.expires_at,
            }),
            _ => None,
        };

        PairingView {
            status: self.pair_status(now),
            invitation,
        }
    }

    pub fn invite(&mut self, code: String, now: u64) -> Result<(), DomainError> {
        if matches!(self.pairing, Pairing::Paired) {
            return Err(DomainError::InvalidTransition);
        }
        self.pairing = Pairing::Invited(Invitation {
            code,
            expires_at: now.saturating_add(INVITE_LIFETIME_SECONDS),
            attempts_left: INVITE_ATTEMPTS,
        });
        Ok(())
    }

    pub fn redeem(&mut self, code: &str, now: u64) -> Result<(), DomainError> {
        let Pairing::Invited(invite) = &mut self.pairing else {
            return Err(DomainError::InviteInvalid);
        };
        if now >= invite.expires_at {
            self.pairing = Pairing::Unpaired;
            return Err(DomainError::InviteInvalid);
        }
        if !invite.code.eq_ignore_ascii_case(code.trim()) {
            invite.attempts_left -= 1;
            if invite.attempts_left == 0 {
                self.pairing = Pairing::Unpaired;
            }
            return Err(DomainError::InviteInvalid);
        }
        self.pairing = Pairing::AwaitingApproval;
        Ok(())
    }

    pub fn approve_pairing(&mut self) -> Result<(), DomainError> {
        if !matches!(self.pairing, Pairing::AwaitingApproval) {
            return Err(DomainError::InvalidTransition);
        }
        self.pairing = Pairing::Paired;
        self.pairing_version += 1;
        Ok(())
    }

    pub fn suspend_pairing(&mut self) -> Result<(), DomainError> {
        if !matches!(self.pairing, Pairing::Paired | Pairing::AwaitingApproval) {
            return Err(DomainError::InvalidTransition);
        }
        self.pairing = Pairing::Suspended;
        Ok(())
    }
}

impl Channel {
    fn suspend(&mut self) {
        if self.status != ChannelStatus::Suspended {
            self.status = ChannelStatus::Suspended;
            self.revision += 1;
        }
    }
}
