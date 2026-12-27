# Stone & Siege - AGENTS.md

Follow [../AGENTS.md](../AGENTS.md) and [../../AGENTS.md](../../AGENTS.md) for all workspace, libGDX, Play Store, and orchestration rules.

## Repo Contract

- **Display name / package:** **Stone & Siege** (`com.happypuppy.stoneandsiege`), spiritual successor to *Castles* (1991).
- **Stack:** libGDX `1.14.2` (Kotlin), `:core` (JVM 11, pure-Kotlin `sim/` with zero `gdx.*`/`android.*` imports) + `:app` (Android `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, 16 KB ELF aligned, minimal JNI-only R8).
- **Viewport & orientation:** `sensorLandscape`, `ExtendViewport(960, 540)`, 3/4 oblique 16-bit pixel art.
- **Privacy:** 100% offline-first, zero `INTERNET` permission, zero ads, zero tracking.
- **Verification commands:**
  - `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease`
  - Emulator smoke test on `Pixel_10` (`-s emulator-5564` or auto-picked free even port).
