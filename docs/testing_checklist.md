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

- [ ] Craft `magicium_essence` (4 awakened_supremium essence + high magic crystal — raised from supremium to gate the tier) and `magicium_farmland` (farmland + magicium essence + high magic crystal).
- [ ] Right-click vanilla farmland with `magicium_essence`: converts to Magicium Farmland, consumes 1 essence, preserves moisture (needs MA's `essenceFarmlandConversion` config on, default). Also works tier-to-tier: magicium essence on lower-tier essence farmland upgrades it; lower-tier essence on magicium farmland downgrades (25% pops old essence).
- [ ] Hoe-till `magicium_farmland`: any hoe + magicium essence + dirt (MA `farmland_till` recipe type, same as other tiers).
- [ ] Infuse a Hihi'Irokane seed (4 magicium essence in infusion altar), plant on magicium farmland: grows. (By default it also grows on ANY farmland — see farmland note below.)
- [ ] Break magicium farmland in survival: drops itself with silk touch, dirt + essence chance otherwise; mines at shovel speed.
- [ ] `farming.magicium_strict_farmland` (default false) only matters when MA's `requiresEffectiveFarmland` is enabled (off by default): with it on, supremium farmland fails for Magicium crops while strict=true, works when false (the default).
- [ ] Re-tiered seeds: mithril/crystals need the lower-tier essences in seed crafting.

## Soul economy (Phase B1)

- [ ] Mob seed = **4 full soul jars** + 4 tier essence. Jars only fill while holding a **Soulium Dagger** (~1 soul/kill) or via soul_extraction recipes.
- [ ] New jar sizes (schema v6, user-tuned — see `SOUL_JAR_CAPACITY.txt`): T2 = 3–8, T3 = 3–4, T4 = 3–6, daemon = 15, bosses = 1. Per-crop `crops.<name>.souls` in config.
- [ ] T2 extraction yields raised 0.5 → 1.0 soul per item.
- [ ] Cost should rise with tier: ~12 souls/seed (T2) < 20–24 (T3) < 24–40 (T4) < 80 (daemon). Bosses = 4 souls/seed but hard kills (intended).

## Magicium Growth Accelerator (was Magicule Growth Core)

- [ ] Craft: 4 Magicium Essence + 1 Awakened Supremium Growth Accelerator (shaped, `growth_accelerator` feature toggle; legacy `growth_core` still works).
- [ ] Place under farmland with a crop above: crop grows faster (~5 randomTicks per ~10 s cycle, ±10% randomized like MA, all tiers). No fuel needed — always works. No stack cap — accelerators stack like MA's.
- [ ] Clearly outperforms the Awakened Supremium accelerator: range 63 vs 54, 5 growth ticks vs 1 per cycle, same ~10 s cadence.
- [ ] Tooltip shows "Grows the plant above it faster." and "Range: 63 Blocks" plus the mod name, like MA accelerators.
- [ ] Config: `[growth_accelerator]` `range` 63, `growth_multiplier` 5, `tick_seconds` 10, `crops_only` false (any bonemeatable block, like MA). Fuel keys (`magicule_per_tick`, `buffer_size`, `fuel_*_magicule`) were removed — stale entries are dropped on config rewrite. Legacy `[growth_core]` keys auto-migrate.
- [ ] NOTE: placed `magicule_growth_core` blocks become air after the registry rename — replace them.

## Multi-essence recipes (Phase B3)

- [ ] Craft a sample of the 23 multi-crop recipes (e.g. `steel_thread` = 4 spider + 2 magic ore, `charybdis_core` = 5 charybdis + 2 daemon + 2 sissie, `magic_tome` = 6 skill + 2 medium crystal). Each needs essences of **every** listed crop and all `crop:` conditions enabled.
- [ ] Toggle one contributing crop off in config: the whole recipe should disable.
- [ ] No recipe may be shapeless-confused: every pattern is ≤3×3 (validator enforces).

## Gear Evolution chains (Phase A4)

- [ ] 36 new chains exist for all 6 tiers × shears/bow/crossbow/fishing_rod/scythe/sickle; shears/scythe/sickle are in `minecraft:mineable/*` EP tags (62 entries).
- [ ] With Agradditions absent: chains still load (they only reference `mysticalagriculture:` items).

## Phase E crops (verified in game)

- [x] `magic_stone` crop grows; essence crafts Magic Stone.
- [x] `daemon_core` recipe: 8 daemon essence + 1 magic stone essence (conditions `crop:daemon` + `crop:magic_stone`).
- [x] `hipokute_grass`, `bronze_coin`, `silver_coin`, `gold_coin`, `stellar_gold_coin` crops grow and essence-craft.
- [x] Element core recipes (no new crops): empty core = 8 medium-crystal essence + 1 magic-stone essence; earth/fire/water/wind/space = 8 elemental essence + `tensura:element_core_empty`.
- [x] `megalodon` (T4) and `cattledeer` (T2) mob crops grow; soul extraction routes yield souls.

## Cost ladder (Phase B2)

- [ ] Leather C seed costs 3 essences, Leather B 5, High Magisteel 5; raw meats 3–4 essences (armorsaurus, blade tiger, sissie, giant ant leg, serpent meat, giant bat meat).

## Magicium extras

- [ ] `magicium_essence` has its own texture (no longer the Awakened Supremium icon).

## Magicium gear line (`features.magicium_gear`)

- [ ] `magicium_ingot` = prosperity ingot + 2 magicium essence; `magicium_gemstone` = prosperity gemstone + 2 essence; nugget + storage blocks craft/uncraft correctly.
- [ ] `magicium_coal` burns 153,600 ticks in a furnace (2x Insanium); `magicium_coal_block` 1,382,400.
- [ ] `magicium_apple` gives 24 food + 9 buffs: 3 min for most (same as Insanium's duration), 5 min for Night Vision and Haste (Dig Speed). Each one amplifier above the best other apple: Absorption V, Magicule Regeneration V, Speed/Resistance/Regen/Damage Boost/Dig Speed III, Fire Resistance II, Night Vision II (`tensura:magicule_regeneration`). Compare: Insanium apple = its six at II but only ~3 min (180s config); enchanted silver gives Magicule Regen IV for 1 min.

## Soulium Spawner mob recipes

- [ ] 25 `soulium_spawner` recipes in `data/tensuraagriculture/recipe/soulium_spawner/` — essence costs per `docs/soulium_spawner_recommendation.md` (cattledeer 12, tier-TWO mobs 16, tier-THREE 20-24, tier-FOUR 24-32, daemon 48, charybdis/moonlight/ruhk 64).
- [ ] Weighted spawns: hell_moth (1 moth / 3 caterpillar), orc (98/1/1), daemon (80 lesser / 18 greater / 2 arch).
- [ ] In a Soulium Spawner, `<crop>_essence` xN produces the mob; disabling the crop in config hides its recipe (crop_enabled condition). Hover shows "Hold SHIFT for info"; shift shows "Gives Buffs:" + 9 gray effect lines (name, roman numeral, MM:SS). Has enchant glint.
- [ ] `tensura:silver_apple` / `tensura:enchanted_silver_apple` show the same shift-tooltip (Magicule Regeneration, Dig Speed; enchanted adds Damage Resistance). Values mirror Tensura's food data — recheck if Tensura updates.
- [ ] `minecraft:golden_apple` shows Regen II (0:05) + Absorption I (2:00); `minecraft:enchanted_golden_apple` shows Regen II (0:20), Damage Resistance I (5:00), Fire Resistance I (5:00), Absorption IV (2:00). Values mirror vanilla `Foods` — verify in-game.
- [ ] Accelerator tooltip lines are gray (title stays white); range number stays red.
- [ ] `magicium_coal_block` / `magicium_ingot_block` / `magicium_gemstone_block` show proper names (block.* lang keys — they previously showed the raw key).
- [ ] Cattledeer + Megalodon seeds/essence/crop show "Cattledeer Seeds" etc. (crop.* lang keys — previously raw keys).
- [ ] `magicium_upgrade`: Awakening Altar recipe (awakened_supremium_upgrade + 4 magicium ingots + 80 each elemental essence). Right-click an Essence Furnace/Harvester/Reprocessor/Soul Extractor/Soulium Spawner: replaces any installed upgrade incl. Awakened Supremium. Verify: ~2/3 fuel drain, 960k energy buffer, Harvester scan range ~23x23 (vs 15x15).
- [ ] Disabling `magicium_gear` hides recipes/creative entries and disables the upgrade's stat bonus.

## Prodigy XP HUD bar

- [x] With Prodigy learned + toggled on, a real XP gain (kill/craft — NOT trickle) pops a golden bar above the vanilla XP bar for ~1.5s: fill sweeps to the new value, fades out once per burst (irreversible fade — no re-pop during continuous gains). Label shows `Lv X — cur/need` and fades ahead of the bar. Verified in game.
- [x] The per-gain actionbar message (`+N Prodigy XP (source)`) is gone; trickle was already silent.
- [x] Bar hides when Prodigy is toggled off or `prodigy_enabled` config is false; reappears on next gain after toggling back on.
- [ ] At max tree level the bar shows full; admin `/tensuraagriculture prodigy xp/level/reset` syncs the bar.

## Boss-mod crops (tensura_neb)

- [ ] With `tensura_neb` installed: Carrion, Luminous Valentine and Rimuru Tempest crops appear (Magicium tier, 1 soul/jar = 4 boss kills per seed); without it they don't exist anywhere (no config sections, no creative tab entries, no recipes).
- [ ] Mob seed = 4 full soul jars of the boss + 4 Magicium Essence; essence = `mysticalagriculture:<crop>_essence`.
- [ ] Soulium Spawner recipes: 64 `<crop>_essence` per spawn cycle spawns the boss (carrion / luminous_valentine / rimuru_ogre_fight). Leon Cromwell / Milim Nava intentionally excluded (unfinished bosses).
- [ ] Essence→weapon recipes (`tensuraagriculture:essence_craft`, exact stack counts): halberd = carrion×64 + tensura:dragon_essence×16 + beast_horn×32; night_rose = luminous_valentine×64 + zane_blood×48 + monster_leather_special_a×16. Grid must contain exactly the listed counts — extra items or wrong totals won't match. `tensura:ruhk` gear recipe now uses tensura:dragon_essence (dragon_knuckle crop removed).
- [ ] Crop disabled via `crops.<name>.enabled=false` also hides its spawn egg recipe.
- [ ] Custom textures pending: `assets/tensuraagriculture/textures/{block/flower,item/essence,item/seeds}/<name>_*.png` for the 3 crops.

## Undertow skill

- [ ] Appears in Extra Skills list (grayed) only once player holds >= `undertow.unlock_ep` (50,000) magicule; hidden below that.
- [ ] Learning costs `undertow.learn_cost` (5,000) magicule on top of the unlock requirement.
- [ ] Toggling on grants +250% magicule + aura regen (scales to +400% at max mastery); toggling off removes it. Buff only applies while toggled.
- [ ] Mastery accrues while toggled on (Tensura's standard cadence).
- [ ] Skill potions (all kinds) never grant Undertow — same exclusion as Da Vinci. (Prodigy IS potion-grantable by request.)
- [ ] `undertow.enabled=false` in config hides it from the list and strips the buff if toggled on.
- [ ] Placeholder icon: `assets/tensura/textures/skill/extra/undertow.png` is a copy of ore_sense.png — needs real art.

## Da Vinci, Lord of Polymathy (ultimate skill)

- [ ] Does NOT appear as learnable until: Prodigy learned + `isMastered`, `IExistence.isTrueDemonLord() || isTrueHero()`, and 1,500,000 magicule learn cost (`da_vinci.acquire_ep_cost`). Prodigy is NOT consumed.
- [ ] Toggle-on passives (all `[da_vinci]` configurable): +200% mastery gain / +100% learning gain (all skills), −30% magic cost, ~2.5x chant speed, +50% EP + aura gain, +150% EP/aura regen, analysis level/distance boost, +10% auto-dodge melee+projectile.
- [ ] Polymath's Blessing: +2% EP gain per mastered skill, cap +40%.
- [ ] Eureka: mastery gains echo at 10%→25% chance into a random other unmastered learned skill (excludes Da Vinci itself); actionbar message on proc.
- [ ] Adaptive Intellect: first hit of an unlearned resistance's damage type teaches it instantly (shares Hard Lessons bookkeeping with Prodigy — no double-teach).
- [ ] Toggle off / forget / death strips all 12 attribute modifiers; respawn re-applies if toggled.
- [ ] Skill potions (all kinds) never grant Da Vinci — excluded alongside Undertow.
- [ ] Da Vinci's own mastery does NOT benefit from its own Grand Learning bonus (self-exclusion like Prodigy).
- [ ] Placeholder icon: `assets/tensuraagriculture/textures/skill/ultimate/da_vinci.png` is a copy of prodigy.png — needs real art.

## Needs real art — DONE

All placeholder textures replaced with real art (delivered via
`texture_reference/finished-textures/`, integrated into the jar):
- Phase E crops `magic_stone`, `hipokute_grass`, `bronze_coin`,
  `silver_coin`, `gold_coin`, `stellar_gold_coin`, `megalodon`,
  `cattledeer` — flower/essence/seeds each.
- `magicium_essence.png` icon.
- `magicium_growth_accelerator.png` block texture.

See `texture_reference/wip/WIP_TEXTURES.md` for the original spec.

## Still open

- [ ] Tempest Serpent stays at T2 (decision made — no action).

## Config / tier verification (post-1e6f240)

- [x] Phase E crops verified in game; B3 multi-essence recipes verified against jar; gear evolution chains verified.
- [ ] Magicium tier is **7** (was 6, moved to avoid the Agradditions Insanium value-6 collision). Tooltips show "Tier: 7"; seeds need 4 Magicium Essence + 4 material.
- [ ] First launch after update: log shows "Config schema v0 -> v1: reset N crop tier(s) to defaults"; `crops.*.tier` values return to code defaults (enabled/material/souls kept). `schema_version = 1` is written to the toml.
- [ ] Farmland is not tier-gated by default (MA's `requiresEffectiveFarmland` is off). Every farmland grows every crop. Magicium Farmland only matters for the secondary-drop bonus when the MA option is on. Turning it on makes farmland exact-tier-only.
- [ ] Life bottle route: enable `features.ep_bottle_enabled` (or the bottle type) if bottles are toggled off, restart (creative tabs populate at startup), grow **Life** seeds on **Magicium Farmland** (Life is a Magicium crop; seeds = 4 filled Hihi'Irokane Bottles + 4 Magicium Essence + crafting), harvest Life essence, then craft the EP Bottle. Fallback: `/give @s tensuraagriculture:ep_bottle`.

## Plant race (Phases 2-4)

- [ ] `/tensuraagriculture race sproutling` -> skill menu shows Photosynthesis (toggleable, ON). In daylight under sky: food/hunger + magicule trickle; in rain/water: +HP. Indoors/cave: nothing.
- [ ] `race saplingkin` -> Bark Skin toggle ON; physical hits reduced ~10%, magic/fire hits not (fire hits +50% instead, stages 1-4).
- [ ] `race treant` -> stand still on dirt ~10s: DR builds to ~10% all damage + HP regen ticks; walk: fades in ~5s.
- [ ] `race elder_treant` -> crops within 8 blocks grow faster (shared budget, ~5 growth ticks/10s).
- [ ] `race yggdrasilian` -> World Tree's Light pulses everywhere (double in sunlight); stand still 3s anywhere -> 32-block domain: DR to ~80%, no knockback, mobs Slowed + root damage; walk away -> fades ~3s.
- [ ] One and Only: poison/wither/paralysis etc. never apply; die -> revive once at full HP, then 10 min cooldown; `/kill` and void bypass.
- [ ] Naming a mob as Yggdrasilian -> blocked; owned subordinates released within ~1s.
- [ ] Solo trial: as a pre-Yggdrasilian plant race, land the final blow on a `tensuraagriculture:yggdrasil_trial_bosses` member (Akash, Charybdis, Elemental Colossus, Gazel Dwargo, Hinata, Ifrit, Orc Disaster, Orc Lord, Shizu, Supermassive Slime, Sylphide, Undine, War Gnome) with no owned subordinates within 48 blocks -> chat message + particles, evolution menu trial requirement goes green. Subordinates nearby -> warning message, no credit. Wither/Ender Dragon do NOT count.
- [ ] Evolve to Yggdrasilian -> all subordinates released, trial flag consumed.
