use soroban_sdk::crypto::bls12_381::{Bls12381G1Affine as G1Affine, Bls12381G2Affine as G2Affine};
use soroban_sdk::{Env, Vec};

// Caatinga replaces this module in the external build directory.
pub fn embedded_vk(_env: &Env) -> (G1Affine, G2Affine, G2Affine, G2Affine, Vec<G1Affine>) {
    panic!("Generate the EloADV verification key with ctg zk build main --embed-vk");
}
