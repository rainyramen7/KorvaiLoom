# Korvai Loom Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build **Korvai Loom**, a relaxing, always-solvable, native Android Silk-Flow puzzle app rooted in Tamil Kanchipuram *korvai* weaving with 4 curated Sarees (20 handcrafted motif bands), continuous 1-to-1 woven border tiling reveals, and a *Pattu Petti* (Silk Trunk) archive.

**Architecture:** Pure Kotlin domain engine (`KorvaiLoomEngine`, `HintEngine`, `PuzzleCatalog`) with zero Android dependencies drives Silk Flow path rules, Korvai Crossing bridges, undo snapshots, and canonical verification. Jetpack Compose + custom `Canvas` renderers (`LoomCanvas`, `WovenClothRenderer`) draw the Kanchipuram Atelier UI, braided silk threads, rosewood loom frame, reed beat-up, and 1-to-1 woven saree border tiling, backed by DataStore Preferences for saving each player's actual solved weave.

**Tech Stack:** Kotlin 2.0.21, AGP 8.12.1, Gradle 8.13 (Kotlin DSL + Version Catalog), Jetpack Compose (BOM `2024.09.00`), Material 3, AndroidX DataStore Preferences `1.1.1`, Kotlin Coroutines `1.9.0`, JUnit 4.

**Spec:** `/Users/ganesh/Documents/Android Apps/KorvaiLoom/docs/superpowers/specs/2026-12-16-korvai-loom-design.md`

## Global Constraints

- Application ID & namespace: `com.korvailoom.app`; project directory: `/Users/ganesh/Documents/Android Apps/KorvaiLoom`.
- SDK versions: `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Java 17 toolchain; Gradle 8.13, AGP 8.12.1, Kotlin 2.0.21, Compose BOM `2024.09.00`.
- Offline-only: zero internet permissions, zero ads/analytics/accounts, zero third-party game engines.
- Portrait-locked phone activity (`android:screenOrientation="portrait"`), edge-to-edge inset handling.
- Visual palette ("Kanchipuram Atelier"): parchment `#F5EFE3`, card `#FBF7EF`, border `#DFD3BE`, primary ink `#2B1A12`, muted ink `#756153`, burnished gold `#B8841B`, rosewood loom frame `#74442A → #4A2616 → #2B140B`, loom bed `#201510`.
- Six silk dyes with exact hexes: `C` (`#96172E` / `#DC4C64` / `#520816`), `P` (`#0B5E66` / `#28A0AB` / `#043237`), `T` (`#D69014` / `#FAD060` / `#7F5004`), `Z` (`#D6A332` / `#FFF5C4` / `#7C560B`, metallic), `K` (`#C4532D` / `#EE8A66` / `#6E2810`), `I` (`#253A6E` / `#5674B8` / `#111C3B`).
- Zero timers, zero fail states, zero move-par/star penalties; unlimited Undo and zero-penalty visual Hint.
- Honest 1-to-1 reveal: every border tile renders the player's actual woven grid—never a detached pre-drawn clipart swap.

## Review Focus

1. **Crossing resume axis disambiguation:** Touching a Korvai Crossing cell occupied by both a horizontal and a vertical thread and dragging horizontally must resume only the horizontal thread (and vertically only the vertical thread) without cutting the perpendicular thread. *(Pinned in Task 1)*
2. **Fast-swipe diagonal skip & 90° crossing turn:** Attempting a non-adjacent jump or a 90° turn inside a Korvai Crossing cell must be rejected cleanly while keeping existing paths intact. *(Pinned in Task 1)*
3. **Alternate valid player solution:** Any valid full-loom routing connecting all pairs without rule violations must pass `isSolved()` and export the player's actual colors in `WovenSnapshot`, not `canonicalSolution`. *(Pinned in Task 1)*
4. **Undo after Reset & empty Undo:** Tapping Reset then Undo restores the pre-reset paths; Undo on an empty stack is a safe no-op. *(Pinned in Task 1)*
5. **Corrupt DataStore snapshot resilience:** Truncated or malformed saved weave strings must deserialize safely as `null` without crashing Home, SareeDetail, or PattuPetti. *(Pinned in Task 3)*

---

## File Structure Overview

- Gradle & Android shell: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `local.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/{strings,themes}.xml`, `app/src/main/res/drawable/ic_launcher_*.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`.
- `domain/model/`: `SilkColor.kt`, `GridCell.kt`, `LoomLevel.kt`, `LoomState.kt`, `WovenSnapshot.kt`.
- `domain/engine/`: `KorvaiLoomEngine.kt`, `HintEngine.kt`.
- `domain/catalog/`: `PuzzleCatalog.kt` (4 Sarees, 20 handcrafted verified motif bands).
- `data/`: `WovenSnapshotCodec.kt`, `ProgressRepository.kt`.
- `ui/theme/`: `KorvaiTheme.kt`.
- `ui/canvas/`: `WovenClothRenderer.kt`, `LoomCanvas.kt`.
- `ui/navigation/`: `KorvaiNav.kt`.
- `ui/state/`: `KorvaiViewModel.kt`.
- `ui/screens/`: `HomeScreen.kt`, `SareeDetailScreen.kt`, `LoomScreen.kt`, `PattuPettiScreen.kt`, plus `MainActivity.kt`.
- Unit tests (`app/src/test/java/com/korvailoom/app/`): `KorvaiLoomEngineTest.kt`, `HintEngineTest.kt`, `PuzzleCatalogVerificationTest.kt`, `WovenSnapshotCodecTest.kt`, `ProgressRepositoryTest.kt`, `KorvaiViewModelTest.kt`.

---

### Task 1: Project Scaffold, Domain Models & Silk-Flow Engine

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `local.properties`, `.gitignore`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradle/wrapper/gradle-wrapper.jar`, `gradlew`, `gradlew.bat`
- Create: `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/java/com/korvailoom/app/MainActivity.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/model/SilkColor.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/model/GridCell.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/model/LoomLevel.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/model/LoomState.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/model/WovenSnapshot.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/engine/KorvaiLoomEngine.kt`
- Create: `app/src/main/java/com/korvailoom/app/domain/engine/HintEngine.kt`
- Test: `app/src/test/java/com/korvailoom/app/domain/engine/KorvaiLoomEngineTest.kt`
- Test: `app/src/test/java/com/korvailoom/app/domain/engine/HintEngineTest.kt`

**Interfaces:**
- Produces:
  - `enum class SilkColor(val code: Char, val displayName: String, val baseHex: Long, val highlightHex: Long, val shadowHex: Long, val isMetallic: Boolean)` with entries `C, P, T, Z, K, I` and `companion object { fun fromCode(code: Char): SilkColor? }`
  - `data class GridCell(val row: Int, val col: Int)` with `fun isOrthogonallyAdjacentTo(other: GridCell): Boolean` and `enum class Axis { HORIZONTAL, VERTICAL }` + `fun axisTo(other: GridCell): Axis?`
  - `data class SareeChapter(val id: String, val index: Int, val tamilName: String, val englishName: String, val subtitle: String, val bands: List<LoomLevel>)`
  - `data class LoomLevel(val id: String, val sareeId: String, val bandIndex: Int, val tamilName: String, val englishName: String, val heritageNote: String, val gridSize: Int, val mirrorRepeat: Boolean, val endpoints: Map<SilkColor, Pair<GridCell, GridCell>>, val crossings: Set<GridCell>, val canonicalSolution: Map<SilkColor, List<GridCell>>)`
  - `data class LoomState(val level: LoomLevel, val paths: Map<SilkColor, List<GridCell>>, val activeColor: SilkColor? = null, val pendingCrossingCell: GridCell? = null, val undoStack: List<Map<SilkColor, List<GridCell>>> = emptyList())`
  - `data class WovenCell(val primary: SilkColor, val underWeft: SilkColor? = null)` and `data class WovenSnapshot(val gridSize: Int, val mirrorRepeat: Boolean, val cells: List<List<WovenCell>>)`
  - `object KorvaiLoomEngine`:
    - `fun initialState(level: LoomLevel): LoomState`
    - `fun beginDrag(state: LoomState, cell: GridCell): LoomState`
    - `fun stepDrag(state: LoomState, nextCell: GridCell): LoomState`
    - `fun endDrag(state: LoomState, preDragPaths: Map<SilkColor, List<GridCell>>): LoomState`
    - `fun undo(state: LoomState): LoomState`
    - `fun reset(state: LoomState): LoomState`
    - `fun isPathComplete(level: LoomLevel, color: SilkColor, path: List<GridCell>): Boolean`
    - `fun isSolved(state: LoomState): Boolean`
    - `fun buildWovenSnapshot(state: LoomState): WovenSnapshot?`
  - `object HintEngine`:
    - `fun nextHintColor(state: LoomState): SilkColor?`
    - `fun applyHint(state: LoomState): Pair<LoomState, SilkColor?>`

- [ ] **Step 1: Initialize git repo and Gradle Android project scaffold**

Initialize git in `/Users/ganesh/Documents/Android Apps/KorvaiLoom` (keeping existing `docs/`), copy Gradle 8.13 wrapper files from `/Users/ganesh/Documents/Android Apps/Hibiki`, and create `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `local.properties` (`sdk.dir=/Users/ganesh/Library/Android/sdk`), `.gitignore`, `gradle/libs.versions.toml`, `app/build.gradle.kts` (`namespace = "com.korvailoom.app"`, `applicationId = "com.korvailoom.app"`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`), `AndroidManifest.xml` (portrait-locked `MainActivity`, no internet permission), `strings.xml`, `themes.xml`, and minimal placeholder `MainActivity.kt`.

- [ ] **Step 2: Create domain models (`SilkColor`, `GridCell`, `LoomLevel`, `LoomState`, `WovenSnapshot`)**

Implement the five immutable Kotlin data/enum files with the exact signatures and hex constants pinned in Global Constraints and Interfaces above.

- [ ] **Step 3: Write failing tests in `KorvaiLoomEngineTest.kt` and `HintEngineTest.kt`**

Cover:
1. `test_connect_simple_paths_and_solve`: 3×3 or 4×4 test loom solved cleanly, `isSolved()` returns `true`, `buildWovenSnapshot()` returns exact grid.
2. `test_backtrack_and_forgiving_cut`: dragging back onto `path[last - 1]` pops the tip; crossing another color's normal cell truncates that other path before the intersection.
3. `test_diagonal_jump_and_foreign_endpoint_rejected`: non-adjacent cell and another color's endpoint leave state unchanged.
4. `test_korvai_crossing_straight_through_and_no_90_turn`: horizontal entry into a crossing cell allows straight horizontal exit, blocks vertical 90° turn, and does not cut an existing vertical thread; entering along the same axis cuts only the same-axis thread.
5. `test_resume_drag_from_dual_occupied_crossing_picks_axis`: `beginDrag` on a crossing cell holding both horizontal (`C`) and vertical (`Z`) paths sets `pendingCrossingCell`; stepping horizontally resumes `C` without cutting `Z`, stepping vertically resumes `Z` without cutting `C`.
6. `test_alternate_valid_solution_accepted_with_player_colors`: solving a level with a valid non-canonical path assignment passes `isSolved()` and `buildWovenSnapshot()` reflects the player's actual cells (not `canonicalSolution`).
7. `test_reset_then_undo_restores_paths_and_empty_undo_noop`: `reset()` pushes prior paths onto `undoStack`, `undo()` restores them, and `undo()` on empty stack returns unchanged state.
8. `test_hint_engine_weaves_one_unsolved_color_and_clears_conflicts`: `HintEngine.applyHint()` fills the first color whose path differs from `canonicalSolution`, clears conflicting cells in other paths, records undo snapshot, and returns `null` when already solved.

- [ ] **Step 4: Run tests to verify they fail**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest`
Expected: FAIL (unresolved `KorvaiLoomEngine` / `HintEngine` symbols).

- [ ] **Step 5: Implement `KorvaiLoomEngine.kt` and `HintEngine.kt`**

Implement all engine rules in pure Kotlin:
- Track crossing occupancy by axis: helper `crossingAxisAt(path: List<GridCell>, index: Int): Axis?` inspects `path[index - 1] -> path[index]` (and `path[index] -> path[index + 1]`).
- When `beginDrag` hits a crossing occupied by two paths, store `pendingCrossingCell = cell` and `activeColor = null`; on the first orthogonal `stepDrag` to `nextCell`, resolve `axis = cell.axisTo(nextCell)`, pick the path traversing `cell` along `axis`, truncate it at `cell`, and continue stepping into `nextCell`.
- `buildWovenSnapshot`: for normal cells, `WovenCell(primary = color)`; for crossing cells, `WovenCell(primary = verticalColor, underWeft = horizontalColor)` so vertical warp visibly passes over horizontal weft.

- [ ] **Step 6: Run unit tests to verify they pass**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest`
Expected: PASS (all tests in `KorvaiLoomEngineTest` and `HintEngineTest` green).

- [ ] **Step 7: Commit**

```bash
cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom"
git add .
git commit -m "feat: scaffold Android project and implement Korvai silk-flow engine"
```

---

### Task 2: Handcrafted 4-Saree / 20-Band Catalog & Verification Suite

**Files:**
- Create: `app/src/main/java/com/korvailoom/app/domain/catalog/PuzzleCatalog.kt`
- Test: `app/src/test/java/com/korvailoom/app/domain/catalog/PuzzleCatalogVerificationTest.kt`

**Interfaces:**
- Consumes: `SilkColor`, `GridCell`, `LoomLevel`, `SareeChapter`, `KorvaiLoomEngine`
- Produces:
  - `object PuzzleCatalog`:
    - `val sarees: List<SareeChapter>` (exact 4 Sarees, 5 bands each = 20 levels)
    - `val allLevels: List<LoomLevel>`
    - `fun getSaree(sareeId: String): SareeChapter?`
    - `fun getLevel(levelId: String): LoomLevel?`
    - `fun nextLevelInSaree(levelId: String): LoomLevel?`

- [ ] **Step 1: Write failing catalog verification test `PuzzleCatalogVerificationTest.kt`**

Assert across all 20 levels in `PuzzleCatalog`:
- `sarees.size == 4`, each saree has exactly 5 bands indexed `0..4`, `allLevels.size == 20`, all level and saree IDs unique, all `tamilName`, `englishName`, and `heritageNote` non-blank.
- Saree 1 (`kovil_kattam`): all 5 bands are `5×5`, `crossings.isEmpty()`, colors subset of `{C, P, T, Z}`.
- Saree 2 (`mangala_vairam`): `5×5` or `6×6`, `crossings.isEmpty()`, colors subset of `{C, P, T, Z}`, at least 3 bands with `mirrorRepeat = true`.
- Saree 3 (`korvai_mudichu`): `6×6`, every band has `1..2` crossings, introduces `SilkColor.K`.
- Saree 4 (`kanchi_pattu`): `6×6` or `7×7`, every band has `2..3` crossings, introduces `SilkColor.I`.
- For EVERY level:
  - Every endpoint is within bounds and distinct; no endpoint sits on a crossing cell.
  - Every `canonicalSolution` path starts at `endpoints[color].first` and ends at `endpoints[color].second`, with length >= 2 and every consecutive step orthogonally adjacent.
  - Replaying every path in `canonicalSolution` step-by-step through `KorvaiLoomEngine.beginDrag` + `stepDrag` + `endDrag` yields `KorvaiLoomEngine.isSolved(state) == true` and `KorvaiLoomEngine.buildWovenSnapshot(state) != null`.
  - Every crossing cell is traversed straight horizontally by one path and straight vertically by a different path.

- [ ] **Step 2: Run test to verify it fails**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest --tests "*.PuzzleCatalogVerificationTest"`
Expected: FAIL (`PuzzleCatalog` not defined).

- [ ] **Step 3: Author `PuzzleCatalog.kt` with all 4 Sarees and 20 handcrafted motif bands**

Author all 20 levels matching the exact Saree titles, Tamil + English names, grid sizes, crossing counts, `mirrorRepeat` flags, and heritage notes from Section 7 of the spec. Design each level's canonical paths deliberately so when compressed and tiled horizontally (straight or mirrored), each produces a clean, recognizable geometric woven Kanchipuram band (checks, needle stripes, temple teeth, gopuram arch, zari selvedge, stepped diamonds, rudraksham beads, pandanus wave, kalasam spire, running vine, interlaced heddle weaves, peacock eye, mango paisley, chariot canopy, pearl garland, swan crest, yali guardian, grand tiered spire, woven pallu finale).

- [ ] **Step 4: Run verification suite to prove all 20 levels are 100% solvable & valid**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest`
Expected: PASS (all 20 levels pass engine replay and coverage verification).

- [ ] **Step 5: Commit**

```bash
cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom"
git add app/src/main/java/com/korvailoom/app/domain/catalog/PuzzleCatalog.kt app/src/test/java/com/korvailoom/app/domain/catalog/PuzzleCatalogVerificationTest.kt
git commit -m "feat: add 4 curated Kanchipuram Sarees with 20 verified motif bands"
```

---

### Task 3: Weave Snapshot Serialization & DataStore Persistence

**Files:**
- Create: `app/src/main/java/com/korvailoom/app/data/WovenSnapshotCodec.kt`
- Create: `app/src/main/java/com/korvailoom/app/data/ProgressRepository.kt`
- Test: `app/src/test/java/com/korvailoom/app/data/WovenSnapshotCodecTest.kt`
- Test: `app/src/test/java/com/korvailoom/app/data/ProgressRepositoryTest.kt`

**Interfaces:**
- Consumes: `SilkColor`, `WovenCell`, `WovenSnapshot`, `SareeChapter`, `PuzzleCatalog`
- Produces:
  - `object WovenSnapshotCodec`:
    - `fun encode(snapshot: WovenSnapshot): String`
    - `fun decode(raw: String): WovenSnapshot?`
  - `data class UserProgress(val solvedWeaves: Map<String, WovenSnapshot> = emptyMap(), val lastActiveSareeId: String = PuzzleCatalog.sarees.first().id, val hapticsEnabled: Boolean = true)` with helper `fun isBandUnlocked(saree: SareeChapter, bandIndex: Int): Boolean` and `fun completedBandCount(saree: SareeChapter): Int` and `fun isSareeComplete(saree: SareeChapter): Boolean`
  - `class ProgressRepository(private val dataStore: DataStore<Preferences>)`:
    - `val progressFlow: Flow<UserProgress>`
    - `suspend fun saveSolvedWeave(levelId: String, snapshot: WovenSnapshot)`
    - `suspend fun setLastActiveSaree(sareeId: String)`
    - `suspend fun setHapticsEnabled(enabled: Boolean)`
    - `companion object { fun create(context: Context): ProgressRepository }`

- [ ] **Step 1: Write failing tests `WovenSnapshotCodecTest.kt` and `ProgressRepositoryTest.kt`**

Cover:
1. `test_codec_round_trip_normal_and_crossing_cells`: encodes and decodes a `6×6` `WovenSnapshot` containing both normal cells and crossing cells (`primary` + `underWeft`) and `mirrorRepeat = true`, asserting exact equality.
2. `test_codec_malformed_and_truncated_returns_null`: empty string, wrong cell count, invalid grid size, unknown dye char (`'X'`), or corrupt separator all return `null` without throwing.
3. `test_repository_persists_weaves_and_preferences`: using `PreferenceDataStoreFactory.create` with a temporary file and `runTest`, saves a solved weave, updates `lastActiveSareeId` and `hapticsEnabled`, and asserts `progressFlow.first()` reflects all values.
4. `test_band_unlock_rules_open_sarees_sequential_bands`: Band 0 is unlocked for ALL 4 sarees on a fresh `UserProgress`; Band 1 unlocks only once Band 0 of that saree is in `solvedWeaves`.

- [ ] **Step 2: Run tests to verify they fail**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest --tests "*.data.*"`
Expected: FAIL (`WovenSnapshotCodec` / `ProgressRepository` not defined).

- [ ] **Step 3: Implement `WovenSnapshotCodec.kt` and `ProgressRepository.kt`**

Format for `WovenSnapshotCodec`: `"<gridSize>|<0 or 1 for mirrorRepeat>|<comma-separated tokens>"` where each cell token is either `"<primaryCode>"` (normal) or `"<primaryCode>/<underWeftCode>"` (crossing). `ProgressRepository` stores each level's weave under `stringPreferencesKey("weave_$levelId")`, plus `last_active_saree` and `haptics_enabled` (default `true`).

- [ ] **Step 4: Run tests to verify they pass**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom"
git add app/src/main/java/com/korvailoom/app/data app/src/test/java/com/korvailoom/app/data
git commit -m "feat: add weave snapshot codec and DataStore progress persistence"
```

---

### Task 4: Kanchipuram Atelier Theme & Procedural Silk / Loom Canvases

**Files:**
- Create: `app/src/main/java/com/korvailoom/app/ui/theme/KorvaiTheme.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/canvas/WovenClothRenderer.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/canvas/LoomCanvas.kt`

**Interfaces:**
- Consumes: `SilkColor`, `GridCell`, `LoomLevel`, `LoomState`, `WovenSnapshot`, `KorvaiLoomEngine`
- Produces:
  - `object KorvaiColors` (exact Kanchipuram Atelier tokens from Global Constraints) and `@Composable fun KorvaiTheme(content: @Composable () -> Unit)` + `fun SilkColor.baseColor(): Color`, `highlightColor(): Color`, `shadowColor(): Color`
  - `object WovenClothRenderer`:
    - `fun DrawScope.drawWovenTile(snapshot: WovenSnapshot, topLeft: Offset, tileSize: Float, mirrorX: Boolean, shimmerPhase: Float, alpha: Float = 1f)`
    - `fun DrawScope.drawRepeatingBorderBand(snapshot: WovenSnapshot, bandRect: Rect, shimmerPhase: Float, highlightCenterTile: Boolean = false)`
    - `@Composable fun WovenBorderStrip(snapshot: WovenSnapshot, modifier: Modifier = Modifier, highlightCenterTile: Boolean = false)`
    - `@Composable fun StackedSareePreview(bands: List<WovenSnapshot?>, modifier: Modifier = Modifier, compact: Boolean = false)`
  - `enum class RevealStage { PLAYING, BEAT_UP, TILING, REVEALED }`
  - `@Composable fun LoomCanvas(state: LoomState, revealStage: RevealStage, solvedSnapshot: WovenSnapshot?, onBeginDrag: (GridCell) -> Unit, onStepDrag: (GridCell) -> Unit, onEndDrag: () -> Unit, onBeatUpFinished: () -> Unit, onTilingFinished: () -> Unit, modifier: Modifier = Modifier)`

- [ ] **Step 1: Implement `KorvaiTheme.kt`**

Define `KorvaiColors`, `SilkColor` Compose `Color` extension helpers, subtle parchment linen grain modifier (`Modifier.atelierParchmentBackground()`), delicate kolam hairline card border helper, and `KorvaiTheme` wrapping Material 3 `lightColorScheme` with Serif display/title typography and clean Sans body/label styles.

- [ ] **Step 2: Implement `WovenClothRenderer.kt`**

Implement procedural plain-weave micro-stitch silk rendering on Compose `DrawScope`:
- For normal cells: base silk fill + `4×4` alternating over/under micro-stitch weave sheen + diagonal metallic Zari glint animated by `shimmerPhase`.
- For crossing cells (`underWeft != null`): draw horizontal `underWeft` micro-band, soft shadow, and vertical `primary` warp band crossing over top so crossings remain visibly woven in the finished cloth!
- `drawRepeatingBorderBand`: centers the player's `N×N` tile, tiles horizontally left and right to fill `bandRect` (mirroring odd offsets when `snapshot.mirrorRepeat == true`), draws burnished metallic Zari piping strips above and below, and sweeps a gentle living diagonal gold sheen across the border.
- `StackedSareePreview`: renders up to 5 stacked woven bands vertically into a cohesive Kanchipuram saree cloth (solved bands in full shimmering silk separated by slim gold zari piping; unsolved slots in calm unbleached khadi linen with subtle horizontal loom guidelines).

- [ ] **Step 3: Implement `LoomCanvas.kt`**

Implement the single continuous interactive loom & 1-to-1 reveal canvas:
- **Playing state:** Carved rosewood frame gradient with brass corner inlay pins and weaver's draft tick marks along the top and left rails; deep woven loom bed (`#201510`) with fine stretched warp/weft guide threads; carved wooden heddle-bridge inlays on `level.crossings`; braided silk paths (cast drop shadow + dark ply edge + base silk + dashed highlight sheen; at crossings, vertical warp drawn over horizontal weft with subtle shadow); carved wooden shuttle circles at every endpoint with dark eyelet hole (and gentle gold pulse on unsolved endpoints).
- **Touch mapping:** `pointerInput(state.level.id, revealStage)` maps pointer `(x, y)` inside the loom bed to `GridCell(row, col)` and invokes `onBeginDrag`, `onStepDrag`, `onEndDrag` only while `revealStage == RevealStage.PLAYING`.
- **Continuous 1-to-1 Reveal (zero view swap):**
  - `BEAT_UP` (`550ms` Animatable `0f..1f`): carved rosewood reed bar sweeps downward across the loom bed; clip above reed draws `drawWovenTile(solvedSnapshot)` in-place while clip below reed keeps the silk paths. Calls `onBeatUpFinished()` at `1f`.
  - `TILING` (`800ms` Animatable `0f..1f`, cubic ease-out): smoothly interpolates the player's exact `N×N` woven tile from full loom size down to border strip height centered on the canvas while sibling repeats (`-2, -1, +1, +2`, mirrored if `mirrorRepeat`) unfurl smoothly left & right and Zari selvedge piping + matching top/bottom silk body extensions fade in. Calls `onTilingFinished()` at `1f`.
  - `REVEALED`: holds the shimmering repeating border with a subtle dashed gold highlight around the center unit (`Your weave · repeated along the karai border`).
- Add `@Preview` composables for Playing state, Revealed state, and Stacked Saree Preview.

- [ ] **Step 4: Verify compilation and existing tests**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:compileDebugKotlin :app:testDebugUnitTest`
Expected: BUILD SUCCESSFUL, all unit tests pass.

- [ ] **Step 5: Commit**

```bash
cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom"
git add app/src/main/java/com/korvailoom/app/ui/theme app/src/main/java/com/korvailoom/app/ui/canvas
git commit -m "feat: add Kanchipuram Atelier theme, woven cloth renderer, and interactive LoomCanvas"
```

---

### Task 5: ViewModel, Navigation & The 4 Atelier Screens

**Files:**
- Create: `app/src/main/java/com/korvailoom/app/ui/navigation/KorvaiNav.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/state/KorvaiViewModel.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/screens/HomeScreen.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/screens/SareeDetailScreen.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/screens/LoomScreen.kt`
- Create: `app/src/main/java/com/korvailoom/app/ui/screens/PattuPettiScreen.kt`
- Modify: `app/src/main/java/com/korvailoom/app/MainActivity.kt`
- Test: `app/src/test/java/com/korvailoom/app/ui/state/KorvaiViewModelTest.kt`

**Interfaces:**
- Consumes: `PuzzleCatalog`, `KorvaiLoomEngine`, `HintEngine`, `ProgressRepository`, `UserProgress`, `KorvaiTheme`, `LoomCanvas`, `WovenClothRenderer`
- Produces:
  - `sealed interface KorvaiRoute`: `Home`, `SareeDetail(val sareeId: String)`, `Loom(val levelId: String)`, `PattuPetti`
  - `data class LoomUiState(val loomState: LoomState, val revealStage: RevealStage, val solvedSnapshot: WovenSnapshot?, val isLastBandOfSaree: Boolean, val nextLevelId: String?)`
  - `class KorvaiViewModel(private val repository: ProgressRepository)`:
    - `val progress: StateFlow<UserProgress>`
    - `val currentRoute: StateFlow<KorvaiRoute>`
    - `val loomUi: StateFlow<LoomUiState?>`
    - Navigation & loom intents: `openHome()`, `openSaree(sareeId: String)`, `openLevel(levelId: String)`, `openPattuPetti()`, `navigateBack(): Boolean`, `onBeginDrag(cell)`, `onStepDrag(cell)`, `onEndDrag()`, `onBeatUpFinished()`, `onTilingFinished()`, `onUndo()`, `onHint()`, `onReset()`, `onToggleHaptics()`, `onWeaveAgain()`

- [ ] **Step 1: Write failing `KorvaiViewModelTest.kt`**

Using `StandardTestDispatcher` and a temp-dir `ProgressRepository`:
1. `test_completing_band_triggers_beat_up_and_persists_weave`: opening Band 0 of Saree 1 and replaying its canonical paths transitions `revealStage` to `BEAT_UP`, persists the exact `WovenSnapshot` into `progress`, and unlocks Band 1.
2. `test_hint_applies_one_thread_and_solves_last_thread`: invoking `onHint()` on a 1-thread-remaining loom completes the weave and transitions to `BEAT_UP`.
3. `test_weave_again_resets_solved_loom_without_erasing_saved_progress`: calling `onWeaveAgain()` resets `revealStage` to `PLAYING` with empty paths while keeping the band marked woven in `progress`.
4. `test_back_navigation_hierarchy`: `Loom -> SareeDetail -> Home`, `PattuPetti -> Home`.

- [ ] **Step 2: Run test to verify it fails**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest --tests "*.KorvaiViewModelTest"`
Expected: FAIL (`KorvaiViewModel` not defined).

- [ ] **Step 3: Implement `KorvaiNav.kt` and `KorvaiViewModel.kt`**

Implement clean state-based navigation and full `LoomUiState` orchestration. When `onStepDrag` or `onHint` completes the loom (`KorvaiLoomEngine.isSolved`), immediately build `WovenSnapshot`, transition `revealStage` to `RevealStage.BEAT_UP`, and asynchronously save via `repository.saveSolvedWeave(level.id, snapshot)`. Track `preDragPaths` across `onBeginDrag`..`onEndDrag` so Undo reverts whole drag gestures cleanly.

- [ ] **Step 4: Run ViewModel unit tests to verify they pass**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 5: Implement the 4 Atelier Screens (`HomeScreen`, `SareeDetailScreen`, `LoomScreen`, `PattuPettiScreen`) and wire `MainActivity.kt`**

- `HomeScreen`: `கோர்வை` / **Korvai Loom** editorial header, **Pattu Petti** pill (`X / 20`), Active Saree hero card showing live `StackedSareePreview` + **`Continue Weaving`** CTA, and scrollable 4-Saree collection cards with Tamil + English titles, band dots (`● ● ○ ○ ○`), and mini cloth preview.
- `SareeDetailScreen`: Tamil + English Saree header, visual 5-band cloth stack (woven bands rendered via `WovenBorderStrip`; unsolved bands shown as calm unbleached khadi strips with subtle lock/ready cue), and when all 5 bands are complete, an **`Admire Full Saree`** mode showcasing the seamless 5-band cloth.
- `LoomScreen`: Calm top bar (Back, Tamil + English motif title, Band X of 5 dots, Haptics toggle), centered `LoomCanvas` (triggering soft haptics on shuttle connect and reed beat-up when `hapticsEnabled`), and animated bottom swap between `Undo / Hint / Reset` pills (playing) and the Cultural Heritage Card + **`Next Band →`** / **`View Completed Saree ✦`** CTA (revealed).
- `PattuPettiScreen`: Archive of completed full 5-band Sarees + woven border swatches, with a calm modal bottom sheet to inspect any woven border full-width with its heritage note and **`Weave Again`** button.
- `MainActivity`: `enableEdgeToEdge()`, `KorvaiTheme`, `BackHandler` wired to `viewModel.navigateBack()`, smooth `Crossfade` between routes.

- [ ] **Step 6: Verify build and all unit tests**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest :app:assembleDebug`
Expected: BUILD SUCCESSFUL, APK assembled, all unit tests pass.

- [ ] **Step 7: Commit**

```bash
cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom"
git add app/src/main/java/com/korvailoom/app/ui app/src/main/java/com/korvailoom/app/MainActivity.kt app/src/test/java/com/korvailoom/app/ui
git commit -m "feat: implement KorvaiViewModel and all four Kanchipuram Atelier screens"
```

---

### Task 6: Adaptive Launcher Icon & Visual / End-to-End Verification

**Files:**
- Create: `app/src/main/res/drawable/ic_launcher_background.xml`
- Create: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Modify: `app/src/main/AndroidManifest.xml` (wire `android:icon` and `android:roundIcon`)

**Interfaces:**
- Consumes: assembled debug APK from Task 5.
- Produces: complete, visually verified installable Android app.

- [ ] **Step 1: Add Kanchipuram Atelier adaptive launcher icon**

Create vector `ic_launcher_background.xml` (deep carved rosewood `#3B1E11`) and `ic_launcher_foreground.xml` (interwoven burnished Zari gold `#E5B742` and Kumkum Crimson `#96172E` *korvai* temple diamond motif) plus `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`, and wire them in `AndroidManifest.xml`.

- [ ] **Step 2: Run full unit test suite and assemble debug APK**

Run: `cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom" && ./gradlew :app:testDebugUnitTest :app:assembleDebug`
Expected: BUILD SUCCESSFUL, 0 test failures.

- [ ] **Step 3: Visually inspect the rendered app**

Check connected devices/emulators (`android info` / `adb devices`) or render Compose previews (`android preview` if available). If a device or emulator is available, deploy and launch (`android run`), capture screenshots (`android screen capture`) of Home, SareeDetail, Loom playing, 1-to-1 Woven Reveal, and Pattu Petti, and inspect them via `read_file` to verify crisp Tamil rendering, clean layout margins, and zero visual glitches.

- [ ] **Step 4: Commit final polish**

```bash
cd "/Users/ganesh/Documents/Android Apps/KorvaiLoom"
git add app/src/main/res app/src/main/AndroidManifest.xml
git commit -m "feat: add Kanchipuram korvai adaptive launcher icon and finalize v1"
```
