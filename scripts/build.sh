#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
cargo build --locked --release -p panah-wasm --target wasm32-unknown-unknown
cp target/wasm32-unknown-unknown/release/panah_wasm.wasm docs/chess.wasm
cp LICENSE docs/LICENSE.txt
