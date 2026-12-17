# Korvai Loom v1.1 — Tilt Shimmer, Carnatic Soundscape & Free-Weave Studio Design

**Date:** 2026-12-16  
**Builds on:** `v1.0.0` (`main` `8376b49`)

---

## 1. Tilt-Reactive Metallic Zari Shimmer
- Uses Android's low-power `Sensor.TYPE_GRAVITY` (falling back to `Sensor.TYPE_ACCELEROMETER`) registered strictly while the composable is active & resumed (`LifecycleEventEffect` / `DisposableEffect`), zero background drain.
- Low-pass filters tilt `(gx, gy)` into a normalized offset combined with a slow ambient drift via `TiltShimmerMath.combinePhase(basePhase, tiltOffset)`.
- Exposed via `rememberTiltShimmerPhaseState(enabled, durationMillis, label): State<Float>` with deferred `.value` reads inside `onDrawBehind` (0 recompositions/sec).
- Wired into `HomeScreen`, `SareeDetailScreen`, `PattuPettiScreen`, `LoomCanvas`, and `FreeWeaveScreen`.

## 2. Subtle Carnatic & Handloom Soundscape
- 100% offline procedural 16-bit PCM DSP synthesizer (`CarnaticWaveSynth.kt`, 22,050 Hz mono) pre-generating tiny cached buffers played via `KorvaiSoundEngine` (`AudioTrack`):
  - **Shuttle Glide Tick:** 22ms soft wood-and-silk impulse when dragging into a new cell or painting a free-weave cell.
  - **Mohanam Raga Chime:** Warm plucked pentatonic harmonic tones (`Sa, Ri2, Ga3, Pa, Da2, Sa', Ri2', Ga3'`) ascending gently as each silk shuttle connects.
  - **Reed Beat-Up Thud:** Warm low wooden resonance (~125 Hz) as the carved rosewood reed sweeps downward.
  - **Border Bloom Chord:** Serene 3-note Mohanam triad (`Sa + Pa + Sa'`) softly swelling as the woven border tiles.
- Persisted `soundEnabled: Boolean = true` in DataStore (`ProgressRepository`), with a clean **`Sound` / `Muted`** toggle on `LoomScreen` and `FreeWeaveScreen`.

## 3. Free-Weave Studio (*சொந்த நெசவு · Sondha Nesavu*)
- Calm creative sandbox reachable from `HomeScreen` (`Free-Weave ✦`) and editable/shareable from **Pattu Petti**.
- Features:
  - Live repeating **Kanchipuram Border Preview** (`WovenBorderStrip` with tilt-reactive zari shimmer) updating in real time as you weave.
  - Interactive carved rosewood loom canvas (`5×5` or `6×6` grid size toggle, `Straight` / `Mirrored` repeat toggle, `Symmetry H` mirror-painting toggle, `Undo`, `Fill`, `Clear`).
  - Scrollable **10-Dye Silk Spool Palette** (all 10 authentic Tamil silk dyes).
  - Save custom named motifs (`CustomWeave`: `id`, `title`, `snapshot`, `createdAtMillis`) locally via DataStore (`CustomWeaveCodec`) into **Pattu Petti** under **"Your Custom Weaves (சொந்த நெசவு)"**.
  - Export any saved custom weave as a signed **Vertical 4:5 Heirloom Share Card (`1080×1350` PNG)** featuring 3 stacked silk-and-zari border repeats, woven *pallu* tassel fringe, custom Tamil/English heading, and the player's **Weaver's Signature**.
