# Magicium Gear — texture work in progress

**Status:** DONE — all 9 textures delivered via `finished-textures/item/`
and `finished-textures/block/` and integrated into `src/main/resources`.
Note: `finished-textures/` also contains a root-level
`magicium_coal_block.png` (6.5KB) which is the version live in-game; the
`block/magicium_coal_block.png` (542B) is an older draft.

Placeholder art for the Magicium gear line (commit `f8c5231`). The `*_TEMPLATE.png`
files are the current in-game placeholders (borrowed from MA/Agradditions tier
items) — paint over them or replace outright.

All textures are **16×16 PNG**.

## Item icons → `src/main/resources/assets/tensuraagriculture/textures/item/`

| Template | Target file | Notes |
|---|---|---|
| `magicium_ingot_TEMPLATE.png` | `magicium_ingot.png` | Top-tier ingot; prosperity-ingot silhouette but Magicium-colored (violet/gold?). |
| `magicium_gemstone_TEMPLATE.png` | `magicium_gemstone.png` | Gem variant of the ingot. |
| `magicium_nugget_TEMPLATE.png` | `magicium_nugget.png` | Small chunk. |
| `magicium_coal_TEMPLATE.png` | `magicium_coal.png` | Fuel item — should read as "coal" (dark, lumpy), maybe with a magic glow. |
| `magicium_apple_TEMPLATE.png` | `magicium_apple.png` | Food item; golden-apple style base is fine. |
| `magicium_upgrade_TEMPLATE.png` | `magicium_upgrade.png` | Machine upgrade — MA upgrade items are small chips/cores; ours should look a tier above `awakened_supremium_upgrade`. |

## Block textures → `src/main/resources/assets/tensuraagriculture/textures/block/`

| Template | Target file | Notes |
|---|---|---|
| `magicium_ingot_block_TEMPLATE.png` | `magicium_ingot_block.png` | Storage block — typical "block of X" texture (ingot pattern). |
| `magicium_gemstone_block_TEMPLATE.png` | `magicium_gemstone_block.png` | Gem-block pattern. |
| `magicium_coal_block_TEMPLATE.png` | `magicium_coal_block.png` | Coal-block pattern. |

## Style references

- `magicium_essence_REFERENCE.png` — our finished Magicium Essence icon; use it
  as the palette/motif anchor for the whole gear line (already has real art,
  nothing to do).
- `insanium_coal_block_REFERENCE.png` / `supremium_coal_block_REFERENCE.png` —
  Agradditions coal-block icons for comparison. Note: there is no
  "awakened supremium" coal — Agradditions' coal line tops out at Insanium
  and MA has no coal blocks at all.
- Our finished paxel/tool icons live in `src/main/resources/assets/tensuraagriculture/textures/item/` (e.g. `hihiirokane_paxel.png`, `adamantite_paxel.png`).
- MA's upgrade icons for comparison: extract from `MysticalAgriculture-1.21.1-8.0.30.jar` → `assets/mysticalagriculture/textures/item/*_upgrade.png`.
- Agradditions coal/apple icons: `MysticalAgradditions-1.21.1-8.0.16.jar` → `assets/mysticalagradditions/textures/item/insanium_coal.png`, `insanium_apple.png`.
