# Changelog

## Unreleased

- **Magicium tier** added (tier 6): Magicium Essence, Magicium Farmland,
  9 re-towered crops, Growth Accelerator-style **Magicule Growth Core**.
- **`farming.magicium_strict_farmland`** (default `true`): Magicium crops only
  grow on Magicium Farmland. Existing Magicium crops planted on Supremium
  farmland stop growing until this is set `false` or the player switches to
  Magicium Farmland.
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
