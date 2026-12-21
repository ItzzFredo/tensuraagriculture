# Changelog

## Unreleased

- **Magicium gear line** (new `features.magicium_gear_enabled` toggle,
  default on): prosperity-derived materials and top-tier tools, all above
  Agradditions' Insanium / MA's Awakened Supremium.
  - `magicium_ingot` / `magicium_gemstone` (prosperity ingot/gemstone + 2
    Magicium Essence), `magicium_nugget`, plus `magicium_ingot_block` and
    `magicium_gemstone_block` storage blocks.
  - `magicium_coal` (153,600 ticks = 2x Insanium coal) and
    `magicium_coal_block` (1,382,400 ticks = 9x).
  - `magicium_apple`: 24 food, 1.0 saturation, 9 buffs for 20 minutes —
    every effect one amplifier above the strongest other apple: Insanium's
    six at II -> III, Absorption IV -> V, Fire Resistance I -> II,
    Magicule Regeneration IV -> V, plus Night Vision (no other apple
    grants it). Shift-hover
    shows "Gives Buffs:" with each effect, duration and amplifier, like
    Agradditions' essence apples; the item also has the enchant glint.
  - Tensura's `silver_apple` and `enchanted_silver_apple` get the same
    shift-tooltip treatment (effects mirrored from Tensura's food data),
    as do the vanilla `golden_apple` and `enchanted_golden_apple`
    (effects mirrored from vanilla's food data).
  - `magicium_upgrade`: crafted in the Awakening Altar from an
    Awakened Supremium upgrade + 4 Magicium Ingots + 80 of each elemental
    essence. Applies to all five MA machines (Essence Furnace, Harvester,
    Reprocessor, Soul Extractor, Soulium Spawner). Since MA's
    `MachineUpgradeTier` enum is closed, the item reports
    AWAKENED_SUPREMIUM through the API and mixins substitute Magicium
    stats: same operation speed (already at the one-tick floor), 2/3 fuel
    usage per tick, 960,000 energy buffer (vs 560,000), and +4 Harvester
    scan range. It can replace an installed Awakened Supremium upgrade.
- **Magicium Essence converts farmland on use**: right-clicking farmland
  with it turns the block into Magicium Farmland (consumes 1 essence),
  and it converts between essence-farmland tiers both ways like MA's tier
  essences — e.g. magicium essence on Supremium Farmland upgrades it, a
  lower-tier essence downgrades it (25% chance to pop the old tier's
  essence). Respects MA's `essenceFarmlandConversion` config.
- **Magicium Farmland hoe-till recipe**: any hoe + Magicium Essence +
  dirt converts to Magicium Farmland, same `farmland_till` recipe type
  MA/Agradditions use for their tiers.
- **Magicium Essence recipe raised**: now needs 4 Awakened Supremium
  essence (was Supremium) + high magic crystal, gating the whole Magicium
  line behind top-tier MA materials.
- **Tooltip polish**: accelerator description lines are now gray like MA's;
  fixed missing names — `magicium_coal_block` / `magicium_ingot_block` /
  `magicium_gemstone_block` now use `block.*` lang keys (they showed the raw
  key before), and the Cattledeer + Megalodon crops got their `crop.*`
  display names (their seeds/essence/crop showed raw keys).
- **Growth Accelerator now boosts any bonemealable block by default**:
  `growth_accelerator.crops_only` now defaults to `false`, matching MA's
  accelerators (crops, saplings, trees, other mods' bonemealable blocks).
  Set it back to `true` to restrict to Mystical Agriculture crops. Existing
  configs keep their stored value.
- **Everything is now opt-out**: all crops (including Life and Skill) and
  the Prodigy skill default to enabled for new installs — disable any of
  them in the config if unwanted. Note: existing configs keep their stored
  values, so players who already have the mod must flip `enabled` manually.
- **Magicium tier** added (tier 7 — moved from 6 to avoid colliding with
  Mystical Agradditions' Insanium tier, also value 6): Magicium Essence,
  Magicium Farmland, 9 re-towered crops, Growth Accelerator-style
  **Magicium Growth Accelerator** (renamed from Magicule Growth Core;
  registry ID `magicium_growth_accelerator` — placed old cores turn into
  air).
- **Config schema versioning**: `crops.*.tier` values are reset to the
  code defaults when the stored `schema_version` is older than v1
  (other per-crop values like enabled/material/souls are kept). Fixes
  stale tiers carried over from older versions, including the Magicium
  6 → 7 move. Schema **v2** additionally resets `crops.*.souls` to the
  new default for the four retuned T3 mob crops only (unicorn, hell_moth,
  sissie, spear_toro: 12 → 16 souls/jar = 64 souls per seed); all other
  crops' souls and every other value are untouched.
- **Mob soul retune (T3)**: unicorn, hell_moth, sissie and spear_toro now
  need 16 souls per jar (64 per seed) after the spawn-rarity review in
  `docs/mob_spawn_analysis.md`. Boss crops (charybdis, moonlight, ruhk)
  intentionally stay at 1 soul/jar — 4 boss kills per seed is the design.
- **Mob soul retune (T4)**: pegacorn 35 → 12 souls/jar (48 per seed) and
  basilisk 35 → 24 souls/jar (96 per seed) — both lack a soul-extraction
  route, so the old costs demanded more kills per seed than the daemon
  crop. Config schema **v3** resets `crops.*.souls` to the new defaults
  for only these two crops.
- **Magicium Growth Accelerator rework**: matches MA accelerator mechanics —
  randomized ±10% cycle, unlimited vertical stacking, MA-style tooltip,
  range config `growth_accelerator.range` (default 63). Config section
  renamed `[growth_core]` → `[growth_accelerator]` with automatic
  migration; feature toggle `growth_accelerator` (legacy `growth_core`
  still works). **Fuel removed**: the magic-crystal buffer, magicule cost,
  comparator output and block entity are gone — it always works, applying
  `growth_multiplier` (5) randomTicks per ~10 s cycle across range 63,
  clearly outperforming the Awakened Supremium accelerator (1 tick, range
  54). The `magicule_per_tick`, `buffer_size` and `fuel_*_magicule` config
  keys were removed; stale entries are dropped on config rewrite.
- **Phase E crops**: Magic Stone crop, Daemon Core recipe (8 daemon + 1
  magic stone essence), Hipokute Grass, bronze/silver/gold/stellar coins,
  element core recipes (empty + 5 elements), Megalodon and Cattledeer mob
  crops with soul extraction.
- **`farming.magicium_strict_farmland`** (default `false`): only does
  anything when Mystical Agriculture's `requiresEffectiveFarmland` option
  is enabled (off by default — farmland is then not tier-gated at all).
  With that option on, `true` = Magicium crops only grow on Magicium
  Farmland; `false` = Supremium farmland also works. It also affects the
  secondary seed-drop bonus, which checks effective farmland regardless.
- **Skill potion essence costs** are per-kind config values
  (`skill_potions.essence_counts`): common 1, resistance/intrinsic/magic/
  battlewill 2, extra/spiritual/mastery 3, unique 4, ultimate 8. Set every
  value to `1` to restore the old flat cost of one essence per potion.
- **Life bottles**: optional `life_bottles.max_per_type` cap (0 = unlimited,
  default) and `diminishing_returns` / `diminishing_factor` decay.
- **Gear Evolution**: 36 new tool chains (shears, bow, crossbow, fishing rod,
  scythe, sickle for all 6 tiers) and fishing EP per catch
  (`gear_evolution.fishing_ep_per_catch`).
- **Soul economy (B1)**: mob seed = 4 full soul jars; jar sizes retuned
  (T2 8, T3 12, orc 20, lizardman 16, daemon 40, bosses 1); T2 extraction
  yields 1.0; per-crop `crops.<name>.souls` config.
- **Cost ladder (B2)**: leather C 3 / B 5 / high magisteel 5 essences;
  raw mob meats 3–4 essences.
- **Multi-essence recipes (B3)**: 23 recipes now combine essences from
  multiple crops with unique shapes.
