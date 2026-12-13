#!/usr/bin/env bash
set -euo pipefail

if [[ $(uname -s) != Linux ]]; then
  echo 'Execute esta etapa no servidor Linux externo.' >&2
  exit 1
fi
export PATH="$HOME/.local/share/eloadv-zk/bin:$PATH"

case "${1:-}" in
  build)
    [[ $# == 1 ]] || { echo 'Uso: bash zk/scripts/run.sh build' >&2; exit 2; }
    ;;
  testnet)
    [[ $# == 2 && $2 =~ ^[A-Za-z0-9][A-Za-z0-9_-]{0,39}$ ]] || {
      echo 'Uso: bash zk/scripts/run.sh testnet <alias da identidade Stellar>' >&2
      exit 2
    }
    ;;
  *)
    echo 'Uso: bash zk/scripts/run.sh build | testnet <alias da identidade Stellar>' >&2
    exit 2
    ;;
esac

for tool in node npm python3 cargo rustup stellar curl sha256sum tar; do
  command -v "$tool" >/dev/null || { echo "Ferramenta ausente no Linux: $tool" >&2; exit 1; }
done
node -e 'if (Number(process.versions.node.split(".")[0]) < 22) process.exit(1)' || {
  echo 'Caatinga 3.14.2 requer Node.js 22 ou mais recente no Linux externo.' >&2
  exit 1
}
case "$(uname -m)" in
  x86_64) ;;
  *) command -v "${CAATINGA_CIRCOM:-circom}" >/dev/null || {
    echo 'Instale Circom 2.1.9+ ou indique seu binário em CAATINGA_CIRCOM.' >&2
    exit 1
  } ;;
esac
if [[ $1 == testnet ]]; then
  stellar keys address "$2" >/dev/null
fi

source_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
project_dir="$source_dir/.run/eloadv-stellar"
cli_version=3.14.2
circomlib_commit=cff5ab6288b55ef23602221694a6a38a0239dcc0
circomlib_sha256=96eb72fc87f490c006dc8d0871a916ef2a5e9267a19575c7e81f623492483e8c
mkdir -p "$source_dir/.run"

if [[ ! -f "$project_dir/caatinga.config.ts" ]]; then
  npm exec --yes --package="@caatinga/cli@$cli_version" -- ctg zk init "$project_dir" --minimal
fi

cd "$project_dir"
if [[ ! -x node_modules/.bin/ctg || ! -f node_modules/@caatinga/zk/package.json ]]; then
  npm install --ignore-scripts --no-audit --no-fund --save-dev --save-exact \
    "@caatinga/cli@$cli_version" "@caatinga/core@$cli_version" "@caatinga/zk@$cli_version"
fi
ctg="$project_dir/node_modules/.bin/ctg"
cp "$source_dir/scripts/invoke.mjs" "$project_dir/invoke.mjs"

library=circuits/lib/circomlib
if [[ ! -f "$library/circuits/sha256/sha256.circom" ]]; then
  archive="$source_dir/.run/circomlib-$circomlib_commit.tar.gz"
  curl -fsSL "https://codeload.github.com/iden3/circomlib/tar.gz/$circomlib_commit" -o "$archive"
  printf '%s  %s\n' "$circomlib_sha256" "$archive" | sha256sum --check
  mkdir -p "$library"
  tar -xzf "$archive" --strip-components=1 -C "$library"
fi

artifacts=.artifacts/zk/main
wasm=contracts/verifier/target/wasm32v1-none/release/verifier.wasm
circuit_hash=$(
  { sha256sum "$source_dir/circuits/main.circom"; printf '%s\n' "$cli_version" "$circomlib_commit"; } |
    sha256sum | cut -d ' ' -f 1
)
if [[ ! -s "$artifacts/verification_key.json" || ! -s contracts/verifier/src/vk.rs || \
      $(cat circuit-inputs.sha256 2>/dev/null || true) != "$circuit_hash" ]]; then
  cp "$source_dir/circuits/main.circom" circuits/main.circom
  python3 -B "$source_dir/scripts/reference.py" fixture authorized > circuits/input.json
  "$ctg" zk build main --network testnet --embed-vk
  printf '%s\n' "$circuit_hash" > circuit-inputs.sha256
fi

key_hash=$(sha256sum "$artifacts/verification_key.json" | cut -d ' ' -f 1)
contract_hash=$(sha256sum \
  "$source_dir/contracts/verifier/Cargo.toml" \
  "$source_dir/contracts/verifier/src/lib.rs" \
  contracts/verifier/src/vk.rs | sha256sum | cut -d ' ' -f 1)
if [[ ! -s "$wasm" || $(cat contract-inputs.sha256 2>/dev/null || true) != "$contract_hash" ]]; then
  cp "$source_dir/contracts/verifier/Cargo.toml" contracts/verifier/Cargo.toml
  cp "$source_dir/contracts/verifier/src/lib.rs" contracts/verifier/src/lib.rs
  "$ctg" build verifier
  printf '%s\n' "$contract_hash" > contract-inputs.sha256
fi

for demo_case in authorized unconfirmed; do
  if [[ ! -s "proofs/$demo_case/proof.json" || ! -s "proofs/$demo_case/public.json" || \
        $(cat "proofs/$demo_case/build-key.sha256" 2>/dev/null || true) != "$key_hash" ]]; then
    python3 -B "$source_dir/scripts/reference.py" fixture "$demo_case" > circuits/input.json
    "$ctg" zk prove main
    python3 -B "$source_dir/scripts/reference.py" check "$demo_case" "$artifacts/public.json"
    mkdir -p "proofs/$demo_case"
    cp "$artifacts/proof.json" "$artifacts/public.json" "proofs/$demo_case/"
    printf '%s\n' "$key_hash" > "proofs/$demo_case/build-key.sha256"
  fi
  python3 -B "$source_dir/scripts/reference.py" check "$demo_case" "proofs/$demo_case/public.json"
done

if [[ $1 == testnet ]]; then
  "$ctg" deploy verifier --network testnet --source "$2" --no-generate
  mkdir -p evidence
  for demo_case in authorized unconfirmed tampered; do
    proof_case=$demo_case
    if [[ $demo_case == tampered ]]; then proof_case=authorized; fi
    node invoke.mjs "$2" "$demo_case" "proofs/$proof_case" > "evidence/$demo_case.json.next"
    mv "evidence/$demo_case.json.next" "evidence/$demo_case.json"
  done
  cp caatinga.artifacts.json "$artifacts/verification_key.json" evidence/
  cp contracts/verifier/src/vk.rs evidence/embedded-vk.rs
  cp contracts/verifier/Cargo.lock evidence/verifier-Cargo.lock
  cp package-lock.json evidence/caatinga-package-lock.json
  for demo_case in authorized unconfirmed; do
    cp "proofs/$demo_case/proof.json" "evidence/$demo_case-proof.json"
    cp "proofs/$demo_case/public.json" "evidence/$demo_case-public.json"
  done
  printf 'Evidências confirmadas: %s/evidence\n' "$project_dir"
else
  printf 'Circuito, verificador e duas provas gerados: %s\n' "$project_dir"
fi
