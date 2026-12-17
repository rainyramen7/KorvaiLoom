# Korvai Loom (கோர்வை)

A calm, tactile, offline-first Android puzzle app rooted in the Tamil Kanchipuram *korvai* handloom silk-weaving tradition.

Drag lustrous silk threads between wooden shuttles across a carved rosewood loom to weave authentic temple-border motifs—then watch the wooden reed beat down and transform **your exact woven threads 1-to-1** into a shimmering, repeating Kanchipuram saree border.

## Highlights
- **10 Curated Kanchipuram Sarees (50 Handcrafted, Verified Motif Bands)** organized into **3 Loom Volumes**:
  - **Volume I — அடிப்படை நெசவு · Foundations of the Loom** *(5×5 → 6×6 · Pure Flow)*: *Kovil Kattam*, *Mangala Vairam*, *Kovil Thoranam*
  - **Volume II — கோர்வை அழகு · Korvai Interlace** *(6×6 · 1–2 Korvai Crossings)*: *Korvai Mudichu*, *Ganga Jamuna*, *Mayil Chakram*, *Panchavarnam*
  - **Volume III — பெருங்கலைப் பட்டு · Master Heirloom Silks** *(6×6 → 7×7 · 2–3 Korvai Crossings)*: *Muhurtham Pattu*, *Aayiram Butta*, *Kanchi Pattu*
- **10 Authentic Tamil Silk Dyes:** Kumkum Crimson, Mayil Peacock, Haldi Turmeric, Pure Metallic Zari Gold, Kanakambaram Coral, Neelam Indigo, Pachai Emerald, Arakku Lac Maroon, Vadamalli Magenta, and Kathiripoo Aubergine.
- **Honest 1-to-1 Woven Reveal:** Every repeating border tile and stacked 5-band saree is rendered directly from the exact grid you wove, with plain-weave micro-stitch silk texture and living metallic zari shimmer.
- **Pattu Petti (Silk Trunk) & 4:5 Heirloom Share Cards:** Browse all your woven borders and completed sarees, add your optional **Weaver's Signature**, and export a crisp `1080×1350` PNG poster via Android's native Share Sheet.
- **Relaxing & Zero-Stress:** Offline-only, zero timers, zero ads or accounts, unlimited Undo, zero-penalty visual Hints, and gentle tactile haptics.

## Build & Test
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

## Tech Stack
- Kotlin, Jetpack Compose, Material 3
- Custom Compose `Canvas` procedural loom & offscreen LRU `ImageBitmap` woven-cloth renderer
- AndroidX DataStore Preferences & `FileProvider`
- Pure-Kotlin domain engine with 31 JUnit tests (including full engine-replay verification of all 50 motif bands)
