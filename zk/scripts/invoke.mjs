import { spawnSync } from "node:child_process";
import { readFileSync } from "node:fs";

import { buildStellarVerifyProofArgs } from "@caatinga/zk";

const testnetRpc = "https://soroban-testnet.stellar.org";
const testnetPassphrase = "Test SDF Network ; September 2015";
const [identity, caseName, artifactsDirectory] = process.argv.slice(2);
const expectedResults = new Map([
  ["authorized", true],
  ["unconfirmed", true],
  ["tampered", false],
]);

function readJson(path) {
  return JSON.parse(readFileSync(path, "utf8"));
}

async function getTransaction(hash) {
  const response = await fetch(testnetRpc, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ jsonrpc: "2.0", id: 1, method: "getTransaction", params: { hash } }),
    signal: AbortSignal.timeout(12000),
  });
  if (!response.ok) throw new Error(`Stellar RPC respondeu HTTP ${response.status}`);
  const { result, error } = await response.json();
  if (error || !result) throw new Error(`Stellar RPC: ${error?.message ?? "resultado ausente"}`);
  return result;
}

async function confirmedTransaction(output) {
  const submittedHash = /(?:Signing transaction:|Transaction hash is|\/tx\/)\s*([0-9a-f]{64})\b/gi;
  const hash = [...output.matchAll(submittedHash)].at(-1)?.[1];
  if (!hash) throw new Error("O Stellar CLI não forneceu o hash da transação");

  const result = await getTransaction(hash);
  if (result.status !== "SUCCESS" || !Number.isInteger(result.ledger)) {
    throw new Error(`O RPC não confirmou a execução da transação ${hash} na testnet`);
  }
  return { hash, ledger: result.ledger };
}

async function main() {
  if (!/^[A-Za-z0-9][A-Za-z0-9_-]{0,39}$/.test(identity ?? "") || !expectedResults.has(caseName) || !artifactsDirectory) {
    throw new Error("Uso: node invoke.mjs <alias local Stellar> <authorized|unconfirmed|tampered> <artefatos>");
  }

  const artifacts = readJson("caatinga.artifacts.json");
  const contractId = artifacts.networks?.testnet?.contracts?.verifier?.contractId;
  if (!/^C[A-Z2-7]{55}$/.test(contractId ?? "")) {
    throw new Error("ID do verificador ausente nos artefatos do Caatinga para a testnet");
  }

  const proof = readJson(`${artifactsDirectory}/proof.json`);
  const publicSignals = readJson(`${artifactsDirectory}/public.json`);
  const expectedBit = caseName === "unconfirmed" ? "0" : "1";
  if (!Array.isArray(publicSignals) || publicSignals.length !== 7 || publicSignals[0] !== expectedBit) {
    throw new Error(`Sinais públicos inesperados no caso ${caseName}`);
  }

  if (caseName === "tampered") publicSignals[0] = "0";

  const args = buildStellarVerifyProofArgs({ proof, publicSignals, embedVk: true });
  const invocation = spawnSync("stellar", [
    "contract", "invoke", "--id", contractId, "--source-account", identity,
    "--rpc-url", testnetRpc, "--network-passphrase", testnetPassphrase,
    "--send=yes", "--", "verify_proof_embedded", ...args,
  ], { encoding: "utf8", timeout: 180000 });

  if (invocation.error) throw invocation.error;
  if (invocation.status !== 0) {
    throw new Error(`A transação do caso ${caseName} falhou\n${invocation.stderr.trim()}`);
  }

  const verdict = JSON.parse(invocation.stdout.trim());
  if (verdict !== expectedResults.get(caseName)) {
    throw new Error(`Contrato retornou ${verdict} para ${caseName}`);
  }

  const { hash, ledger } = await confirmedTransaction(invocation.stderr + "\n" + invocation.stdout);
  console.error(`${caseName}: ${verdict}, ledger ${ledger}, transação ${hash}`);
  console.log(JSON.stringify({ case: caseName, contractId, publicSignals, verified: verdict, hash, ledger }));
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
