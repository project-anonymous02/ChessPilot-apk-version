# Stockfish 19 engine integration gate

Target: official Stockfish 19, ARM64 Android, UCI protocol. The app must not silently replace it with Stockfish 18/20 or another engine.

`UciEngine` expects `app/src/main/assets/stockfish/arm64-v8a/stockfish` plus at least one compatible `.nnue` network in that directory. It launches one process, uses one search thread and a 32 MB hash, serializes commands, and performs all blocking I/O off the UI thread. Candidate PV moves are checked against the independent legal-move generator and converted to SAN from the exact input FEN.

No engine binary or NNUE network is currently committed. The source wrapper is not proof of a running engine. Before calling integration complete, record the exact official Stockfish 19 Lite-compatible binary version, upstream tag, SHA-256, network filename/checksum, source offer and GPLv3 notices here, then run UCI handshake, FEN, MultiPV, stop/quit and ARM64 device tests.
