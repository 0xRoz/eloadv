#!/usr/bin/env bash
set -euo pipefail

if [[ $(uname -s) != Linux ]]; then
  echo 'Execute esta preparação no servidor Linux externo.' >&2
  exit 1
fi

for tool in cargo rustup curl sha256sum tar; do
  command -v "$tool" >/dev/null || { echo "Ferramenta ausente no Linux: $tool" >&2; exit 1; }
done

case "$(uname -m)" in
  aarch64|arm64)
    node_arch=arm64
    stellar_arch=aarch64
    node_digest=2c80687029b236cb3db838be270e061391b6cee0bf32ac9aa303a3f15c405152
    stellar_digest=145785bb4bfd9711a7af1b4cf13a38ae31034421401a5fed061be35baf01373a
    ;;
  x86_64)
    node_arch=x64
    stellar_arch=x86_64
    node_digest=d97f6cf3dcda8aac8401ffc168b0e6b6debb387a10816752e40e4bc88de33fa2
    stellar_digest=48c70074020e09af0a3ebbd2bf62d53c9aec47935e49a112d3cd90fb4e37658f
    ;;
  *) echo 'Use Linux ARM64 ou x86-64.' >&2; exit 1 ;;
esac

tool_dir="$HOME/.local/share/eloadv-zk"
mkdir -p "$tool_dir/bin" "$tool_dir/downloads"
export PATH="$tool_dir/bin:$PATH"

download_checked() {
  local url=$1 output=$2 expected=$3
  curl -fsSL "$url" -o "$output"
  printf '%s  %s\n' "$expected" "$output" | sha256sum --check
}

if ! command -v node >/dev/null || ! command -v npm >/dev/null || \
   ! node -e 'if (Number(process.versions.node.split(".")[0]) < 22) process.exit(1)'; then
  node_distribution="node-v22.24.0-linux-$node_arch"
  node_archive="$tool_dir/downloads/$node_distribution.tar.xz"
  download_checked "https://nodejs.org/dist/v22.24.0/$node_distribution.tar.xz" \
    "$node_archive" "$node_digest"
  tar -xJf "$node_archive" -C "$tool_dir"
  ln -sfn "$tool_dir/$node_distribution/bin/node" "$tool_dir/bin/node"
  ln -sfn "$tool_dir/$node_distribution/bin/npm" "$tool_dir/bin/npm"
  hash -r
fi

if ! command -v stellar >/dev/null; then
  stellar_distribution="stellar-cli-30.0.1-$stellar_arch-unknown-linux-gnu.tar.gz"
  stellar_archive="$tool_dir/downloads/$stellar_distribution"
  download_checked "https://github.com/stellar/stellar-cli/releases/download/v30.0.1/$stellar_distribution" \
    "$stellar_archive" "$stellar_digest"
  tar -xzf "$stellar_archive" -C "$tool_dir/bin" stellar
fi

rustup target add wasm32v1-none
if [[ $node_arch == arm64 ]] && ! command -v "${CAATINGA_CIRCOM:-circom}" >/dev/null; then
  cargo install --locked --git https://github.com/iden3/circom --tag v2.2.3 \
    --root "$tool_dir" circom
fi

node --version
stellar --version
if [[ $node_arch == arm64 ]]; then "${CAATINGA_CIRCOM:-circom}" --version; fi
