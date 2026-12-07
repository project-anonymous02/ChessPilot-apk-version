# Stockfish 19 Lite Single WebAssembly integration

## Pinned engine distribution

Catur packages the unmodified Stockfish.js **19.0.1 lite single-threaded** build:
- `stockfish-19-lite-single.js` (28,230 bytes)
- `stockfish-19-lite-single.wasm` (1,845,971 bytes)
- GNU GPL version 3 license text (`Copying.txt`)

Upstream release: https://github.com/nmrugg/stockfish.js/releases/tag/v19.0.1  
Corresponding source: https://github.com/nmrugg/stockfish.js/tree/v19.0.1  
Upstream project: https://github.com/official-stockfish/Stockfish

The Android Gradle task downloads these pinned release assets into the generated Android assets directory and validates the exact engine file sizes, the WASM magic header, and the license text. The files are packaged into the APK; the application does not fetch the engine at runtime. The upstream JS/WASM files are not modified.

## Runtime architecture

`UciEngine` owns one Android WebView. It loads only `https://appassets.androidplatform.net/assets/engine/index.html` through AndroidX WebViewAssetLoader. The page starts the local engine worker. A narrow JavaScript bridge forwards worker output lines to Kotlin, while Kotlin sends UCI commands back to the worker.

The WebView blocks all non-appassets requests, disables file/content access, and disallows mixed content. The engine runs locally without a native executable, remote engine, external CDN, or runtime network dependency.

The lite-single build is intrinsically single-threaded. Setting UCI `Threads` has no effect and is intentionally omitted. Catur sets a 32 MB hash table and requests MultiPV 4. The four UI labels are application categories mapped to MultiPV ranks, not engine win probabilities.

## Protocol lifecycle

1. Wait for the local worker to initialize.
2. Send `uci`; wait for `uciok`.
3. Set Hash and send `isready`; wait for `readyok`.
4. For each position, send `setoption name MultiPV value 4`, `position fen ...`, and `go depth N`.
5. Parse the latest `info` line for each rank and stop reading at `bestmove`.
6. Validate each first PV move against chesslib legal moves before creating a candidate or arrow.

## License and notices

Stockfish.js 19.0.1 is GPL-3.0. The app includes the full upstream `Copying.txt` license in the APK and exposes it from the engine status panel. The engine remains a separate, unmodified program communicating over UCI. It is provided without warranty. The Stockfish.js source and release are linked above.

## Verification boundary

CI can verify Android compilation, unit tests, downloaded asset size/signature, and APK packaging. A real Android WebView/worker run and measured analysis latency still require on-device testing; a successful Gradle build alone does not establish runtime compatibility.
