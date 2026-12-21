# Tensura Agriculture

*A farming and exploration addon for Tensura: Reincarnated, built on Mystical Agriculture.*

Tensura Agriculture bridges the gap between Tensura's progression and Mystical Agriculture's farming loop. Grow Tensura-themed resources as crops — including one seed per monster — brew stat-boosting bottles, craft paxels that grow with you, and learn a custom skill that lets you sense hidden ores.

---

## Features

### Tensura Crops (Mystical Agriculture integration)

**53 crops** growable through standard Mystical Agriculture farming: plant seeds, harvest produce, and compress the harvest into essences for crafting. Fully compatible with MA's mechanics — growth speed, fertilizer, and essence compression all work as usual.

- **30 resource crops** — farm shared Tensura materials (monster leathers, magisteel, mithril, orichalcum, adamantite, hihiirokane, elementals, and more). Seeds are crafted in the Infusion Altar from the material + tier essence.
- **23 mob crops** — one seed per monster, crafted from **4 full soul jars** of that mob + 4 tier essence (either the crafting grid or the Infusion Altar). Multi-entity families share one crop (e.g. all three daemon types → one Daemon crop).
- **Magicium tier** — the top crops (pure magisteel, orichalcum, adamantite, hihiirokane, monster leather special A, life, skill, charybdis, daemon) sit on a custom tier above Supremium, needing **Magicium Essence** (4 Supremium essence + high magic crystal) and **Magicium Farmland**.
- **Magicium Growth Accelerator** — place under farmland like an MA growth accelerator: same column scan, randomized ~10 s cycle, unlimited stacking, MA-style tooltip. Reaches 63 blocks up (vs the Awakened Supremium accelerator's 54) and works on every crop tier. Each cycle applies 5 random growth ticks (configurable), no fuel required — always works.
- **Magicium gear line** — a Prosperity Ingots/Gemstones + Magicium Essence line: ingot, gemstone, nugget and storage blocks, a `magicium_coal` fuel (2× Insanium burn time) with storage block, a `magicium_apple` buff food, a top-tier `magicium_paxel`, and a `magicium_upgrade` that upgrades all five MA machines beyond Awakened Supremium (2/3 fuel drain, larger energy buffer, wider harvester scan). Toggle with `features.magicium_gear`.
- **2 special crops — Life and Skill Seeds** — Life seeds come from filled Hihi'Irokane Bottles (essence brews the stat bottles below); Skill seeds come from magic tomes (essence brews the skill potions).
- **Soul economy** — a mob seed needs **4 completely full soul jars** (4 × the jar's soul requirement). Jars fill passively only while holding a **Soulium Dagger** (~1 soul per kill, more with the Soul Siphoner enchant), or via **soul_extraction recipes** that convert mob drops into souls. Per-crop jar sizes are configurable (`crops.<name>.souls`); boss crops cost 4 boss kills per seed by design.
- Each crop's essence uncrafts back into its Tensura material(s); rarer secondary drops cost more essence.

### Life Seed Bottles

A self-contained potion chain:

1. Craft an **empty Hihi'Irokane Bottle** (3 Hihi'Irokane ingots).
2. Right-click it to drain **1,000,000 EP** → becomes a **filled bottle** (Infusion Altar material for Life Seeds).
3. Grow Life Seeds → **Life Essence** + sand essence brews three drinkable bottles, each permanently boosting a stat by **+10%** (configurable):
   - **EP Bottle** — max EP
   - **Magicule Bottle** — max Magicule
   - **Aura Bottle** — max Aura

### Evolving Paxels (Gear Evolution integration)

- **14 craftable paxels** — the all-in-one tool — themed around Tensura gear tiers.
- Paxels participate in **Gear Evolution**: they level up and evolve through multi-stage chains as you use them.
- Optional integration: paxels only appear when both **Mystical Agradditions** and **Tensura: Gear Evolution** are installed.

### Ore Sense (custom Tensura skill)

A brand-new skill learnable after mining a configurable number of ores (**1,000** by default):

- **Select mode** — opens a searchable GUI of every ore type you've discovered while mining. Pick which ores to track (deepslate variants are merged automatically).
- **Search mode** — press the ability key to release a pulse: an expanding particle wave sweeps outward and all selected ores in range glow through walls for a few seconds. Has a cooldown shown on the Tensura ability HUD.
- **Sense mode (mastered)** — at max mastery the pulse becomes a **toggleable persistent sense**: highlights stay on continuously while draining magicule per second, auto-shutting-off when you're out. Radius and selection limits scale with mastery; rarer ores grant more mastery when scanned.

Ore Sense works in singleplayer and on servers, syncs across relogs/dimension changes, and respects chunk loading. If the skill is removed (`/tensura reset`, revoke, unlearn), all ore-sense progress is wiped for a fresh start.

### `/tensuraagriculture` command

Admin/testing commands (op level 2):

- `reload` — re-apply the config file without restarting
- `boost <ep|magicule|aura> [player]` — apply a bottle stat boost directly
- `bottle fill` — fill a held empty Hihi'Irokane Bottle for free
- `oresense reset|unlock [player]` — wipe or bypass the ore-mining requirement

---

## Requirements

| Mod | Requirement |
|---|---|
| Mystical Agriculture | **Required** |
| Tensura: Reincarnated | **Required** |
| Mystical Agradditions | Optional (needed for paxels) |
| Tensura: Gear Evolution | Optional (needed for paxel evolution) |

Minecraft **1.21.1**, **NeoForge**.

---

## Configuration

All settings live in `config/tensuraagriculture-common.toml`:

- **`[crops.<name>]`** — per-crop `enabled`, `tier`, and `material` overrides (all crops default to enabled)
- **`[ore_sense.general]`** — pulse duration, cooldowns, radii, pick limits, magicule costs, mastery divisor, scan interval, ores-to-learn
- **`[life_bottles.general]`** — bottle EP cost, stat boost multiplier, optional per-type drink cap and diminishing returns
- **`[skill_potions.essence_counts]`** — skill essence required per potion kind (catalysts live in `[skill_potions.catalysts]`). Note: JEI/recipe viewers show a single essence icon; the real recipe needs the configured count plus one catalyst.

Ore Sense progress is wiped automatically when the skill is removed.

---

## Credits

- **Author:** Fredo (ItzzFredolineHD)
- **License:** MIT
