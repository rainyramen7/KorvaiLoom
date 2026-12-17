# Korvai Loom — 10-Saree Volumes & Heirloom Share Card Plan

**Spec:** `docs/superpowers/specs/2026-12-16-korvai-expansion-share-design.md`
**Branch:** `feat/ten-sarees-and-sharing`

## Tasks
1. **Model & Volume Foundations:** Add 4 authentic dyes (`E, A, V, B`) to `SilkColor`, add `LoomVolume` enum (`FOUNDATIONS`, `INTERLACE`, `HEIRLOOM`), attach `volume` to `SareeChapter`, add `weaverName` to `UserProgress` / `ProgressRepository` / `KorvaiViewModel`, update `SilkColor.fromCode` and codec tests.
2. **6 New Curated Sarees (30 Verified Motif Bands):** Author `kovil_thoranam`, `ganga_jamuna`, `mayil_chakram`, `panchavarnam`, `muhurtham_pattu`, and `aayiram_butta` in `PuzzleCatalog` (reordering `kanchi_pattu` as the 10th Saree while preserving all existing IDs), and expand `PuzzleCatalogVerificationTest` to replay-verify all **50 bands** across 10 Sarees and 3 Volumes.
3. **Vertical 4:5 Heirloom Share Card Renderer & FileProvider:** Configure `FileProvider` + `file_paths.xml`, create `SareeShareCardRenderer` (offscreen `1080×1350` PNG renderer + Compose preview card + `ShareSareeHelper` intent launcher), and unit-test signature formatting, layout metrics, and share-card data validation.
4. **Home Volume Grouping & Share Preview Sheet UI:** Add compact volume filter pills (`All · Foundations · Interlace · Heirloom`) and editorial volume headers to `HomeScreen`, add `ShareSareeSheet` (live 4:5 preview + editable weaver signature + `Share Card` button), and wire **`Share Saree`** into both `SareeDetailScreen` (Full Saree finale) and `PattuPettiScreen` (Completed Sarees).
5. **Final Review, Full Suite Verification & Pixel Deployment:** Run fresh whole-branch review, fix any Important findings via TDD, verify all tests + APK build, merge to `main`, and install/launch on the connected Pixel.
