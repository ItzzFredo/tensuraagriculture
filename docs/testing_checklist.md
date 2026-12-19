# In-game test checklist

Run after each jar sync. Items marked VERIFY could not be checked from the jar alone.

## Recipe / data fixes (Phase A + pattern fix)

- [ ] Craft all 8 reshaped/new recipes: `pure_magisteel_essence`, `moonlight_essence_boots`, `moonlight_essence_leggings`, `moonlight_essence_chestplate`, `orc_essence` (royal blood), `orc_essence_2` (orc disaster head), `giant_bat_essence_2` (raw meat), `charybdis_essence_3` (raw meat).
- [ ] Disable one crop in the config and `/reload`: no recipe errors in `latest.log`.
- [ ] `python tools/validate_recipes.py` passes (0 failures).

## Gear Evolution (Phase A4)

- [ ] Inferium shears on leaves and wool: `/gearevolution inspect` shows EP rising.
- [ ] Inferium bow and crossbow: EP from combat kills.
- [ ] Fishing rod: EP per catch, **evolves when it hits the cap** (EP is written directly to `tensura:ep`/`max_ep` components — verify GE's evolution trigger still fires), tooltip updates.
- [ ] (Optional) Repeat with Mystical Agradditions removed: no chain-file errors in log.

## Potions / bottles (Phase C)

- [ ] Skill potion: 2 essences + catalyst works for Resistance; 1 essence does not. Defaults: common 1, resistance/intrinsic/magic/battlewill 2, extra/spiritual/mastery 3, unique 4, ultimate 8 (config `skill_potions.essence_counts`).
- [ ] Life bottle: set `life_bottles.max_per_type = 2`, drink 3, die, reload: third drink refused, counter persists. Cap off again: unlimited, +10% each.
- [ ] `diminishing_returns = true`, `diminishing_factor = 0.5`: boosts decay per prior drink.

## Magicium (Phase D1–D3)

- [ ] Craft `magicium_essence` (4 supremium essence + high magic crystal) and `magicium_farmland` (farmland + magicium essence + high magic crystal).
- [ ] Infuse a Hihi'Irokane seed (4 magicium essence in infusion altar), plant on magicium farmland: grows.
- [ ] Break magicium farmland in survival: drops itself with silk touch, dirt + essence chance otherwise; mines at shovel speed.
- [ ] Plant on supremium farmland: should FAIL while `farming.magicium_strict_farmland = true` (default); set false and confirm it works (migration fallback).
- [ ] Re-tiered seeds: mithril/crystals need the lower-tier essences in seed crafting.

## Soul economy (Phase B1)

- [ ] Mob seed = **4 full soul jars** + 4 tier essence. Jars only fill while holding a **Soulium Dagger** (~1 soul/kill) or via soul_extraction recipes.
- [ ] New jar sizes: T2 = 8, T3 = 12, orc = 20, lizardman = 16, daemon = 40, bosses = 1, pegacorn/basilisk = 35 (kill-only). Per-crop `crops.<name>.souls` in config.
- [ ] T2 extraction yields raised 0.5 → 1.0 soul per item.
- [ ] Cost should rise with tier: ~32 souls/seed (T2) < 48 (T3) < 64–140 (T4) < 160 (daemon). Bosses = 4 souls/seed but hard kills (intended).

## Magicule Growth Core (Phase D4)

- [ ] Craft: 4 Magicium Essence + 1 Awakened Supremium Growth Accelerator (shaped, `growth_core` feature toggle).
- [ ] Place under farmland with a crop above: crop grows faster (~5 randomTicks per 10 s per core, all tiers).
- [ ] Right-click with low/medium/high magic crystal: buffer fills (100/300/800 magicule defaults); buffer empties → growth stops.
- [ ] Stack 5+ cores vertically: only `growth_core.max_stack` (4) stay active.
- [ ] Buffer persists across save/reload; comparator output shows fill level.
- [ ] Config: `vertical_range` 64, `growth_multiplier` 5, `tick_seconds` 10, `magicule_per_tick` 1.0, `buffer_size` 5000, `max_stack` 4.

## Still open

- [ ] Tempest Serpent tier decision (currently T2, open decision #5).
