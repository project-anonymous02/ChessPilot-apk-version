# Catur

Independent Android chess analysis application by Nata. Package: `com.nata.catur`.

## Scope
- Stockfish.js 19.0.1 Lite Single WebAssembly engine, bundled locally in the APK and controlled through UCI.
- Explicit, user-initiated board-image import and FEN correction. No continuous screen monitoring, opponent-move tracking, automatic moves, or game-result intervention.
- Four analysis candidate lanes labelled 100%, 86%, 67%, and 45%. These are application categories mapped to ranked legal candidates, not engine win probabilities or accuracy claims.
- Candidate arrows are passive overlays and never alter board state.

## Engine runtime
The Gradle build downloads the pinned upstream Stockfish.js 19.0.1 lite-single JS/WASM release and GPL-3.0 license into generated Android assets. Runtime execution is fully local in an Android WebView Worker using WebViewAssetLoader. No engine download or remote analysis occurs after installation. See [docs/ENGINE.md](docs/ENGINE.md).

The single-threaded lite build does not support increasing its thread count through the UCI `Threads` option. Catur uses a 32 MB hash and MultiPV 4.

## Build
Requires JDK 17 and Android SDK 35. CI uses Gradle 8.9 and Android Gradle Plugin 8.7.3.

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

The preBuild task fetches and validates the pinned engine assets. Internet access is therefore required at build time, but not at app runtime.

## Reference APK audit
See [docs/reference-apk-audit.md](docs/reference-apk-audit.md). The supplied APK identifies itself as package `com.chess` and contains a large React Native/Android application. It is not source code for this project. Its proprietary code, assets, and branding are not copied.

## Verification boundary
CI covers unit tests, Android compilation, and engine asset packaging. WebView Worker execution and on-device performance must still be verified on a physical Android device.
