#!/usr/bin/env bash
set -euo pipefail

# Fetches and verifies the official Stockfish 19 Android binaries (statically linked,
# embedded NNUE neural network) into app/src/main/jniLibs/<abi>/libstockfish.so.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

SF_TAG="sf_19"
BASE_URL="https://github.com/official-stockfish/Stockfish/releases/download/${SF_TAG}"

ARM64_TAR_SHA256="ebb24051aa4a222b4daaf049b882ecf1163d370c128fe02316602643f4d5e426"
ARM64_BIN_SHA256="ffd8fc2004d3d19f9fdab95d84c92709aea92e8d3af405eda0b281b23cf1daf8"

ARMV7_TAR_SHA256="47c34963f1cdf4a6af34c1b5294f7a4e2679b3eb52698c324855af2c6486024b"
ARMV7_BIN_SHA256="993a3e8bce85a503abc900056019691057a83e13ae92c1a2cbb089b9680593f3"

ARM64_DEST="${ROOT_DIR}/app/src/main/jniLibs/arm64-v8a/libstockfish.so"
ARMV7_DEST="${ROOT_DIR}/app/src/main/jniLibs/armeabi-v7a/libstockfish.so"

fetch_and_install() {
    local tar_name="$1"
    local tar_sha="$2"
    local bin_member="$3"
    local bin_sha="$4"
    local dest="$5"

    if [[ -f "$dest" ]] && echo "${bin_sha}  ${dest}" | sha256sum -c --status 2>/dev/null; then
        echo "Already up to date: $dest"
        return 0
    fi

    echo "Downloading ${tar_name}..."
    curl -fSL --retry 3 -o "${TMP_DIR}/${tar_name}" "${BASE_URL}/${tar_name}"
    echo "${tar_sha}  ${TMP_DIR}/${tar_name}" | sha256sum -c -

    mkdir -p "$(dirname "$dest")"
    tar -xzOf "${TMP_DIR}/${tar_name}" "$bin_member" > "$dest"
    echo "${bin_sha}  ${dest}" | sha256sum -c -
    chmod 0755 "$dest"
    echo "Installed ${dest}"
}

fetch_and_install \
    "stockfish-android-arm64-universal.tar.gz" \
    "$ARM64_TAR_SHA256" \
    "stockfish/stockfish-android-arm64-universal" \
    "$ARM64_BIN_SHA256" \
    "$ARM64_DEST"

fetch_and_install \
    "stockfish-android-armv7-neon.tar.gz" \
    "$ARMV7_TAR_SHA256" \
    "stockfish/stockfish-android-armv7-neon" \
    "$ARMV7_BIN_SHA256" \
    "$ARMV7_DEST"

echo "Stockfish 19 Android binaries ready."
