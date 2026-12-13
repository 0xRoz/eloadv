#![no_std]

// Groth16 pairing implementation adapted from Caatinga's ZK verifier scaffold.
// See ../../../NOTICE.md for the upstream source and license.
use soroban_sdk::{
    contract, contracterror, contractimpl, contracttype,
    crypto::bls12_381::{
        Bls12381Fr as Fr, Bls12381G1Affine as G1Affine, Bls12381G2Affine as G2Affine,
    },
    vec, Address, Env, Vec,
};

mod vk;

#[contracterror]
#[derive(Copy, Clone, Debug, Eq, PartialEq, PartialOrd, Ord)]
#[repr(u32)]
pub enum VerifyError {
    InvalidPublicSignals = 1,
    InvalidVerificationKey = 2,
}

#[derive(Clone)]
#[contracttype]
pub struct Proof {
    pub a: G1Affine,
    pub b: G2Affine,
    pub c: G1Affine,
}

#[contract]
pub struct EloAdvVerifier;

#[contractimpl]
impl EloAdvVerifier {
    /// Caatinga's scaffold supplies an admin argument. This verifier is immutable.
    pub fn __constructor(_env: Env, admin: Address) {
        let _ = admin;
    }

    /// Checks a proof against the key embedded by `ctg zk build --embed-vk`.
    pub fn verify_proof_embedded(
        env: Env,
        proof: Proof,
        pub_signals: Vec<Fr>,
    ) -> Result<bool, VerifyError> {
        const PUBLIC_SIGNAL_COUNT: u32 = 7;
        if pub_signals.len() != PUBLIC_SIGNAL_COUNT {
            return Err(VerifyError::InvalidPublicSignals);
        }

        let (alpha, beta, gamma, delta, ic) = vk::embedded_vk(&env);
        if ic.len() != PUBLIC_SIGNAL_COUNT + 1 {
            return Err(VerifyError::InvalidVerificationKey);
        }

        let bls = env.crypto().bls12_381();
        let mut public_term = ic.get(0).ok_or(VerifyError::InvalidVerificationKey)?;
        for (signal, coefficient) in pub_signals.iter().zip(ic.iter().skip(1)) {
            let product = bls.g1_mul(&coefficient, &signal);
            public_term = bls.g1_add(&public_term, &product);
        }

        let g1_points = vec![&env, -proof.a, alpha, public_term, proof.c];
        let g2_points = vec![&env, proof.b, beta, gamma, delta];
        Ok(bls.pairing_check(g1_points, g2_points))
    }
}
