# WIP — Textures Needed

> **STATUS: COMPLETE** for the 26 crop/Magicium textures (delivered via
> `texture_reference/finished-textures/` and integrated into
> `src/main/resources/assets/tensuraagriculture/textures/`).
> **Magicium Farmland:** DONE — dry + moist tops AND dry + moist side
> textures, all integrated (violet theme throughout).
> This document is kept as the record of what was needed and which
> references were used.

Placeholder textures shipped in the jar that needed real pixel art.
Everything is **16×16 PNG (RGBA)** unless noted. Drop finished files at the
exact target paths below (or ship them in a resource pack under the same
`assets/tensuraagriculture/...` paths) and rebuild — no code changes needed.

Reference images live in `texture_reference/wip/references/`:

- `references/tensura/` — icons/entity textures pulled from `tensura-neoforge-2.0.1.5.jar`
- `references/mysticalagriculture/` — essence icons + growth accelerator textures from MA 8.0.30
- `references/mysticalagradditions/` — Insanium tier reference (our Magicium sits above it)
- `references/ours/` — **finished in-mod examples**: flower/essence/seeds
  triples from crops that already have final art. Match this style — the
  Phase E placeholders are the only ones left.

### House style — finished examples (`references/ours/`)

Every crop ships the same three-part set; copy the *structure*, not the
motif:

| Tier | Example crop | Files |
|---|---|---|
| T1 resource | `low_magisteel` is T3 — lowest resource tier shipped is T1 `copper_shell`/`magic_ore`-style; use `low_magisteel` for T3 | `low_magisteel_{flower,essence,seeds}.png` |
| T2 mob | `insectar` (army wasp crop) | `insectar_{flower,essence,seeds}.png` |
| T3 resource | `slime_core`, `low_magisteel` | `slime_core_{flower,essence,seeds}.png`, `low_magisteel_{flower,essence,seeds}.png` |
| T4 resource | `mithril`, `adamantite`-style ingot crops | `mithril_{flower,essence,seeds}.png` |
| T4 mob | `orc` | `orc_{flower,essence,seeds}.png` |
| T4 essence | `elemental_essence` | `elemental_essence_{flower,essence,seeds}.png` |
| Magicium (7) resource | `adamantite`, `skill` | `adamantite_{flower,essence,seeds}.png`, `skill_{flower,essence,seeds}.png` |
| Magicium (7) mob | `daemon`, `life` | `daemon_{flower,essence,seeds}.png`, `life_{flower,essence,seeds}.png` |
| T5 mob | `moonlight`, `ruhk` | `moonlight_{flower,essence,seeds}.png`, `ruhk_{flower,essence,seeds}.png` |

Essence icons are the seed→essence product: they depict the *crafted
material* (ingot, meat, scale, coin…), not a generic gem — look at
`orc_essence.png` / `cattledeer`-style mob essences vs `mithril_essence.png`
for the resource-crop pattern.

Style notes: essence icons should match MA's tier-essence look (small gem /
orb, tier-colored); flower textures are the crop's bloom seen on the crop
block; seed icons are the seed item. The accelerator is a `cube_all` block —
one 16×16 texture wraps the whole cube, same as MA's accelerators.

---

## Crop textures (Phase E placeholders)

Each crop needs **3 files**:

- `src/main/resources/assets/tensuraagriculture/textures/block/flower/<name>_flower.png`
- `src/main/resources/assets/tensuraagriculture/textures/item/essence/<name>_essence.png`
- `src/main/resources/assets/tensuraagriculture/textures/item/seeds/<name>_seeds.png`

### magic_stone (T3 resource crop)

House example (T3 resource): `references/ours/slime_core_{flower,essence,seeds}.png`

Crafted from `tensura:magic_stone`.

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/magic_stone_flower.png` | `references/tensura/magic_stone.png` (source item icon); `references/mysticalagriculture/tertium_essence.png` for palette |
| essence | `textures/item/essence/magic_stone_essence.png` | `references/tensura/magic_stone.png`, `references/tensura/element_core_empty.png`, MA `tertium_essence.png` |
| seeds | `textures/item/seeds/magic_stone_seeds.png` | `references/tensura/magic_stone.png` |

### hipokute_grass (T1 resource crop)

House example (T1–T2): `references/ours/insectar_{flower,essence,seeds}.png`

Crafted from `tensura:hipokute_grass` (Tensura's grass block crop).

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/hipokute_grass_flower.png` | **`references/tensura/hipokute_flower.png`** (Tensura's own flower item — best match), `hipokute_grass_stage0..3.png` (growth stages), `hipokute_grass.png`, `hipokute_seeds.png` |
| essence | `textures/item/essence/hipokute_grass_essence.png` | `references/tensura/hipokute_grass.png`, MA `inferium_essence.png` |
| seeds | `textures/item/seeds/hipokute_grass_seeds.png` | **`references/tensura/hipokute_seeds.png`** |

### bronze_coin (T1)

House example (low tier): `references/ours/insectar_{flower,essence,seeds}.png`

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/bronze_coin_flower.png` | `references/tensura/bronze_coin.png` |
| essence | `textures/item/essence/bronze_coin_essence.png` | `references/tensura/bronze_coin.png`, MA `inferium_essence.png` |
| seeds | `textures/item/seeds/bronze_coin_seeds.png` | `references/tensura/bronze_coin.png` |

### silver_coin (T2)

House example (T2): `references/ours/insectar_{flower,essence,seeds}.png`

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/silver_coin_flower.png` | `references/tensura/silver_coin.png` |
| essence | `textures/item/essence/silver_coin_essence.png` | `references/tensura/silver_coin.png`, MA tier-2 essence style |
| seeds | `textures/item/seeds/silver_coin_seeds.png` | `references/tensura/silver_coin.png` |

### gold_coin (T3)

House example (T3 resource): `references/ours/slime_core_{flower,essence,seeds}.png`

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/gold_coin_flower.png` | `references/tensura/gold_coin.png` |
| essence | `textures/item/essence/gold_coin_essence.png` | `references/tensura/gold_coin.png`, MA `tertium_essence.png` |
| seeds | `textures/item/seeds/gold_coin_seeds.png` | `references/tensura/gold_coin.png` |

### stellar_gold_coin (T5)

House example (T5): `references/ours/moonlight_{flower,essence,seeds}.png`

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/stellar_gold_coin_flower.png` | `references/tensura/stellar_gold_coin.png` |
| essence | `textures/item/essence/stellar_gold_coin_essence.png` | `references/tensura/stellar_gold_coin.png`, MA `supremium_essence.png` / `awakened_supremium_essence.png` |
| seeds | `textures/item/seeds/stellar_gold_coin_seeds.png` | `references/tensura/stellar_gold_coin.png` |

### megalodon (T4 mob crop)

House example (T4 mob): `references/ours/orc_{flower,essence,seeds}.png`

Soul crop — seed = 4 soul jars + 4 Imperium Essence; essence crafts
`raw_megalodon_meat` (+ soul extraction back to souls).

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/megalodon_flower.png` | `references/tensura/megalodon.png` (entity texture — big sea predator), `references/tensura/raw_megalodon_meat.png` |
| essence | `textures/item/essence/megalodon_essence.png` | `references/tensura/megalodon.png`, `raw_megalodon_meat.png`, `megalodon_meat.png`, `megalodon_sashimi.png`, `cooked_megalodon_meat.png` |
| seeds | `textures/item/seeds/megalodon_seeds.png` | `references/tensura/megalodon.png`, meat icons |

### cattledeer (T2 mob crop)

House example (T2 mob): `references/ours/insectar_{flower,essence,seeds}.png`

Soul crop — essence crafts `cattledeer_beef` (+ soul extraction).

| File | Target | References |
|---|---|---|
| flower | `textures/block/flower/cattledeer_flower.png` | `references/tensura/cattledeer.png` (entity texture — deer/cow hybrid), `cattledeer_beef.png` |
| essence | `textures/item/essence/cattledeer_essence.png` | `references/tensura/cattledeer.png`, `cattledeer_beef.png`, `cattledeer_steak.png`, `bucket_of_cattledeer_milk.png` |
| seeds | `textures/item/seeds/cattledeer_seeds.png` | `references/tensura/cattledeer.png` |

---

## Standalone textures

### magicium_essence (item icon, 16×16)

- **Target:** `src/main/resources/assets/tensuraagriculture/textures/item/essence/magicium_essence.png`
- Currently a generated placeholder (model already points at this path).
- **References:** `references/mysticalagriculture/awakened_supremium_essence.png`,
  `supremium_essence.png`, `tertium_essence.png`,
  `references/mysticalagradditions/insanium_essence.png`.
- Magicium is tier **7**, one above MA's Awakened Supremium — suggest a
  distinct color (e.g. bright white/violet or prismatic) so it doesn't read
  as a reskin.

### magicium_growth_accelerator (block texture, 16×16, `cube_all`)

- **Target:** `src/main/resources/assets/tensuraagriculture/textures/block/magicium_growth_accelerator.png`
- Single texture wraps all faces — match MA's accelerator silhouette/palette
  so it reads as the same family at range 63.
- **References:** `references/mysticalagriculture/awakened_supremium_growth_accelerator.png`,
  `supremium_growth_accelerator.png`, `imperium_growth_accelerator.png`,
  `inferium_growth_accelerator.png`.
- Distinguish it from Awakened Supremium (range 54) — e.g. brighter core /
  extra ornament — since it's our top-tier accelerator.

---

## Still needed

*Nothing — all textures delivered.* The Magicium Farmland section below is
kept as the record of what was requested.

### magicium_farmland — dry + moist top textures (16×16 each) — DONE

Magicium Farmland no longer borrows MA's `infused_farmland` model — it has
its own model (`tensuraagriculture:block/magicium_farmland[_moist]`) using
vanilla dirt for the sides and a custom top texture. Two files needed:

- `src/main/resources/assets/tensuraagriculture/textures/block/magicium_farmland.png` (dry)
- `src/main/resources/assets/tensuraagriculture/textures/block/magicium_farmland_moist.png` (moist, moisture=7)

**Templates to paint over:** `magicium_farmland/magicium_farmland_dry_TEMPLATE.png`
and `magicium_farmland/magicium_farmland_moist_TEMPLATE.png` (in the
`magicium_farmland/` subfolder, with its own README). Currently vanilla
farmland art as placeholder. Same UV layout as vanilla farmland — the top
face spans the full 16×16, `uv [0,1,16,16]` on the sides is unused dirt.

Note: RESOLVED — the model originally kept MA's `tintindex` faces, so
MA's tier-color handler tinted the top gold (Magicium = `0xFFD700`),
which was the orange cast. `tintindex` is now stripped; both textures
render as painted.

References: vanilla `farmland.png`/`farmland_moist.png` (the templates),
`references/mysticalagriculture/` accelerator textures for the tier-7
palette.

## Magicium gear line placeholders (10 PNGs)

New Magicium items ship with **placeholder art** borrowed from
MA/Agradditions/our own paxels until real art arrives.

**Templates + README:** `magicium_gear/` subfolder — paint over the
`*_TEMPLATE.png` files and drop results into `src/main/resources` at the
target paths below.

| Placeholder (in `src/main/resources/assets/tensuraagriculture/textures/`) | Currently shows | Real art goes to |
|---|---|---|
| `item/magicium_ingot.png` | Awakened Supremium ingot | same path |
| `item/magicium_gemstone.png` | Awakened Supremium gemstone | same path |
| `item/magicium_nugget.png` | Awakened Supremium nugget | same path |
| `item/magicium_coal.png` | Insanium coal | same path |
| `item/magicium_apple.png` | Insanium apple | same path |
| `item/magicium_upgrade.png` | Awakened Supremium upgrade | same path |
| `item/magicium_paxel.png` | Hihi'Irokane paxel | same path |
| `block/magicium_coal_block.png` | Insanium coal block | same path |
| `block/magicium_ingot_block.png` | Awakened Supremium ingot block | same path |
| `block/magicium_gemstone_block.png` | Awakened Supremium gemstone block | same path |

## Checklist

- [x] magic_stone flower / essence / seeds
- [x] hipokute_grass flower / essence / seeds
- [x] bronze_coin flower / essence / seeds
- [x] silver_coin flower / essence / seeds
- [x] gold_coin flower / essence / seeds
- [x] stellar_gold_coin flower / essence / seeds
- [x] megalodon flower / essence / seeds
- [x] cattledeer flower / essence / seeds
- [x] magicium_essence.png
- [x] magicium_growth_accelerator.png
- [x] magicium_farmland.png (dry) — pale violet, delivered
- [x] magicium_farmland_moist.png (moist) — deep indigo, delivered
- [ ] magicium_ingot.png (placeholder: awakened supremium ingot)
- [ ] magicium_gemstone.png (placeholder: awakened supremium gemstone)
- [ ] magicium_nugget.png (placeholder: awakened supremium nugget)
- [ ] magicium_coal.png (placeholder: insanium coal)
- [ ] magicium_apple.png (placeholder: insanium apple)
- [ ] magicium_upgrade.png (placeholder: awakened supremium upgrade)
- [ ] magicium_paxel.png (placeholder: hihiirokane paxel)
- [ ] magicium_coal_block.png (placeholder: insanium coal block)
- [ ] magicium_ingot_block.png (placeholder: awakened supremium ingot block)
- [ ] magicium_gemstone_block.png (placeholder: awakened supremium gemstone block)

(36 PNGs total. Mirrors the "Needs real art" section of
`docs/testing_checklist.md`.)
