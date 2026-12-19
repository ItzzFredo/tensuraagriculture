# Pixel Art Needed

Everything below is currently a **placeholder** generated procedurally.
Replace with real pixel art when ready — drop the files at the exact paths
and rebuild; no code changes needed.

## Required

### 1. Prodigy skill icon

- **Path:** `src/main/resources/assets/tensuraagriculture/textures/skill/unique/prodigy.png`
- **Size:** 32×32 PNG (RGBA)
- **Shown:** in the Tensura skill menu / skill selection screen, next to
  the skill name and mode button. Tensura renders these at 32×32.
- **Style reference:** Tensura's own skill icons live in its jar at
  `assets/mysticism/textures/skill/<type>/<skill>.png` (e.g.
  `unique/scholar.png`, `unique/provider.png`). Prodigy is
  `SkillType.UNIQUE`, so it belongs under `unique/`.
- **Concept suggestion:** open book / graduating cap / star — anything
  reading "fast learner". Avoid text; icons are tiny.

### 2. Talent tree GUI background

- **Path:** `src/main/resources/assets/tensuraagriculture/textures/gui/prodigy_tree.png`
- **Size:** 512×320 PNG (RGBA) — the screen is larger than the panel;
  the texture is stretched to fill the viewport, so design it to tile
  gracefully or keep detail centered.
- **Shown:** behind the Prodigy talent tree (Phase 4). The screen pans
  and zooms the *nodes*; this texture is drawn as a fixed backdrop.
- **Style suggestion:** dark parchment / arcane panel, subtle border,
  faint inner pattern. Keep the center relatively clean — node lines
  and icons draw on top.
- **Note:** the GUI also draws node icons using vanilla item sprites —
  no per-node art is needed.

### 3. Magicium Essence icon (Phase D)

- **Path:** `src/main/resources/assets/tensuraagriculture/textures/item/magicium_essence.png`
- **Size:** 16×16 PNG (RGBA)
- **Currently:** reuses MA's `awakened_supremium_essence` texture as a
  stand-in (see `models/item/magicium_essence.json`).
- **Style suggestion:** a tier essence above Supremium — gold/white gem
  or ingot, matching MA's essence icons (`textures/item/*_essence.png`).
- **If you add the PNG,** update the model's `layer0` to
  `tensuraagriculture:item/magicium_essence`.

## Not needed

- Node icons — reuse vanilla/Tensura item textures via JSON config.
- Branch colors — configured in code, not textures.
- Crop/item/potion textures — all complete except magicium_essence above
  (verified: every item model resolves, all ~50 crops have
  flower/essence/seeds PNGs).

## If you make art elsewhere

Textures can also live in a resource pack (`assets/tensuraagriculture/...`)
— same paths — so you can ship art separately from the jar if preferred.
