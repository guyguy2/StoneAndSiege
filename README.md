# Stone & Siege

A 16-bit SNES/Amiga-inspired castle building, royal court dilemma, and real-time siege defense game for Android (`com.happypuppy.stoneandsiege`), built with **libGDX 1.14.2 (Kotlin)** as a mobile-native spiritual successor to *Castles* (1991, Quicksilver Software / Interplay).

## Features

- **3/4 Oblique Blueprint Construction:** Paint modular Curtain Walls, Watchtowers, Gatehouses, and defensive Moats on a `14x10` Welsh Marches plateau with cardinal auto-tiling, flood-fill enclosure verification, and 4 visible build stages (`Blueprint -> Timber -> Half Stone -> Finished`).
- **Streamlined Economy & Tax Dial:** Manage Gold, finite Quarry Stone veins, a unified Mason Guild (tap any blueprint to prioritize), a 3-step Tax Dial (`Low / Fair / Harsh`), and `Pause / 1x / 2x` speed controls.
- **Royal Court Dilemmas (3 Factions):** 24 curated dilemmas (`18` historical + `6` Fantasy Mode) balancing **Nobles, Church, and Peasants** with tangible buffs and consequences.
- **Active Real-Time Raids & Final Siege:** Garrison Tower Archers and Gate Guards, reinforce stone walls (`T2`), equip **Boiling Oil**, trigger **Focus Volley** and **Emergency Patch**, and repel the climactic **Final Siege** across 4 handcrafted scenarios (*River Bend*, *Twin Fords*, *Crag Pass*, *Highland Keep*).
- **Classic Fantasy Mode Toggle:** Adds **Siege Ogres**, **Goblin Rushers**, and alchemical court dilemmas.
- **100% Offline-First & Ad-Free:** Zero `INTERNET` permission, zero ads, zero tracking.

## Architecture

```text
stone-and-siege/
├── core/        # JVM 11 libGDX core + pure-Kotlin sim/ (zero android.* or gdx.* imports)
└── app/         # Android launcher (minSdk 26, compileSdk/targetSdk 36, 16 KB ELF, minimal R8)
```

## Build & Verify

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

## License

Licensed under the [MIT](LICENSE) License.
