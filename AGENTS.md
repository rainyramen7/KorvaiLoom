# Korvai Loom — Agent Guidelines

Offline-first Android puzzle game rooted in Tamil Kanchipuram *korvai* silk weaving (Kotlin, Jetpack Compose, Material 3, `minSdk = 26`, `compileSdk`/`targetSdk = 36`).

## Verify Changes
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
Always keep `PuzzleCatalogVerificationTest.kt` green after editing motifs or engine rules — it replays all 50 handcrafted motif bands through `KorvaiLoomEngine`.

## Architecture Map
- `domain/model/` — `SilkColor`, `GridCell`, `LoomLevel`, `LoomState`, `WovenSnapshot`, `CustomWeave`
- `domain/engine/` — `KorvaiLoomEngine`, `FreeWeaveEngine`, `HintEngine`
- `domain/catalog/` — `PuzzleCatalog` (10 sarees / 50 bands across 3 volumes)
- `data/` — `ProgressRepository` (DataStore) and string codecs (`WovenSnapshotCodec`, `CustomWeaveCodec`)
- `audio/` — procedural Carnatic Mohanam synth (`CarnaticWaveSynth`) and 4-stream `SoundPool` (`KorvaiSoundEngine`)
- `ui/canvas/` — `LoomCanvas`, `WovenClothRenderer` (`WovenTileCache`, `BandSheenCache`)
- `ui/sensor/` — `TiltShimmerMath` and lifecycle-aware `TiltShimmerSensor`
- `ui/share/` — 4:5 heirloom PNG renderer (`SareeShareCardRenderer`, `SareeShareCardSpec`, `ShareSareeSheet`)
- `ui/screens/` & `ui/state/` — `HomeScreen`, `LoomScreen`, `FreeWeaveScreen`, `PattuPettiScreen`, `SareeDetailScreen`, `KorvaiViewModel`

## Non-Obvious Invariants

### Rendering & Performance
- **Cache discipline (`WovenClothRenderer.kt`):** `WovenTileCache` is a byte-bounded LRU (`MAX_CACHE_BYTES = 12 * 1024 * 1024`). Pass `cacheTile = false` for rapidly changing previews (as `FreeWeaveScreen.kt` does) to prevent cache thrashing.
- **No per-frame shader allocations:** Reuse `BandSheenCache` and translate piping/sheen glints via GPU matrix transforms. Do not allocate `Brush`/native `Shader` objects per frame or trigger idle GPU wakeups.

### Tilt Shimmer & Sensors
- **Direct physical sweep (`TiltShimmerMath.kt`):** Map gravity directly into a clamped `[0.02f, 0.98f]` light position with **no modulo wraparound or phase teleportation**. Keep `isFinite()` guards against `NaN`/`Infinity` inputs and keep `TiltShimmerSensor` lifecycle-aware.

### Audio
- **Stay on `SoundPool` (`KorvaiSoundEngine.kt`):** Synthesize compact procedural WAVs once into app cache on the background `korvai-sfx-init` executor. Do not regress to per-event `AudioTrack` allocations or blocking sleeps, and keep pause/release paths safe against `released`.

### Persistence & Share Cards
- **Backward-compatible codecs:** Changes to `WovenSnapshotCodec` or `CustomWeaveCodec` must continue decoding existing saved progress and custom weaves cleanly; update their unit tests alongside format changes.
- **Share card bounds:** Keep `SareeShareCardRenderer` text fitting and `FileProvider` error handling intact when editing `SareeShareCardSpec` or `ShareSareeSheet`.

### Release & Branding
- **Package vs. launcher label:** Keep `namespace` / `applicationId` as `com.korvailoom.app`, while `app_name` in `app/src/main/res/values/strings.xml` is intentionally `Korvai`.
- **Signing & assets:** Release builds use untracked `keystore.properties` (and `korvailoom-release.jks`), falling back to debug signing when absent. Never commit keystores or passwords. Keep `PRIVACY.md` aligned with offline-only behavior.
