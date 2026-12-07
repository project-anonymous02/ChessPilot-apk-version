# Stockfish 19 engine integration gate

Target: official Stockfish 19, ARM64 Android, UCI protocol. The app must not silently replace it with Stockfish 18/20, another engine, or an unrelated binary.

The Android process manager expects a bundled executable at `assets/stockfish/arm64-v8a/stockfish` and a compatible NNUE network beside it. The exact engine binary, network filename, checksums, upstream release/tag, and GPLv3 corresponding-source offer must be recorded here before release.

A one-thread, bounded-depth/soft-time profile is the intended lightweight runtime configuration. Engine process I/O must run off the main thread. `uci`/`uciok`, `isready`/`readyok`, `position fen`, `go`, `bestmove`, `stop`, and `quit` must be covered by instrumented tests on ARM64. A source-level wrapper alone does not prove the binary runs.

No engine asset is currently committed. This is intentional until a verified Stockfish 19 Lite-compatible ARM64 build and its network/licensing metadata are obtained.
