# Korvai Loom — Design Document

**Date:** 2026-12-16  
**Platform:** Native Android (Kotlin, Jetpack Compose, Material 3)  
**Target Directory:** `/Users/ganesh/Documents/Android Apps/KorvaiLoom`  
**Application ID / Namespace:** `com.korvailoom.app`

---

## 1. Intent & The Why

**Korvai Loom** is a relaxing, always-solvable, aesthetically refined Android puzzle app rooted in the Tamil Kanchipuram *korvai* handloom silk-weaving tradition.

In Kanchipuram weaving, *korvai* (கோர்வை — "in sync") refers to locking contrasting silk borders (*karai*) seamlessly into the saree body (*udal*) with pure metallic *zari*. Korvai Loom captures that meditative craft rhythm on a phone: you drag lustrous silk threads between wooden shuttles (*naada*) across a carved rosewood loom to weave a single motif unit, then watch the wooden reed beat down and transform **your exact woven threads 1-to-1** into a shimmering, repeating Kanchipuram saree border. Across each chapter, five woven borders stack together into one complete heirloom Kanchipuram saree stored in your **Pattu Petti (Silk Trunk)**.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- **Relaxing & zero-stress:** No timers, no fail states, no move-par penalties or star ratings, unlimited Undo, and a gentle Hint that never punishes the player.
- **Immediately graspable & 100% solvable:** Intuitive Silk Thread Flow controls that click on the very first touch, with every puzzle handcrafted and unit-test verified to have a valid full-loom solution.
- **Honest 1-to-1 cultural payoff:** Solving a loom triggers a single-canvas continuous transition—your exact woven threads tighten into fine plain-weave silk in place, zoom smoothly to border scale, and tile seamlessly (straight or mirrored, like a real symmetric loom draft) into a repeating Kanchipuram border with its Tamil + English motif name and a brief heritage note.
- **Tactile "Kanchipuram Atelier" craft aesthetic:** A refined blend of warm sunlit raw-silk / khadi ivory parchment, generous editorial breathing room, a carved rosewood loom with brass inlays and weaver's draft tick marks, and lustrous Kanchipuram silk dyes with living metallic zari shimmer.

### Non-Goals (v1)
- No Daily Weave / procedural puzzle generator (every level in v1 is handcrafted for authentic motif symmetry and cultural notes).
- No multiplayer, leaderboards, accounts, cloud sync, analytics, or ads.
- No OpenGL / 3D cloth physics simulation.
- No synthesized music engine required in v1 (tactile haptics carry the physical loom feedback; sound effects are intentionally omitted to preserve calm, silent-friendly play — *assistant call, adjustable*).

### Anti-Goals (Failure Conditions)
- **Never require cross-referencing a detached thumbnail** to understand the goal.
- **Never break visual causality on completion** by swapping the player's woven grid for an unrelated pre-drawn vector illustration.
- **Never ship an unsolvable or color-ambiguous puzzle** (no two disconnected shuttle pairs of the same color on one loom).
- **Never clutter the screen** with arcade chrome, countdowns, or noisy popups.

---

## 3. Constraints & Technical Context

- **Stack:** Kotlin 2.0.21, AGP 8.12.1, Jetpack Compose (BOM `2024.09.00`), Material 3, AndroidX DataStore Preferences (`1.1.1`), Kotlin Coroutines (`1.9.0`), JUnit 4 — matching sibling Android projects in `/Users/ganesh/Documents/Android Apps`.
- **SDK Targets:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, `JavaVersion.VERSION_17`.
- **Offline-first:** Zero network permissions or external runtime assets; all motifs, woven rendering, and Tamil/English typography run locally.
- **Orientation:** Portrait-oriented phone UI (`screenOrientation = "portrait"`), adapting smoothly to compact and tall aspect ratios with edge-to-edge system bar insets.
- **Testable core:** All puzzle rules, path validation, Korvai Crossing traversal, undo stack, hint generation, and level verification live in pure Kotlin (`domain/`) with zero Android framework dependencies.

---

## 4. Approaches Considered & Selected

### Approach 1: Pure Kotlin + Jetpack Compose + Custom `Canvas` Loom Engine *(Selected)*
- Pure-Kotlin puzzle engine (`KorvaiLoomEngine`) paired with custom Compose `Canvas` components (`LoomCanvas`, `WovenClothRenderer`, `SareePreviewCanvas`) for braided silk threads, carved rosewood loom framing, reed beat-up animation, 1-to-1 plain-weave micro-stitch tiling, and diagonal metallic zari shimmer.
- **Why selected:** Fast iteration, zero engine bloat, crisp rendering at any DPI, native Tamil + serif English typography, seamless transitions between the loom canvas and Compose heritage cards, easy Compose Previews, and 100% deterministic unit testing.

### Approach 2: Compose UI Shell + OpenGL ES / `SurfaceView` Cloth Renderer *(Rejected)*
- Compose handles navigation and gallery chrome while a `SurfaceView` runs GLSL shaders for bump-mapped cloth lighting.
- **Why rejected:** Heavy setup and maintenance overhead, awkward visual handoffs between GL surfaces and Compose overlays, harder testing, and unnecessary for a serene 5×5–7×7 textile puzzle.

---

## 5. Core Gameplay & Puzzle Rules

### 5.1 Silk Palette
The iconic four Kanchipuram dyes anchor every early weave (5×5), with two traditional heritage dyes added in larger 6×6–7×7 weaves so every shuttle pair has a distinct, unmistakable color:

| Key | Name | Tamil Inspiration | Base Hex | Highlight Hex | Shadow Hex | Special |
|-----|------|-------------------|----------|---------------|------------|---------|
| `C` | Kumkum Crimson | குங்குமம் | `#96172E` | `#DC4C64` | `#520816` | Silk ply sheen |
| `P` | Mayil Peacock | மயில் | `#0B5E66` | `#28A0AB` | `#043237` | Silk ply sheen |
| `T` | Haldi Turmeric | மஞ்சள் | `#D69014` | `#FAD060` | `#7F5004` | Silk ply sheen |
| `Z` | Pure Zari Gold | ஜரிகை | `#D6A332` | `#FFF5C4` | `#7C560B` | Living metallic shimmer |
| `K` | Kanakambaram Coral | கனகாம்பரம் | `#C4532D` | `#EE8A66` | `#6E2810` | Introduced in Saree 3 (6×6) |
| `I` | Neelam Indigo | நீலம் | `#253A6E` | `#5674B8` | `#111C3B` | Introduced in Saree 4 (7×7) |

### 5.2 Loom Grid & Silk Flow Interaction
- Each level is an `N × N` grid (`N ∈ {5, 6, 7}`) containing:
  - `K` distinct silk colors, each with exactly **two shuttle endpoints** (`naada`) placed on distinct grid cells.
  - Zero or more **Korvai Crossings** (heddle bridge cells, introduced in Sarees 3–4), never placed on an endpoint cell.
- **Touch & Drag Rules:**
  1. **Start drag:** Touching either endpoint of color `X` starts a fresh path for `X` from that endpoint (clearing any previous path of `X`). Touching any non-endpoint cell already belonging to path `X` resumes dragging `X` from that cell (truncating the tail after it). If the touched cell is a **Korvai Crossing** occupied by two paths, resume the path whose orientation matches the initial drag direction (horizontal → horizontal path, vertical → vertical path).
  2. **Extend orthogonally:** Moving into an orthogonally adjacent cell appends it to the active path, subject to:
     - **Backtrack:** Moving onto the immediately preceding cell pops the last cell cleanly.
     - **Endpoint lock:** Once the active path reaches its matching second endpoint, it stops extending further.
     - **Foreign endpoint block:** A path cannot enter another color's endpoint cell.
     - **Self-intersection:** A path cannot enter a cell it already occupies (except backtracking to `last - 1`, or crossing itself perpendicularly? *Decision: disallow self-crossing even at Korvai Crossings to keep interaction simple and unambiguous*).
     - **Path cutting (forgiving Flow):** Entering a normal cell occupied by another color `Y` truncates `Y`'s path immediately before that cell so the player never has to manually erase before rerouting.
  3. **Korvai Crossing Rules (Heddle Bridges):**
     - A crossing cell has two independent orthogonal tracks: **Horizontal (Weft)** and **Vertical (Warp)**.
     - A path entering a crossing cell horizontally (from left or right) MUST exit straight through horizontally (to right or left) on the next step — it cannot turn 90° inside the crossing. Likewise, vertical entry must exit straight through vertically.
     - Entering a crossing cell along one axis NEVER cuts a perpendicular thread already passing along the other axis. Entering along the *same* axis as another color's path cuts that other color's path at the crossing.
     - Visually, the vertical warp strand renders **over** the horizontal weft strand with a subtle woven drop shadow (or per-crossing over/under parity) so it reads unmistakably as real interlacing silk.
- **Solved Condition:**
  - Every color's path begins at one of its endpoints and ends at its matching endpoint.
  - Every normal cell is occupied by exactly 1 path.
  - Every Korvai Crossing cell is traversed by **both** a horizontal path and a vertical path.
  - *(Note: Any valid player solution that satisfies all rules above is accepted—even if a puzzle happens to allow an alternate valid routing—and the 1-to-1 weave reveal renders the **player's actual woven grid**, not a hardcoded image!)*

### 5.3 Calm Assistance (Undo, Hint, Reset)
- **Undo:** Push a snapshot of all paths onto the undo stack before each committed drag gesture that changes board state (unlimited depth per session).
- **Hint:** Finds the first silk color whose current path does not match the canonical solution, clears any conflicting path segments occupying cells of that canonical path, and **auto-weaves that single silk thread smoothly** across the loom (with a gentle shimmer) so the player learns by watching rather than reading text. Unlimited, zero penalty.
- **Reset:** Clears all woven paths back to empty shuttles (pushing the prior state onto Undo so accidental taps on Reset can be undone!).

---

## 6. The Honest 1-to-1 Weave Reveal & Multi-Band Sarees

When the solved condition triggers on the final drag release (or final cell lock):

1. **Stage 1 — Loom Beat-Up (`0ms → 550ms`):**
   - A carved rosewood loom reed bar sweeps downward from top to bottom of the `N × N` loom, accompanied by a soft tactile haptic pulse (`HapticFeedbackType.LongPress` / `Confirm`).
   - Behind the descending reed, grid lines and shuttle eyelets dissolve cleanly, and each cell transforms in-place into a **fine plain-weave silk square** (criss-cross micro-warp/weft stitch texture) preserving the exact color of the player's woven thread in that cell. At Korvai Crossings, both interlacing colors remain visible (vertical warp woven over horizontal weft).
2. **Stage 2 — Continuous Zoom & Border Tiling (`550ms → 1350ms`):**
   - On the **same continuous canvas**, the player's exact `N × N` woven tile smoothly scales down to border height (`~96dp–112dp`) centered on screen.
   - Simultaneously, woven repeats of **that exact `N × N` tile** unfurl horizontally to the left and right across the full card width. Levels marked `mirrorRepeat = true` horizontally mirror every alternate repeat (`[tile][mirror][tile][mirror]`), reproducing authentic symmetric Kanchipuram *korvai* loom drafts (chevrons, temple teeth, diamonds).
   - Slim burnished Zari selvedge piping and matching upper/lower silk body strips (tinted from the top & bottom rows of the player's weave) fade in cleanly above and below the tiled strip.
   - A subtle dashed gold highlight frames the center unit briefly with a quiet caption (`Your weave · repeated along the karai border`) so the 1-to-1 visual link is unmistakable.
3. **Stage 3 — Cultural Craft Card & Saree Stacking:**
   - Below the shimmering woven strip, the `Undo / Hint / Reset` pill bar cross-fades into a warm parchment craft card displaying:
     - **Tamil script + English motif name** (e.g., `கோபுரம் · Gopuram Arch`)
     - **1–2 sentence Kanchipuram heritage note**
     - **Band progress** (e.g., `Band 4 of 5 woven`)
     - Primary button: **`Next Band →`** (or **`View Completed Saree ✦`** on Band 5 of 5!).
4. **Completed Saree Finale (after Band 5 of a Saree):**
   - Displays all **5 of the player's actual woven border bands stacked vertically** into one cohesive Kanchipuram Saree swatch (separated by fine metallic Zari piping, with subtle living gold shimmer across the entire cloth), celebrates its addition to the **Pattu Petti (Silk Trunk)**, and offers **`Open Pattu Petti`** or **`Next Saree →`**.

---

## 7. Curated Content: 4 Kanchipuram Sarees (20 Handcrafted Bands)

All 4 Sarees are visible and browseable from the Home studio (*assistant call: Sarees 1–4 are all open to explore from the start so a relaxing player is never gated, while within each Saree the 5 bands weave top-to-bottom sequentially—or any solved band can be re-woven anytime*).

| Saree | Tamil & English Title | Grid | Colors | Crossings | Bands (5 per Saree) |
|-------|----------------------|------|--------|-----------|---------------------|
| **1** | **கோவில் கட்டம்** · *Kovil Kattam* (Temple Checks & Borders) | 5×5 | 4 (`C, P, T, Z`) | None | 1. *Kattam* (கட்டம் — Checks)<br>2. *Vairaoosi* (வைரஊசி — Needle Stripes)<br>3. *Rekku* (ரெக்கு — Temple Teeth, mirrored)<br>4. *Gopuram* (கோபுரம் — Temple Arch)<br>5. *Pettu Karai* (பெட்டு கரை — Zari Selvedge) |
| **2** | **மங்கள வைரம்** · *Mangala Vairam* (Auspicious Diamonds) | 5×5 → 6×6 | 4 (`C, P, T, Z`) | None | 1. *Vairam* (வைரம் — Stepped Diamond, mirrored)<br>2. *Rudraksham* (ருத்ராக்ஷம் — Sacred Beads)<br>3. *Thazhampoo* (தாழம்பூ — Pandanus Wave, mirrored)<br>4. *Kalasam* (கலசம் — Temple Finial)<br>5. *Kodi* (கொடி — Running Vine, mirrored) |
| **3** | **கோர்வை முடிச்சு** · *Korvai Mudichu* (Interlaced Weaves) | 6×6 | 4–5 (`+K`) | 1–2 bridges | 1. *Oru Mudichu* (ஒரு முடிச்சு — First Crossing)<br>2. *Irattai Pettu* (இரட்டை பெட்டு — Twin Interlace)<br>3. *Mayil Kan* (மயில் கண் — Peacock Eye, mirrored)<br>4. *Manga* (மாங்கா — Mango Paisley)<br>5. *Ther* (தேர் — Temple Chariot Canopy) |
| **4** | **காஞ்சிப் பட்டு** · *Kanchi Pattu* (Master Heirloom Saree) | 6×6 → 7×7 | 5–6 (`+I`) | 2–3 bridges | 1. *Muthu Seer* (முத்து சீர் — Pearl Garland)<br>2. *Annapakshi* (அன்னபட்சி — Mythical Swan)<br>3. *Yali* (யாளி — Temple Guardian, mirrored)<br>4. *Raja Gopuram* (ராஜ கோபுரம் — Grand Spire)<br>5. *Pattu Pallu* (பட்டுப் பல்லு — Woven Pallu Finale) |

Every level definition stores:
- `id`, `sareeId`, `bandIndex` (0..4), `tamilName`, `englishName`, `heritageNote`
- `gridSize`, `mirrorRepeat`
- `endpoints: Map<SilkColor, Pair<GridCell, GridCell>>`
- `crossings: Set<GridCell>`
- `canonicalSolution: Map<SilkColor, List<GridCell>>`

An automated JUnit verification test (`PuzzleCatalogVerificationTest`) asserts for all 20 levels that `canonicalSolution` starts/ends on exact endpoints, uses only orthogonal steps, covers 100% of normal cells once, passes strictly straight through every crossing along both horizontal and vertical axes, and satisfies `KorvaiLoomEngine.isSolved()`.

---

## 8. Visual Design ("Kanchipuram Atelier" — A + C Blend) & Screens

### Visual Tokens
- **Canvas Parchment (`bg`):** `#F5EFE3` (warm sunlit raw-silk / khadi ivory with subtle horizontal/vertical linen paper micro-grain)
- **Elevated Card (`surface`):** `#FBF7EF` with hairline border `#DFD3BE`
- **Primary Ink (`ink`):** `#2B1A12` (warm rosewood espresso)
- **Muted Ink (`muted`):** `#756153`
- **Accent Gold (`zariAccent`):** `#B8841B` (high-contrast burnished gold on ivory for Tamil headings, active dots, and primary CTAs)
- **Carved Rosewood Loom Frame:** Gradient `#74442A → #4A2616 → #2B140B` with brass corner inlay pins (`#F0C75E`), weaver's draft tick marks along the top and left wood rails, and a deep woven loom bed (`#201510`) with stretched fine warp/weft guide threads (`rgba(235, 200, 145, 0.14)`).
- **Typography:** Editorial Serif (`FontFamily.Serif`) for English screen & motif titles, clean system Sans (`FontFamily.SansSerif`) for Tamil script and quiet captions/buttons, generous vertical spacing, subtle kolam corner hairline frame around primary studio cards.

### Screen Map (4 Calm Screens)
1. **Home Studio (`HomeScreen`):**
   - Minimal top header: `கோர்வை` (burnished gold) / **Korvai Loom** (serif) + **Pattu Petti** button (showing count of woven bands, e.g., `6 / 20`).
   - **Active Saree Card:** Live woven preview of the player's current Saree (showing actual completed woven bands stacked in silk + linen placeholders for remaining bands) with a single warm gold **`Continue Weaving`** CTA.
   - **Saree Collection List (4 cards):** Clean editorial cards for all 4 Kanchipuram Sarees showing Tamil + English title, band completion dots (`● ● ○ ○ ○`), and mini woven preview.
2. **Saree Chapter Screen (`SareeDetailScreen`):**
   - Visual vertical stack of all **5 bands** of the selected Saree rendered as a growing cloth. Solved bands display the player's actual woven silk repeat with living zari shimmer; unsolved bands show a calm unbleached khadi loom strip with the motif's Tamil & English name.
   - Tapping any unlocked band opens `LoomScreen`. When all 5 bands are complete, a prominent **`Admire Full Saree`** toggle shows the seamless 5-band cloth with zero UI gaps.
3. **Loom Play & 1-to-1 Reveal Screen (`LoomScreen`):**
   - Top bar: Back arrow, centered Tamil + English motif title & Band indicator dots, subtle Haptics toggle icon.
   - Center: Square `LoomCanvas` (carved rosewood frame, braided silk paths, carved shuttle circles with dark wood eyelets, wooden heddle bridge inlays for Korvai Crossings) that morphs continuously in-place through Beat-Up → Zoom & Tiling upon solve.
   - Bottom area: Calm 3-pill row (`Undo`, `Hint`, `Reset`) during play, cross-fading smoothly into the **Cultural Heritage Card** + **`Next Band →`** button upon solve.
4. **Pattu Petti — Silk Trunk (`PattuPettiScreen`):**
   - Serene scrollable archive of all completed Kanchipuram Sarees (full 5-band stacked swatches) and individual woven border swatches, each rendered directly from the player's saved woven grids.
   - Tapping any woven swatch expands an inspection sheet showing its full shimmering repeating border, Tamil + English name, heritage note, and a **`Weave Again`** button.

### Persistence
- Stored locally via DataStore Preferences (`korvai_loom_prefs`):
  - Per-level completion status AND the player's actual solved grid snapshot (serialized compactly as an `N×N` color-char string + crossing orientation pairs) so Pattu Petti and Saree previews always display **what the player genuinely wove**.
  - Last active Saree ID + haptics enabled preference (default `true`).

---

## 9. Architecture & Module Layout

```text
app/src/main/java/com/korvailoom/app/
├── MainActivity.kt
├── domain/
│   ├── model/
│   │   ├── SilkColor.kt          // Enum with hex/display tokens
│   │   ├── GridCell.kt           // (row, col), direction helpers
│   │   ├── LoomLevel.kt          // Level & SareeChapter definitions
│   │   └── LoomState.kt          // Active paths, undo stack, solved snapshot
│   ├── engine/
│   │   ├── KorvaiLoomEngine.kt   // Pure drag/extend/backtrack/cut/crossing/solve logic
│   │   └── HintEngine.kt         // Single-thread gentle hint helper
│   └── catalog/
│       └── PuzzleCatalog.kt      // 4 Sarees, 20 handcrafted verified levels
├── data/
│   └── ProgressRepository.kt     // DataStore Preferences persistence of solved weaves
└── ui/
    ├── theme/
    │   └── KorvaiTheme.kt        // Kanchipuram Atelier colors & typography
    ├── canvas/
    │   ├── LoomCanvas.kt         // Interactive Silk Flow + continuous Beat-Up & Tiling reveal
    │   └── WovenClothRenderer.kt // Shared plain-weave micro-stitch, zari shimmer, & border tiling
    ├── navigation/
    │   └── KorvaiNav.kt          // Simple sealed-class state navigation (zero heavy nav deps)
    ├── state/
    │   └── KorvaiViewModel.kt    // StateFlow orchestration for Home, Saree, Loom, PattuPetti
    └── screens/
        ├── HomeScreen.kt
        ├── SareeDetailScreen.kt
        ├── LoomScreen.kt
        └── PattuPettiScreen.kt
```

---

## 10. What's Left to the Builder

- Exact Compose animation durations, easing curves, and zari shimmer velocity tuned for 60–120fps feel.
- Procedural braided-silk stroke layering, shuttle eyelet dimensions, and Korvai Crossing wooden-bridge icon drawing details on Compose `Canvas`.
- Exact handcrafted endpoint placements and canonical paths for each of the 20 motifs (subject to passing `PuzzleCatalogVerificationTest` and producing visually recognizable geometric woven bands when tiled).
- Minor layout padding, safe-area inset handling, and accessibility content descriptions.
