v2 — first-pass audit
(1 substantive correction: Port 1's framing implied a current
silent misparsing bug. Re-verified with `python3` — zero cells in
the current `lore.csv` contain commas, quotes, or newlines. v0's
naive `String.split(",")` is therefore correctly parsing all 4023
entries today. Port 1 is preventive hardening, not bug repair —
reframed accordingly.)

## v1 → v2 audit findings

| Question investigated | Finding | Plan impact |
|---|---|---|
| Re-verify lore inventory totals | `head -1 lore.csv \| tr ',' '\n' \| wc -l` → 31; Python csv.DictReader scan → 4023 non-empty values | None — confirms plan claim |
| Re-verify Python generator count | `grep -nE '^def create' AdventureMakerPlus2.py \| wc -l` → 6 | None — confirms plan claim |
| Phase A regression gate | `./gradlew :app:test` still BUILD SUCCESSFUL post-plan-write | None — confirms scaffold unchanged |
| Embedded-comma / special-char audit on lore.csv | Python scan: zero cells contain commas, quotes, or newlines | **Substantive**: Port 1's side-effect analysis claimed v0 stub *might* be silently misparsing rows with embedded commas. Re-verification shows zero such rows. Reframed Port 1 from "fix current silent bug" to "preventive hardening + parity trip-wire." The parity test (31 keys, 4023 values) retains its value as a regression gate for future data-file or parser changes. |
| Required-field completeness per Port (Target/Change/Acceptance/Verification/Side-effects/Test plan/Rollback) | Python scan of ANDROID_PORT_PLAN.md sections → all 6 Ports have all 7 required fields (7/7 COMPLETE each) | None — confirms structural compliance |
| Plan length sanity | `wc -l` → 524 lines | Proportional to 6 phases | None — confirms |

# Android port plan

**Source.** This plan's spec inputs are: (1) the Python reference codebase
at `/Users/jrl755/Documents/Development/Python/AdventureMakerPlus2/` —
specifically `AdventureMakerPlus2.py`, `dice.py`, `lore.csv`, and the
verification trip-wires in `tests/`; (2) the Phase A scaffold at the
root of this repo (commit `ca05691`); (3) the bootstrap plan
`/Users/jrl755/Documents/Development/Python/AdventureMakerPlus2/ANDROID_PROJECT_PLAN.md`
which framed both Phase A and the structure of this document.

**Verification discipline.** Per
`/Users/jrl755/Documents/Development/CLAUDE.md`, every quantitative
claim ships with the command that produced it, inline. Re-verification
during audit means re-running the command and pasting the new output,
not re-reading the source.

## Pre-drafting source-state audit (commands + output)

```text
$ git -C . log --oneline
ca05691 Phase A: scaffold Android starter project

$ ./gradlew :app:test 2>&1 | tail -2
BUILD SUCCESSFUL in 10s
45 actionable tasks: 43 executed, 2 up-to-date

$ shasum -a 256 app/src/main/assets/lore.csv
c541596c… app/src/main/assets/lore.csv

$ head -1 app/src/main/assets/lore.csv | tr ',' '\n' | wc -l
31

$ python3 -c "import csv; print(sum(1 for row in csv.DictReader(open('app/src/main/assets/lore.csv')) for v in row.values() if v != ''))"
4023

$ grep -nE '^def create' /Users/jrl755/Documents/Development/Python/AdventureMakerPlus2/AdventureMakerPlus2.py
49:def createCreature(lore: Lore, creature_main):
62:def createSetup(lore: Lore, local_person):
102:def createLocation(lore: Lore, location_main):
141:def createSite(lore: Lore, site_main):
190:def createItem(lore: Lore, item_local, material_local):
248:def createAdventure(lore: Lore):
```

Findings:

- Phase A scaffold is at commit `ca05691`; tests green; APK built.
- 6 generator functions in the Python spec, all already take `lore` as
  first parameter (Python Phase 3 work). Each ports to a Kotlin
  function with the same signature shape.
- `lore.csv` matches the Python repo byte-for-byte.

## Phase ordering rationale

Default rule: lowest-risk first. Order: Port 1 (lore hardening) →
Port 2 (generators) → Port 3 (UI) → Port 4 (history) → Port 5 (share)
→ Port 6 (Play Store prep). Port 1 must precede Port 2 because Port 2
tests need a working CSV loader that produces the same 31×4023
inventory as Python; without Port 1's hardening, embedded-comma rows
would silently misparse. Port 3 (UI) needs the generators from Port 2.
Port 4 (history) needs the UI from Port 3 to have a "Save" affordance.
Port 5 (share) attaches to the same output surface and is independent
once Port 3 lands. Port 6 (Play Store prep) requires all functional
work complete.

## Port 1 — Harden the lore loader

**Target.** `app/src/main/kotlin/com/jrl755/skullsword/data/LoreRepository.kt`;
new `app/src/test/kotlin/com/jrl755/skullsword/data/LoreRepositoryTest.kt`;
`app/build.gradle.kts` (add Apache Commons CSV or OpenCSV dep);
`gradle/libs.versions.toml` (add the library version).

**Change.**

1. Add Apache Commons CSV (or OpenCSV — choose at execution time
   based on transitive-dep weight) to the version catalog:
   ```toml
   [versions]
   commons-csv = "1.11.0"

   [libraries]
   apache-commons-csv = { module = "org.apache.commons:commons-csv", version.ref = "commons-csv" }
   ```
   Add `implementation(libs.apache.commons.csv)` to `app/build.gradle.kts`.
2. Rewrite `LoreRepository.load()` to use a real RFC-4180 CSV parser
   instead of `String.split(",")`. The new implementation must
   handle quoted fields containing commas correctly. Signature
   unchanged: `fun load(): Lore`.
3. To unit-test (no Android Context), add an overload or factory:
   ```kotlin
   companion object {
       fun fromReader(reader: Reader): Lore { ... }
   }
   ```
   The Android entry point (`load()`) calls `fromReader(context.assets.open("lore.csv").bufferedReader())`.

**Acceptance criteria.**

1. `./gradlew :app:test` passes including new test class.
2. New test `LoreRepositoryTest.parity_with_python_loader` asserts:
   `lore.size == 31` AND `lore.values.sumOf { it.size } == 4023` —
   numbers cross-referenced from `ANDROID_PROJECT_PLAN.md` v5 (Phase
   B audit) and the Python `CRITICAL_FIXES_PLAN.md` v6 Phase 4 row.
3. New test `LoreRepositoryTest.handles_embedded_comma` constructs
   an in-memory CSV containing a quoted field with an embedded
   comma and asserts the parser preserves it as one value.
4. `./gradlew :app:assembleDebug` still produces an APK (size grows
   by ~70KB for commons-csv).

**Verification artifact.** The parity test (`31 keys, 4023 values`)
is the trip-wire. If a future change replaces the CSV parser, swaps
the data file, or regresses the loader, the counts diverge and the
test fails.

**Side-effect analysis.** Preventive scope, not a bug fix. The
v1→v2 audit (`python3` scan of every cell in the current `lore.csv`)
confirmed zero cells contain commas, quotes, or newlines, so v0's
naive `String.split(",")` is parsing all 4023 entries correctly
today. Port 1's value is *future-proofing*: as soon as someone
adds a lore entry with a comma (likely — fantasy names love
phrases like "Smith, the Bold"), v0 silently mis-splits the row
and the parity test trip-wire catches it. The hardening also
removes a class-of-bug from review surface.

**Test plan.** Preventive feature scope. Add two unit tests
(parity + embedded comma). Existing `DiceTest` continues to pass.

**Rollback.** `git revert <port-1-commit>` restores the v0 stub
loader. The dep stays in the version catalog but unused — a
cosmetic followup.

## Port 2 — Generator domain layer

**Target.** New `app/src/main/kotlin/com/jrl755/skullsword/domain/Generators.kt`
containing Kotlin ports of `createCreature`, `createSetup`,
`createLocation`, `createSite`, `createItem`, `createAdventure`. New
`app/src/test/kotlin/com/jrl755/skullsword/domain/GeneratorsTest.kt`
with distribution trip-wires.

**Change.**

Port each Python generator to Kotlin, preserving the band-weight
tuples verbatim. Examples (full code in this file's expanded form,
condensed here for brevity):

```kotlin
data class CreatureResult(val description: String)

fun createCreature(rng: Random, lore: Lore, base: String = ""): CreatureResult {
    val descriptor = lore["creature_descriptor_list"]!!.random(rng).trim().titlecase()
    val tail = lore["creature_tail_list"]!!.random(rng).trim().titlecase()
    val type = if (base.isEmpty())
        lore["creature_type_list"]!!.random(rng).trim().titlecase()
    else base.titlecase()
    return CreatureResult("The $descriptor $type of $tail")
}

fun createLocation(rng: Random, lore: Lore, base: String = ""): String {
    val locationMain = if (base.isEmpty())
        lore["geography_list"]!!.random(rng).trim().titlecase()
    else base.titlecase()

    val tail = rng.weightedChoice(listOf(
        5 to "none",
        35 to "of",
        30 to "of_the",
        30 to "of_the_descriptor",
    )).let {
        when (it) {
            "none" -> ""
            "of" -> "of " + lore["of_list"]!!.random(rng).trim().titlecase()
            "of_the" -> "of the " + lore["geo_of_the_list"]!!.random(rng).trim().titlecase()
            else -> "of the " +
                lore["descriptor_list"]!!.random(rng).trim().titlecase() + " " +
                lore["geo_of_the_list"]!!.random(rng).trim().titlecase()
        }
    }
    val head = if (rng.weightedChoice(listOf(25 to "plain", 75 to "with_descriptor")) == "plain")
        locationMain
    else
        lore["geo_descriptor_list"]!!.random(rng).trim().titlecase() + " " + locationMain

    return "The $head $tail"
}
```

Repeat for `createSite`, `createItem`, `createSetup`, `createAdventure`.
`createSite` returns a `Pair<String, String>` (final, in-clause text).

**Note on RNG semantics.** Kotlin and Python use different
random-number-generation algorithms (Kotlin's `kotlin.random.Random`
is XorWow-based on JVM; Python's is Mersenne Twister). Seeded outputs
*will differ* between languages even with identical seeds. The
distribution tests assert band *proportions*, not exact strings —
that's the invariant that carries.

**Acceptance criteria.**

1. `./gradlew :app:test` passes.
2. `GeneratorsTest.createLocation_tail_band_distribution` runs 5000
   samples with `Random(42)` against a synthetic single-element lore
   (distinctive values per list, mirroring `tests/test_generators.py`
   from the Python repo) and asserts band proportions within ±2% of
   `[5%, 35%, 30%, 30%]`. Trip-wire for the
   `createLocation` tail off-by-one (Python issue #2, line 126
   pre-fix).
3. `GeneratorsTest.createSite_tail_band_distribution` does the same
   for the 5 site-tail bands `[10%, 20%, 30%, 10%, 30%]`. Trip-wire
   for `createSite` line 167 pre-fix off-by-one.
4. `GeneratorsTest.smoke_each_generator_returns_non_empty` calls all
   six generators against the fixture lore and asserts non-empty
   results.

**Verification artifact.** Two distribution trip-wires — the same
shape as Python's `tests/test_generators.py`. A future regression
that breaks `weightedChoice` band ordering OR alters the band
weights silently in `Generators.kt` fails one or both tests.

**Side-effect analysis.** Adds ~250 LOC of pure-Kotlin generator
code + ~150 LOC of tests. No Android-runtime side effects (these
are unit tests). No public API broken — `Generators.kt` is new.

**Test plan.** New feature scope. Full unit-test coverage per Python
parity expectations.

**Rollback.** `git revert <port-2-commit>` deletes `Generators.kt`
and its test. Port 3 (UI) cannot proceed without these symbols, so
rollback rolls back forward dependencies too.

## Port 3 — Generator UI screen + ViewModel

**Target.** New files
`app/src/main/kotlin/com/jrl755/skullsword/ui/GeneratorScreen.kt`,
`app/src/main/kotlin/com/jrl755/skullsword/ui/AdventureViewModel.kt`,
and instrumented test `app/src/androidTest/kotlin/com/jrl755/skullsword/ui/GeneratorScreenTest.kt`.
Modify `MainActivity.kt` to host the new screen instead of the v0
hello-world.

**Change.**

1. `AdventureViewModel` extends `androidx.lifecycle.ViewModel`:
   ```kotlin
   class AdventureViewModel(
       private val lore: Lore,
       private val rng: Random = Random(System.currentTimeMillis()),
   ) : ViewModel() {
       private val _output = MutableStateFlow<GeneratorOutput?>(null)
       val output: StateFlow<GeneratorOutput?> = _output.asStateFlow()

       fun generate(kind: GeneratorKind, base: String = "") {
           val text = when (kind) {
               GeneratorKind.ITEM -> createItem(rng, lore, base, materialChoice = 1)
               GeneratorKind.LOCATION -> createLocation(rng, lore, base)
               GeneratorKind.SITE -> createSite(rng, lore, base).first
               GeneratorKind.CREATURE -> createCreature(rng, lore, base).description
               GeneratorKind.ADVENTURE -> createAdventure(rng, lore)
           }
           _output.value = GeneratorOutput(kind, text)
       }
   }

   data class GeneratorOutput(val kind: GeneratorKind, val text: String)
   enum class GeneratorKind { ITEM, LOCATION, SITE, CREATURE, ADVENTURE }
   ```
2. `GeneratorScreen` composable: a `Column` with five buttons (one
   per `GeneratorKind`), an optional `OutlinedTextField` for the
   base word, a `Card` displaying `output?.text`. Wire to ViewModel
   via `viewModel()`.
3. Add `androidx.lifecycle:lifecycle-viewmodel-compose` to deps.
4. Add `androidx.compose.ui:ui-test-junit4` to androidTest deps.
5. `MainActivity` constructs `AdventureViewModel(LoreRepository(this).load())`
   and passes it to `GeneratorScreen`.

**Acceptance criteria.**

1. `./gradlew :app:test` and `./gradlew :app:assembleDebug` still pass.
2. Instrumented test `GeneratorScreenTest.tapping_location_button_fills_output`
   uses Compose UI testing: click "Location" button, assert that a
   text node containing "The " (per the spec) appears within 1s.
3. Manual smoke (user-verified, not automated): app installs on
   emulator, all five buttons produce distinct output styles.

**Verification artifact.** The instrumented click-and-assert test
catches regressions in ViewModel↔Compose wiring. The ViewModel-level
unit tests cover business-logic regressions.

**Side-effect analysis.** Replaces the v0 hello-world MainActivity.
The v0 "Loaded N categories, M entries" text disappears — that was
a Phase-A diagnostic. New surface area: 1 screen, 1 ViewModel, 5
buttons, 1 input, 1 output card.

**Test plan.** New feature. Unit tests for ViewModel state
transitions + 1 instrumented test for UI wiring.

**Rollback.** `git revert <port-3-commit>` restores v0 MainActivity.
Generators stay (Port 2), so the runtime regression surface is
limited to UI.

## Port 4 — History persistence (Room)

**Target.** New files under `data/`:
`HistoryEntity.kt`, `HistoryDao.kt`, `AppDatabase.kt`,
`HistoryRepository.kt`; new UI screen
`ui/HistoryScreen.kt`; updated `ui/GeneratorScreen.kt` adding a
"Save" button; updated `MainActivity` with `NavHost` switching
between Generator and History screens. Add Room dependencies to
the version catalog.

**Change.**

1. Add to `libs.versions.toml`:
   ```toml
   room = "2.6.1"

   [libraries]
   room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
   room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
   room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
   ```
   And the KSP plugin for the compiler.
2. Schema:
   ```kotlin
   @Entity(tableName = "history")
   data class HistoryEntity(
       @PrimaryKey(autoGenerate = true) val id: Long = 0,
       val kind: String,
       val text: String,
       val generatedAt: Long,
   )

   @Dao
   interface HistoryDao {
       @Insert suspend fun insert(entry: HistoryEntity): Long
       @Query("SELECT * FROM history ORDER BY generatedAt DESC")
       fun observeAll(): Flow<List<HistoryEntity>>
       @Query("DELETE FROM history WHERE id = :id") suspend fun delete(id: Long)
   }
   ```
3. `HistoryScreen` shows the `observeAll()` flow as a `LazyColumn`
   of `Card`s, swipe-to-delete via `SwipeToDismissBox`.
4. `MainActivity` uses `NavHost` with bottom-bar tabs: Generator,
   History.
5. `AdventureViewModel.save()` inserts the current `GeneratorOutput`
   into Room via the DAO.

**Acceptance criteria.**

1. `./gradlew :app:test` passes including new DAO round-trip test.
2. `HistoryDaoTest.insert_then_observe_returns_entry` uses an
   in-memory Room database, inserts one entity, collects
   `observeAll()` first value, asserts the entity round-trips.
3. Migration strategy is `fallbackToDestructiveMigration` for v1
   schema only (acceptable for v1 of the app; future schema bumps
   require real migrations).
4. Manual smoke: save 3 adventures, navigate to History, see them.

**Verification artifact.** DAO round-trip test catches schema or
serialization regressions. The `fallbackToDestructiveMigration`
choice is a *named decision* that future schema changes must
override explicitly — that's a soft trip-wire (anyone bumping the
schema must consciously remove the fallback or add a migration).

**Side-effect analysis.** Adds persistent storage. App grows by
~1MB (Room runtime). Database file lives at
`/data/data/com.jrl755.skullsword/databases/skullsword.db`. No
sensitive data — just adventure text + timestamps.

**Test plan.** New feature. DAO round-trip + ViewModel save-action
test. Manual UI smoke for navigation.

**Rollback.** `git revert <port-4-commit>` removes history. Existing
generator UI still works. Any saved-on-device data persists in the
SQLite file but is orphaned (no UI surfaces it).

## Port 5 — Share intent

**Target.** Update `ui/GeneratorScreen.kt` to add an `IconButton`
with `Icons.Default.Share` on the output card. New file
`util/ShareHelper.kt` (or extension method).

**Change.**

```kotlin
val context = LocalContext.current
IconButton(onClick = {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, output.text)
    }
    context.startActivity(Intent.createChooser(intent, "Share adventure"))
}) { Icon(Icons.Default.Share, contentDescription = "Share") }
```

**Acceptance criteria.**

1. `./gradlew :app:assembleDebug` still produces an APK.
2. Manual smoke: tap Share on a generated adventure, system share
   sheet appears, share to Notes/Messages/Email succeeds.

**Verification artifact.** Smoke-test only — share-sheet interaction
is OS-mediated and not unit-testable. No regression test specific
to Port 5. The `Intent.ACTION_SEND` string is a named constant
whose modification would trip a code review.

**Side-effect analysis.** No new dependencies, no new screens. One
new button. Permission: none required (Share intent uses no
permissions on modern Android).

**Test plan.** Manual smoke only.

**Rollback.** `git revert <port-5-commit>` removes the Share button.

## Port 6 — Play Store readiness

**Target.** App signing config in `app/build.gradle.kts`; adaptive
launcher icon set in `app/src/main/res/mipmap-*/`; README updated
with Play Store submission checklist; new `docs/PRIVACY_POLICY.md`
template; release-track configuration.

**Change.**

1. Generate a signing key (user-side, kept outside the repo):
   ```bash
   keytool -genkey -v -keystore ~/skullsword-release.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias skullsword
   ```
   Reference it from `app/build.gradle.kts` via env vars
   (gitignored — no key material in repo). Enroll in Play App
   Signing on the Play Console.
2. Create adaptive-icon resources via Android Studio "Image Asset"
   wizard. Foreground = stylized sword icon (user-supplied SVG or
   Material symbol); background = solid color from the theme
   palette. Output: `mipmap-mdpi/` through `mipmap-xxxhdpi/` PNGs
   plus `mipmap-anydpi-v26/ic_launcher.xml` adaptive descriptor.
3. Restore `android:icon="@mipmap/ic_launcher"` and
   `android:roundIcon="@mipmap/ic_launcher_round"` to
   `AndroidManifest.xml`.
4. Author `docs/PRIVACY_POLICY.md` — minimal: "Skullsword's
   Adventure Creator does not collect, transmit, or store any user
   data. The History feature uses on-device-only SQLite storage.
   No network access is performed." Publish via GitHub Pages.
5. Audit `targetSdk` against current Play Store requirement (was 34
   at plan-write time; check
   https://developer.android.com/google/play/requirements/target-sdk
   at execution time).
6. Configure an internal-testing track first; promote to production
   only after smoke testing on real hardware.

**Acceptance criteria.**

1. `./gradlew :app:assembleRelease` produces a signed APK / AAB.
2. Adaptive icon renders correctly on emulator launcher (manual
   verification).
3. Play Console upload to internal track succeeds (user action).
4. App passes Play Console pre-launch report (automated checks Google
   runs on submitted builds).

**Verification artifact.** The signing config + Play App Signing
enrollment is the audit trail for "this binary is authentically ours."
The privacy policy URL becomes part of the Play listing and is
checked by Google's review.

**Side-effect analysis.** First commit that touches release tooling.
Risks: key loss (mitigated by Play App Signing), Play Console review
delays (typical 1–7 days for new apps).

**Test plan.** Manual smoke on release APK installed via `adb` to
real device. Pre-launch report from Play Console.

**Rollback.** `git revert <port-6-commit>` restores the v0
no-launcher-icon manifest and removes signing config. Keystore stays
on user's machine independently of repo state.

## Out of scope

1. **Compose Multiplatform / KMP migration.** Could enable iOS
   port reuse. Out of scope until iOS becomes a goal.
2. **Tablet-specific layouts / large-screen support.** v1 ships
   phone-only.
3. **Themed launcher icons (Android 13+ monochrome).** Port 6
   addresses the standard adaptive set; monochrome themed icon is a
   followup once the foreground SVG exists.
4. **Internationalization.** v1 ships en-US only. Adding `values-*/`
   strings.xml directories is a future plan.
5. **Backup-and-restore via Auto Backup.** `android:allowBackup="true"`
   is already in the manifest but no explicit `BackupAgent` is
   defined. Default behavior covers the SQLite history file; explicit
   tuning is followup.
6. **Lore CSV evolution / sync from Python repo.** v1 ships the
   commit-time copy of `lore.csv`. A sync mechanism (script, git
   submodule, asset symlink) is a separate plan.
7. **Play Console account setup + $25 fee.** User action,
   prerequisite to Port 6.

## Surfaced alternative not taken

Per `/Users/jrl755/Documents/Development/CLAUDE.md` "Surface the road
not taken":

- **A single big port commit.** Could land all generator/UI/history
  work in one commit. Plan declines because the 6-port split gives
  meaningful intermediate verification points (each phase's APK can
  be smoke-tested independently). The lowest-risk-first ordering also
  means a problem in Port 4 (history) doesn't block Port 5 (share)
  in a revert.

- **Datastore instead of Room for history.** Datastore-Proto would
  work and is smaller, but Room is the canonical Android answer for
  list-of-records persistence and gives Flow-based reactivity
  out of the box. Plan declines Datastore because Room's idioms are
  better-documented and the Flow integration is load-bearing for the
  History screen.

- **Java instead of Kotlin (matching the Sep 2025 Jules port).**
  Already declined at the bootstrap plan stage per user choice.
  Restated here so the audit trail captures the rationale: Compose +
  Kotlin is the current Android-canonical stack; Java + Views is
  what Jules emitted but is rapidly aging out of mainstream Android
  development.
