# Supplied APK: static audit notes

## Identification
- File supplied through the user's Google Drive link and downloaded during this workflow: approximately 150 MiB.
- Android package identifier parsed from the binary manifest: `com.chess`.
- APK archive contained 9,087 entries and eight DEX files (`classes.dex` through `classes8.dex`).
- Asset tree contains extensive React Native JavaScript bundles and chess-related resources, including bot avatar assets and engine/profile data files.
- The archive contains `resources.arsc` (~25 MB), indicating a large resource table. A full resource decode and dynamic run were not completed in this environment.
- The first static manifest parser confirmed `com.chess`; a subsequent attempt to fully parse localized resources exceeded the remote command time limit. Therefore version, activity graph, permissions, and service/provider inventory are not yet independently verified.

## Interpretation
The provided APK is the Chess.com Android application package (`com.chess`), not a purpose-built APK with the package identity `com.nata.catur`. It appears to be a React Native-heavy app based on its bundled JS assets and DEX layout. This is an observation about the package structure, not a claim that its entire implementation is React Native.

## Legal and engineering boundary
Use the APK only as a behavioral/compatibility reference. Do not copy/decompile and reuse proprietary source, JS bundles, graphics, bot identities, or branding. Build an original UI and independent codebase. Compatibility should be based on public Android mechanisms and user-controlled inputs, not private app APIs.

## Outstanding audit work
- Decode the binary manifest fully (permissions, activities, exported components, intent filters, providers, services).
- Inventory native libraries and ABI splits, if any.
- Inspect screen flows through a lawful runtime test on a device/emulator.
- Compare board geometry, orientation, and interaction behavior using user-provided screenshots.
- Confirm whether the APK file was the intended reference; its package is `com.chess`.
