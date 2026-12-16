# Skullsword's Adventure Creator — Android

Native Android port of the Python CLI generator at
`../../Python/AdventureMakerPlus2/`. Built with Kotlin + Jetpack
Compose + Material 3.

See `ANDROID_PORT_PLAN.md` for the staged port roadmap.

## Build

```
./gradlew :app:test          # unit tests
./gradlew :app:assembleDebug # APK at app/build/outputs/apk/debug/
```

## Status

Ports 1–5 complete:
- RFC-4180 CSV lore loader (`lore.csv`: 31 categories, 4,023 entries) with async IO loading
- All six adventure/fantasy generators ported with distribution trip-wires
- Material 3 Compose UI (`Generate` & `History` tabs, optional base word, adaptive light/dark theme)
- Room-backed history persistence with Save, Share, Delete, and Clear All
- JVM unit, Room DAO (in-memory SQLite), and Compose UI tests via Robolectric

Remaining: Port 6 (Play Store prep — launcher icons, signing, release build config, privacy policy). See [ANDROID_PORT_PLAN.md](ANDROID_PORT_PLAN.md).
