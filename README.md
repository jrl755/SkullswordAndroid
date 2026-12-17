# Skullsword's Adventure Creator — Android

Native Android port of the Python CLI generator at
`../../Python/AdventureMakerPlus2/`. Built with Kotlin + Jetpack
Compose + Material 3.

See `ANDROID_PORT_PLAN.md` for the staged port roadmap.

## Build

```bash
./gradlew :app:test           # unit, Room DAO, and Compose UI tests
./gradlew :app:assembleDebug  # debug APK at app/build/outputs/apk/debug/
./gradlew :app:bundleRelease  # release AAB at app/build/outputs/bundle/release/
```

## Status

All port and product-polish phases complete:
- RFC-4180 CSV lore loader (`lore.csv`: 31 categories, 4,023 entries) with async IO loading
- All six adventure/fantasy generators ported with distribution trip-wires, clean prose grammar, and structured `AdventureDraft` per-slot Lock & Reroll
- Custom Skullsword Material 3 theme (forged gold + midnight slate dark mode, parchment light mode, serif display/prose typography, splash screen)
- Output-first Forge UI with sword top banner, 2×2 category grid (`Item of Mystery`, `Location`, `Site`, `Creature`), primary Full Adventure CTA, context-aware Hard/Soft/Any item material selector, `Single` / `Roll 5` batch mode with multi-select, session Back/Forward roll history, `SavedStateHandle` process-death restoration, and responsive two-pane tablet/landscape layout
- Room v2 history persistence (with explicit `MIGRATION_1_2`, indexed `generatedAt`, search, category filter chips, inline campaign notes, multi-select Delete with Undo, and bottom Share sheet for Text, Email, Google Drive, and Quick Share)
- Settings & About sheet with Dark / Light / System theme persistence, live lore counts, and offline privacy summary
- 68 automated unit, Room SQLite/migration, and Compose UI tests via Robolectric + GitHub Actions CI + Compose `@Preview` catalog
- Play Store readiness: adaptive + monochrome launcher icons, `targetSdk = 36` (Android 16), R8 minification/shrinking, env-var release signing, localized `strings.xml`, [Privacy Policy](docs/PRIVACY_POLICY.md), [Play Store Listing & Release Guide](docs/PLAY_STORE_LISTING.md), and [Store Graphics](docs/store-assets/)

## Play Store Submission Checklist

1. **Generate an upload keystore (once, outside the repo):**
   ```bash
   keytool -genkey -v -keystore ~/skullsword-release.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias skullsword
   ```
   Back up `~/skullsword-release.jks` securely and never commit it (`*.jks` and `*.keystore` are gitignored).

2. **Build a signed release bundle (AAB):**
   ```bash
   export SKULLSWORD_KEYSTORE_PATH="$HOME/skullsword-release.jks"
   export SKULLSWORD_KEYSTORE_PASSWORD="<keystore-password>"
   export SKULLSWORD_KEY_ALIAS="skullsword"
   export SKULLSWORD_KEY_PASSWORD="<key-password>"
   ./gradlew :app:test :app:bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab` (or `:app:assembleRelease` for a sideloadable APK).

3. **Publish Privacy Policy:**
   Enable GitHub Pages for this repository (or host [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md) at a public HTTPS URL) and paste the URL into Play Console → App content → Privacy policy.

4. **Enroll & Upload to Play Console:**
   - Enroll in **Play App Signing** when creating the app in Google Play Console.
   - Upload `app-release.aab` to the **Internal testing** track first.
   - Complete Data Safety (no data collected, no data shared), Content Rating, and Store Listing using the ready-to-paste copy in [docs/PLAY_STORE_LISTING.md](docs/PLAY_STORE_LISTING.md) and graphics in [docs/store-assets/](docs/store-assets/).
   - Smoke-test on physical hardware and review the Play Console Pre-launch report before promoting to Production.
