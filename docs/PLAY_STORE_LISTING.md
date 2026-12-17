# Google Play Store Listing & Release Guide

Ready-to-paste copy, asset checklist, Play Console compliance answers, and signed AAB verification steps for **Skullsword's Adventure Creator** (`com.jrl755.skullsword`, v1.0.0).

---

## 1. Store Listing Copy

### App Name (30 / 30 characters)

```text
Skullsword's Adventure Creator
```

### Short Description (76 / 80 characters)

```text
Offline tabletop RPG generator for items, locations, creatures & full hooks.
```

### Full Description (1,927 / 4,000 characters)

```text
Forge your next tabletop RPG quest in seconds — completely offline.

Skullsword's Adventure Creator is a fast, distraction-free inspiration engine for Game Masters, Dungeon Masters, solo RPG players, and fantasy writers. Powered by 4,023 handcrafted lore prompts across 31 curated tables, it builds evocative story hooks, mysterious artifacts, haunted ruins, sprawling regions, and memorable creatures right at the gaming table.

WHAT YOU CAN FORGE
• Full Adventure — Complete multi-part quest hooks combining setting, site, creature, artifact, and twist
• Item of Mystery — Relics, weapons, potions, and strange curiosities (tune material to Any, Hard, or Soft)
• Location — Atmospheric regions, wildernesses, and settlements
• Site — Dungeons, keeps, ruins, shrines, and hidden strongholds
• Creature — Distinctive monsters, foes, and strange beings

BUILT FOR REAL TABLETOP SESSIONS
• Lock & Reroll Parts — Expand any Full Adventure to lock the elements you love and reroll only the rest
• Roll 5 Batch Mode — Roll five ideas at once, tap to select your favorites, and copy, save, or share them together
• Custom Base Word — Seed any generator with your own keyword (e.g., Dragon, Citadel, Blade)
• Session Roll History — Step backward and forward through recent rolls so you never lose a spark
• Saved Adventures Library — Search your saved hooks, filter by category, and attach inline campaign notes
• Flexible Sharing — Send plain-text notes via Text, formatted Markdown via Email, save .md files to Google Drive, or share via Quick Share
• Dark & Light Themes — Choose Midnight Slate dark mode, Parchment light mode, or follow your system theme
• Phone & Tablet Ready — Adapts cleanly to a two-pane layout on tablets and landscape screens

100% OFFLINE & PRIVATE
• No internet permission required
• No accounts, no ads, and no tracking or analytics
• Your saved adventures and campaign notes stay strictly on your device
```

### Suggested Store Settings
- **App or game:** App
- **Category:** Entertainment *(alternative: Tools or Books & Reference)*
- **Free or paid:** Free
- **Tags:** Tabletop RPG, Role playing, Writing, Creativity

---

## 2. Graphic Assets Checklist

| Play Console Slot | Requirement | File in Repo |
|---|---|---|
| **App icon** | 512 × 512 px, 32-bit PNG, ≤ 1 MB | [docs/store-assets/icon-512x512.png](store-assets/icon-512x512.png) |
| **Feature graphic** | 1024 × 500 px, 24-bit PNG (no alpha) or JPEG, ≤ 15 MB | [docs/store-assets/feature-graphic-1024x500.png](store-assets/feature-graphic-1024x500.png) |
| **Phone screenshots** | 2–8 PNG/JPEG screenshots, ≤ 2:1 ratio (9:16 recommended), 24-bit RGB | [docs/store-assets/screenshots/play-store/](store-assets/screenshots/play-store/) (6 framed 1080×1920 RGB PNGs) |
| **Tablet screenshots (optional)** | 7-inch and/or 10-inch screenshots | Capture the two-pane landscape/tablet Forge layout |

### Recommended Phone Screenshots (capture 4–6)
1. **Forge — Full Adventure (Dark Mode):** Generated full adventure hook visible above the category buttons.
2. **Adventure Builder (Lock & Reroll):** Expanded *Customize parts* card showing 1–2 locked slots.
3. **Roll 5 Batch Mode:** Five rolled *Item of Mystery* or *Creature* ideas with 2 selected for Save/Share.
4. **Saved Adventures (History):** Search bar, category chips, and a saved adventure with an inline campaign note.
5. **Share Bottom Sheet:** Tapping *Share* showing Text, Email, Drive, and Quick Share actions.
6. **Parchment Light Mode (or Tablet Two-Pane):** Settings sheet or Parchment light theme to showcase appearance options.

---

## 3. Play Console App Content & Compliance Answers

- **Privacy Policy:** Publish [docs/PRIVACY_POLICY.md](PRIVACY_POLICY.md) at a public HTTPS URL (e.g., GitHub Pages on `main` → `/docs`) and enter that URL under **App content → Privacy policy**.
- **App Access:** *All functionality in my app is available without any access restrictions* (no login required).
- **Ads:** *No, my app does not contain ads.*
- **Content Rating (IARC):** Complete the short questionnaire accurately (utility/entertainment fantasy text prompt generator, no user-to-user chat, no ads, no IAP, no realistic violence).
- **Target Audience:** Select **13–15, 16–17, and 18 and over** (avoid selecting under-13 unless you specifically plan to comply with Google Play Families Policy requirements).
- **Data Safety:**
  - *Does your app collect or share any of the required user data types?* → **No**
  - *(All saved adventures and campaign notes are stored locally on-device in Room SQLite; the app requests no `INTERNET` permission and contains no analytics or third-party tracking SDKs.)*
- **Government Apps / Financial Features / Health:** **No** for all three.

---

## 4. Generating the Upload Keystore & Signed Release AAB

### Step 1 — Create the Upload Keystore (once, outside the repo)

On this Mac (using the installed OpenJDK 17 `keytool`):

```bash
export JAVA_HOME="/Users/jrl755/.gradle/jdks/eclipse_adoptium-17-aarch64-os_x.2/jdk-17.0.19+10/Contents/Home"

"$JAVA_HOME/bin/keytool" -genkeypair -v \
  -keystore "$HOME/skullsword-release.jks" \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias skullsword
```

> **Important:** Store `~/skullsword-release.jks` and its passwords in a password manager / encrypted backup. Never copy it into this repository (`*.jks` and `*.keystore` are gitignored).

### Step 2 — Build the Signed Release Bundle (`.aab`)

```bash
export JAVA_HOME="/Users/jrl755/.gradle/jdks/eclipse_adoptium-17-aarch64-os_x.2/jdk-17.0.19+10/Contents/Home"
export SKULLSWORD_KEYSTORE_PATH="$HOME/skullsword-release.jks"
export SKULLSWORD_KEYSTORE_PASSWORD="<your-keystore-password>"
export SKULLSWORD_KEY_ALIAS="skullsword"
export SKULLSWORD_KEY_PASSWORD="<your-key-password>"

./gradlew :app:test :app:lintDebug :app:bundleRelease
```

Signed bundle output:
`app/build/outputs/bundle/release/app-release.aab`

*(Optional sideloadable release APK for testing on your own phone: `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.)*

### Step 3 — Verify the Signature Before Uploading

```bash
"$JAVA_HOME/bin/jarsigner" -verify -verbose -certs \
  app/build/outputs/bundle/release/app-release.aab | tail -n 20
```

You should see **`jar verified.`** with your `skullsword` certificate — never an unsigned bundle.

### Step 4 — Upload to Play Console (Internal Testing First)

1. In Google Play Console, create the app **Skullsword's Adventure Creator** and enroll in **Play App Signing** (recommended default).
2. Go to **Testing → Internal testing → Create new release** and upload `app/build/outputs/bundle/release/app-release.aab`.
3. Add yourself as a tester, install from the Play Store Internal Testing opt-in link on a physical Android phone, and verify:
   - Launcher icon & splash screen
   - Forge generation (`Full Adventure`, `Item of Mystery`, `Location`, `Site`, `Creature`, `Roll 5`, Lock & Reroll)
   - History persistence across app restart, search/filter, inline note editing, and Undo delete
   - Share sheet (Text, Email, Drive, Quick Share)
   - Settings theme switch (System / Dark / Light)
4. Review the **Pre-launch report** in Play Console, then promote the release to Closed Testing / Production.
