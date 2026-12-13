# Tensura Agriculture — Crop & Seed Design Reference

How the crops are structured, which mob each seed belongs to, and which texture art to use. Intended for an AI (or human) assigning pixel art to the 35 new crops.

---

## How it works

Mystical Agriculture (MA) generates the seed recipe automatically for every registered crop:

- **Resource crops** → Infusion Altar: `<crop>_seeds` (base) + **4× crop material item** + **4× tier essence** → `<crop>_seeds`.
- **Mob crops** → Infusion Altar: `<crop>_seeds` (base) + **soul jar of the mob** (filled via Soulium Dagger) + **4× tier essence** → `<crop>_seeds`.
- Tier essences: T1=Inferium, T2=Prudentium, T3=Tertium, T4=Imperium, T5=Supremium.
- Each crop essence (`mysticalagriculture:<crop>_essence`) uncrafts back into Tensura material(s) via shaped recipes — **more essence per rarer drop** (see tables).

Texture files needed per crop (all under `src/main/resources/assets/tensuraagriculture/textures/`):

| File | Size | Path |
|---|---|---|
| `<crop>_flower.png` | 32×32 | `block/flower/` |
| `<crop>_seeds.png` | 16×16 | `item/seeds/` |
| `<crop>_essence.png` | 16×16 | `item/essence/` |

---

## MOB CROPS — one seed per mob (soul jar + essence)

| Crop ID | Mob(s) | Tier | Essence → material recipes |
|---|---|---|---|
| `giant_ant` | Giant Ant | 2 | 4 essence → Giant Ant Carapace; 6 → Giant Ant Leg |
| `insectar` | Army Wasp | 2 | 4 → Insectar Carapace |
| `black_spider` | Black Spider | 2 | 4 → Spider Fang; 6 → Steel Thread; 8 → Sticky Thread |
| `evil_centipede` | Evil Centipede | 2 | 4 → Centipede Stinger |
| `giant_bat` | Giant Bat | 2 | 4 → Giant Bat Wing |
| `tempest_serpent` | Tempest Serpent | 2 | 4 → Serpent Scale; 6 → Raw Serpent Meat |
| `knight_spider` | Knight Spider | 3 | 4 → Knight Spider Carapace; 6 → Knight Spider Leg |
| `unicorn` | Unicorn | 3 | 4 → Unicorn Horn |
| `hell_moth` | Hell Moth **+ Hell Caterpillar** | 3 | 4 → Hell-Moth Silk; 6 → Gehenna-Moth Silk |
| `armorsaurus` | Armorsaurus | 3 | 4 → Scale; 6 → Shell; 8 → Raw Armorsaurus Meat |
| `blade_tiger` | Blade Tiger | 3 | 4 → Tail; 6 → Raw Blade Tiger Meat |
| `sissie` | Sissie | 3 | 4 → Fin; 6 → Tooth; 8 → Raw Sissie Meat |
| `spear_toro` | Spear Toro | 3 | 4 → Fin; 6 → Raw Spear Toro Meat |
| `one_eyed_owl` | One-Eyed Owl | 3 | 4 → Invisible Feather |
| `dragon_peacock` | Dragon Peacock | 3 | 4 → Dragon Peacock Feather |
| `lizardman` | Lizardman | 3 | 4 → Dragon Essence |
| `pegacorn` | Pegacorn (rare unicorn) | 4 | 6 → Unicorn Horn |
| `basilisk` | Basilisk | 4 | 6 → Dragon Essence |
| `charybdis` | Charybdis | 4 | 6 → Charybdis Scale; 8 → Dragon Essence; 9 → Raw Charybdis Meat |
| `orc` | Orc + Orc Disaster + Orc Lord | 4 | 6 → Royal Blood |
| `daemon` | Lesser + Greater + Arch Daemon | 5 | 8 → Daemon Essence |

Notes:
- "Insectar Carapace" drops from the **Army Wasp** entity — the crop is named `insectar` because that's the item name players know.
- Multi-entity crops (hell_moth, orc, daemon) share one soul type — a soul jar from ANY of those mobs works.
- Soul jar fill requirement scales with tier (12/20/35/60 souls).

## RESOURCE CROPS — shared materials (item/tag + essence, no soul jar)

These drop from many different mobs or aren't mob drops at all, so they stay material-based. Higher tier = more essence needed to uncraft.

| Crop ID | Tier | Seed material | Essence cost → material |
|---|---|---|---|
| `monster_leather_d` | 1 | Monster Leather (D) | 2 → leather D |
| `monster_leather_c` | 2 | Monster Leather (C) | 4 → leather C |
| `monster_leather_b` | 3 | Monster Leather (B) | 4 → leather B |
| `monster_leather_a` | 4 | Monster Leather (A) | 6 → leather A |
| `monster_leather_special_a` | 5 | Monster Leather (Special A) | 8 → leather Special |
| `beast_horn` | 2 | Beast Horn | 4 → horn (drops from Horned Bear + Horned Rabbit) |
| `copper_shell` | 2 | Copper Shell | 4 → shell (crafting material, no mob) |
| `marionette_heart` | 3 | Marionette Heart | 4 → heart (no Marionette entity exists) |
| `dragon_knuckle` | 4 | Dragon Knuckle | 6 → knuckle (advancement/boss reward) |
| `elemental_essence` | 5 | Elemental Essence | 8 → essence (10+ elemental mobs drop it) |
| `moonlight` | 5 | Moonlight | 8 → moonlight (equipment material) |
| `ruhk` | 5 | Ruhk | 8 → ruhk (equipment material) |
| `zane_blood` | 5 | Zane Blood | 8 → blood (bloodline item) |

## Texture assignment guide

The 105 PNGs in `texture_reference/finished-textures/` were drawn per MATERIAL. Mob crops need per-MOB names — reuse/adapt these sets (rename `<old>` → `<crop>`):

| New crop | Reuse art from (in finished-textures/) |
|---|---|
| `giant_ant` | `carapace_*` (best fit) |
| `insectar` | `carapace_*` (variant) or `giant_ant_carapace`-style |
| `black_spider` | `spider_fang_*` or `steel_thread_*`/`sticky_thread_*` |
| `evil_centipede` | `centipede_stinger_*` |
| `giant_bat` | `giant_bat_wing_*` |
| `tempest_serpent` | `serpent_scale_*` |
| `knight_spider` | `carapace_*` (other variant) |
| `unicorn` | `unicorn_horn_*` |
| `hell_moth` | `hell_moth_silk_*` or `gehenna_moth_silk_*` |
| `armorsaurus` | `armorsaurus_scale_*` or `armorsaurus_shell_*` |
| `blade_tiger` | `blade_tiger_tail_*` |
| `sissie` | `sissie_fin_*` or `sissie_tooth_*` |
| `spear_toro` | `spear_toro_fin_*` |
| `one_eyed_owl` | `invisible_feather_*` |
| `dragon_peacock` | `dragon_peacock_feather_*` |
| `lizardman` | `dragon_essence_*` (recolor?) |
| `pegacorn` | `unicorn_horn_*` (variant — it's a rare unicorn) |
| `basilisk` | `dragon_essence_*` (variant) |
| `charybdis` | `charybdis_scale_*` |
| `orc` | `royal_blood_*` |
| `daemon` | `daemon_essence_*` |

All 13 resource crops already have correctly-named textures in place (`monster_leather_*`, `beast_horn_*`, `copper_shell_*`, `marionette_heart_*`, `dragon_knuckle_*`, `elemental_essence_*`, `moonlight_*`, `ruhk_*`, `zane_blood_*`) — no work needed there.

Raw mob item icons for reference are in this folder (`texture_reference/crops/*.png`, straight from the Tensura jar).

---

## LIFE SEED — special crop (disabled by default)

Crop ID `life` (displays as "Life" → "Life Seeds" / "Life Essence"). **Tier 5**, resource-type, and **disabled by default** — players must set `crops.life.enabled = true` in the config.

Seed recipe (Infusion Altar, prosperity seed base): **4× `tensuraagriculture:hihirokane_bottle_filled` + 4× Supremium essence** → Life Seeds.

### Bottle chain

1. `hihirokane_bottle` — crafted `   / H H /  H ` from 3× `tensura:hihiirokane_ingot`. Right-click drains **1,000,000 EP** → becomes `hihirokane_bottle_filled`.
2. `hihirokane_bottle_filled` — altar material only (also uncraftable from 8× life essence).
3. Life Essence + sand essence brew three drinkable bottles (all permanently boost a stat by 10% per drink, stacking):
   - `ep_bottle` — `XXX / #X# /  # ` (4 life + 2 sand) → current EP ×1.1
   - `magicule_bottle` — `X X / #X# /  # ` (3 life + 2 sand) → max Magicule +10%
   - `aura_bottle` — ` X / #X# /  # ` (3 life + 2 sand) → max Aura +10%

### Textures needed for Life Seed

| File | Size | Path |
|---|---|---|
| `life_flower.png` | 32×32 | `textures/block/flower/` |
| `life_seeds.png` | 16×16 | `textures/item/seeds/` |
| `life_essence.png` | 16×16 | `textures/item/essence/` |
| `hihirokane_bottle.png` | 16×16 | `textures/item/` |
| `hihirokane_bottle_filled.png` | 16×16 | `textures/item/` |
| `ep_bottle.png` | 16×16 | `textures/item/` |
| `magicule_bottle.png` | 16×16 | `textures/item/` |
| `aura_bottle.png` | 16×16 | `textures/item/` |

Current placeholders: crop reuses the Hihi'Irokane flower art; bottles reuse Tensura potion sprites.

Reference art in `texture_reference/crops/life_seed/` (from the Tensura jar):

| File | Suggested use |
|---|---|
| `hihiirokane_ingot.png` | Base for `hihirokane_bottle` / `hihirokane_bottle_filled` (bottle = ingot theme in a vial) |
| `magic_bottle.png` | Alt bottle base — currently the empty-bottle placeholder |
| `full_potion.png` | Currently the filled-bottle placeholder (glowing/filled look) |
| `low_potion.png` | Currently `ep_bottle` placeholder |
| `medium_arcane_potion.png` | Currently `magicule_bottle` placeholder |
| `high_arcane_potion.png` | Currently `aura_bottle` placeholder |

**Artist notes:** the three stat bottles should be visually distinct (color-code them — e.g. red/EP, blue/Magicule, purple/Aura). The filled Hihi'Irokane bottle should clearly look "charged" vs the empty one. All are 16×16 `item/generated` sprites.

---

## Soul Jar designs (custom jar art — planned)

Mob seeds require a filled **Soul Jar** (`mysticalagriculture:soul_jar`). MA renders it as a single item whose "soul fill" is tinted by a per-soul-type color — every mob crop already has its own tint set in code (see the `soulColor` column values in `TensuraCrops.java`), so each mob's jar glows a different color in-game.

Current state: jars use **MA's default sprite**. Custom jar art is planned but **not yet implemented** — the design below is what the texture work should target.

Reference sprites extracted to `texture_reference/crops/soul_jars/`:

| File | What it is |
|---|---|
| `soul_jar.png` | Empty jar body (16×16, base layer) |
| `soul_jar_inner_1.png` … `soul_jar_inner_9.png` | Fill overlays for 9 fill levels (soul amount visible inside) |

To implement custom designs later, we'd replace these textures under our own namespace (`assets/tensuraagriculture/textures/item/soul_jar*.png`) and point our jar model at them — **one jar design can serve all mobs** since the fill color already differentiates them, or we can do per-mob jar sprites if wanted (that would need custom model data per soul type — more work, discuss before drawing 21 variants).

**Recommendation for the artist:** redraw `soul_jar.png` + the 9 `inner` overlays as a Tensura-flavored jar (e.g. crystalline/essence vial style to match the mod's theme). Keep the same 16×16 format and fill-level logic — inner_N should show progressively more "soul" liquid. The per-mob tint is applied automatically, so keep the inner textures mostly white/gray so the tint reads correctly.

If a full custom jar item is wanted instead (separate item ID, Tensura crafting recipe), that's a bigger change — flag it before drawing.
