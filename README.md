# Catur

Independent Android chess analysis application by Nata. Package: `com.nata.catur`.

## Scope
- Local UCI engine integration (Stockfish 19 target; ARM64 first).
- Explicit, user-initiated board-image import and FEN correction. No continuous screen monitoring, opponent-move tracking, automatic moves, or game-result intervention.
- Four analysis candidate lanes labelled 100%, 86%, 67%, and 45%. These are application categories mapped to ranked legal candidates, not engine win probabilities or accuracy claims.
- Candidate arrows are passive overlays and never alter board state.

## Build
Requires JDK 17 and Android SDK 35. CI uses Gradle 8.9 and Android Gradle Plugin 8.7.3.

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

The engine binary and a compatible Stockfish 19 NNUE network must be supplied under `app/src/main/assets/stockfish/arm64-v8a/` before the native-engine integration can be considered complete. Do not silently substitute another engine/version. See `docs/ENGINE.md`.

## Reference APK audit
See `docs/reference-apk-audit.md`. The supplied APK identifies itself as package `com.chess` and contains a large React Native/Android application. It is not source code for this project. Its proprietary code, assets, and branding are not copied.

## Status
This repository is the clean, isolated application bootstrap. Detection-model accuracy, complete reference-app parity, Stockfish Lite 19 binary packaging, and on-device runtime verification remain explicit gates; they must not be reported as complete until tested on device.
