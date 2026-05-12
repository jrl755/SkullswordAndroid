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

Phase A (this commit): scaffold + `weightedChoice` port + distribution
test + hello-world Compose screen that displays the lore inventory
count. Subsequent Port phases (see plan) port the generators, UI,
persistence, and Play Store prep.
