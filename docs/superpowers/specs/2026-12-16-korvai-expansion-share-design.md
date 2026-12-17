# Korvai Loom — 10-Saree Volumes & Heirloom Share Card Design

**Date:** 2026-12-16  
**Builds on:** `2026-12-16-korvai-loom-design.md`  
**Status:** Approved

---

## 1. Intent
Expand **Korvai Loom** from 4 Sarees (20 bands) to **10 curated Kanchipuram Sarees (50 handcrafted, engine-verified bands)** organized into **3 Tamil Loom Volumes**, and add a calm, completely offline **Vertical 4:5 Heirloom Share Card (1080×1350 PNG)** so weavers can share their unique completed 5-band sarees—signed with their optional weaver's name—via Android's native Share Sheet.

---

## 2. Three Curated Volumes & 4 Heritage Silk Dyes

### New Authentic Tamil Silk Dyes (backward-compatible single-char codes)
| Key | Name | Tamil | Base | Highlight | Shadow |
|-----|------|-------|------|-----------|--------|
| `E` | Pachai Emerald | பச்சை | `#1B6B46` | `#3DAA75` | `#0D3B25` |
| `A` | Arakku Lac Maroon | அரக்கு | `#6E1423` | `#A83246` | `#3D0811` |
| `V` | Vadamalli Magenta | வாடாமல்லி | `#8F1D5E` | `#CC4B93` | `#4E0B32` |
| `B` | Kathiripoo Aubergine | கத்திரிப்பூ | `#4E2A63` | `#8554A1` | `#291336` |

### 3 Volumes (10 Sarees · 50 Bands)
1. **Volume I — அடிப்படை நெசவு · *Foundations of the Loom*** (`5×5 → 6×6`, Pure Flow, 0 crossings)
   - 1. `kovil_kattam` — கோவில் கட்டம் · *Kovil Kattam* (5×5, existing)
   - 2. `mangala_vairam` — மங்கள வைரம் · *Mangala Vairam* (5×5 → 6×6, existing)
   - 3. `kovil_thoranam` — கோவில் தோரணம் · *Kovil Thoranam* (5×5 → 6×6, mirror-rich kolam & mango-leaf garlands, introduces `E` Emerald)
2. **Volume II — கோர்வை அழகு · *Korvai Interlace*** (`6×6`, 1–2 Korvai Crossings)
   - 4. `korvai_mudichu` — கோர்வை முடிச்சு · *Korvai Mudichu* (6×6, existing)
   - 5. `ganga_jamuna` — கங்கா ஜமுனா · *Ganga Jamuna* (6×6, twin-contrast Emerald & Crimson river borders)
   - 6. `mayil_chakram` — மயில் சக்கரம் · *Mayil Chakram* (6×6, Peacock & Emerald plume/wheel weaves)
   - 7. `panchavarnam` — பஞ்சவர்ணம் · *Panchavarnam* (6×6, five-dye festival silk, introduces `B` Aubergine)
3. **Volume III — பெருங்கலைப் பட்டு · *Master Heirloom Silks*** (`6×6 → 7×7`, 2–3 Korvai Crossings)
   - 8. `muhurtham_pattu` — முஹூர்த்தப் பட்டு · *Muhurtham Pattu* (6×6 → 7×7, bridal silk introducing `A` Arakku Maroon)
   - 9. `aayiram_butta` — ஆயிரம் புட்டா · *Aayiram Butta* (7×7, thousand-motif brocade introducing `V` Vadamalli Magenta)
   - 10. `kanchi_pattu` — காஞ்சிப் பட்டு · *Kanchi Pattu* (6×6 → 7×7, existing crowning master saree)

All existing level IDs (`s1_*`..`s4_*`) and saree IDs remain unchanged for 100% backward compatibility with DataStore saves already on device.

---

## 3. Vertical 4:5 Heirloom Saree Share Card (Offline)
- **Trigger Points:** **`Share Saree`** CTA on `SareeDetailScreen` (`admireFullSaree` finale view) and on every Completed Saree card in `PattuPettiScreen`.
- **Share Preview Sheet:** Modal bottom sheet displaying a live 4:5 preview of the player's actual woven 5-band Saree card, an optional **Weaver's Name** text field (persisted in DataStore as `weaver_name`, trimmed to 32 chars; defaults to `"Handwoven on Korvai Loom"` when blank, or `"Woven by <Name>"` with a calligraphic gold flourish when provided), and a **`Share Card`** button.
- **High-Res Export (`1080 × 1350` PNG):**
  - Rendered on `Dispatchers.Default` via `android.graphics.Canvas` / `Bitmap.createBitmap(1080, 1350, ARGB_8888)`.
  - Visual anatomy: warm khadi-ivory parchment `#F5EFE3` with subtle linen grain, carved kolam double-hairline frame + brass corner dots, Tamil + English Saree heading + Volume badge, all 5 of the player's exact woven bands rendered with plain-weave micro-stitch silk texture, burnished zari selvedge dividers, and woven silk *pallu* tassel fringe at the bottom of the cloth, followed by the 5-motif Tamil colophon, weaver's signature line, and subtle `Korvai Loom` mark.
  - Saved into `cacheDir/shared_sarees/korvai_<sareeId>.png` and shared via `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`) + `Intent.ACTION_SEND` (`image/png`, `FLAG_GRANT_READ_URI_PERMISSION`). Zero runtime permissions or network access.
