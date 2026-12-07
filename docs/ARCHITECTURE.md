# Architecture

`com.nata.catur` is independent from ChessPilot and the reference APK.

- `core/fen`: strict FEN syntax/board invariants and position identity.
- `core/detection`: image-to-board pipeline contracts; each stage has a typed result and explicit failure state.
- `core/engine`: one serialized UCI process, one analysis job at a time, cancellation and shutdown.
- `core/analysis`: MultiPV candidate normalization and four UI category mapping.
- `ui/board`: passive Canvas board/arrow rendering, geometry derived from current bounds and orientation.
- `ui/import`: explicit image import and correction flow; no background screen capture.

A detector may return an uncertain result. It must never silently create a trusted FEN from low-confidence piece guesses. User correction and FEN validation are required before engine analysis.

The four category labels are fixed UI labels mapped to candidate ranks 1-4. If fewer than four legal candidates exist, unused lanes are empty. They are not probability estimates.
