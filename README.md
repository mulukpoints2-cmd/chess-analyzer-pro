# Chess Analyzer Pro (محلل الشطرنج برو)

A modern, completely offline native Android chess analyzer powered by the embedded official **Stockfish 19** engine. Zero ads, zero subscriptions, zero logins, and zero network permissions.

## Features

- **Embedded Stockfish 19 (`sf_19`)**: Runs 100% offline directly on your phone using the official statically linked Android binaries (`arm64-v8a` universal with runtime `dotprod` detection and `armeabi-v7a` NEON).
- **Interactive Chessboard**: Crisp Staunton-style vector pieces, tap-to-move and drag-and-drop, last-move highlights, check glow, legal move indicators, coordinates, and pawn promotion picker.
- **Best Move Arrow**: Clear cyan arrow overlay drawn directly on the board with a high-contrast outline.
- **Live Evaluation & Depth**: Animated vertical evaluation bar, White-perspective centipawn/mate readout (`+0.35`, `-1.82`, `+M3`), search depth (`Depth/SelDepth`), and top principal variation (PV) line.
- **Choose White or Black**: Switch your side anytime while still entering both players' moves freely.
- **Manual Move Entry + History**: Type single moves (`e4`, `Nf3`, `O-O`, `e2e4`) or full sequences (`1. e4 e5 2. Nf3 Nc6`) with full legality validation and instant feedback. Tap any move in the scrollable history strip to inspect that position.
- **FEN Import/Export**: Paste any FEN position or copy the current FEN to your clipboard.
- **Core Controls**: Dedicated **Undo**, **Reset**, **Flip Board**, and **Analyze / Stop** buttons always within thumb reach.
- **Bilingual (English & Arabic)**: Full English and Arabic UI with instant runtime language toggle and proper RTL layout (while keeping chess coordinates and algebraic notation LTR).
- **Modern Dark Interface**: Edge-to-edge dark Material 3 UI optimized for Android 10+ (API 29+) phones.

## Building from Source

1. Fetch and verify the official Stockfish 19 Android binaries:
   ```bash
   ./scripts/fetch-stockfish.sh
   ```
2. Run unit tests (including Perft legality benchmarks, SAN/FEN, and UCI parser tests):
   ```bash
   gradle testDebugUnitTest
   ```
3. Build the APKs (ABI splits + universal):
   ```bash
   gradle assembleRelease
   ```
   Outputs in `app/build/outputs/apk/release/`:
   - `app-arm64-v8a-release.apk` (recommended for modern 64-bit Android phones)
   - `app-armeabi-v7a-release.apk` (for older 32-bit ARM phones)
   - `app-universal-release.apk` (includes both ABIs)

## Cloud Build (GitHub Actions)

The included workflow [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml) automatically fetches and SHA-256-verifies Stockfish 19, runs all unit tests, builds the APKs, uploads workflow artifacts, and publishes GitHub Releases on version tags (`v*`).

## Requirements

- Android 10 (API 29) or newer (matches the official Stockfish 19 NDK r27c binaries).
- No internet permission or external APIs required.

## Open Source & License

- This application embeds the unmodified official **Stockfish 19** engine binary (`https://github.com/official-stockfish/Stockfish/releases/tag/sf_19`), which is free software distributed under the **GNU General Public License v3.0 (GPL-3.0)**.
- See [`LICENSE`](LICENSE) for details.
