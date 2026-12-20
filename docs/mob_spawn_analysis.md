# Mob Spawn Analysis — Tensura Agriculture

Read-only analysis of natural spawn rarity for the 25 mob crops in this mod,
built from `tensura-neoforge-2.0.1.5.jar` (instance mods folder) plus the
instance config `config/tensura/entity/spawn_rate_config.toml`.

Nothing here changes mod behavior; soul-cost suggestions are proposals only.

## 1. Method and sources

All facts below come from decompiling/reading the Tensura jar:

- **Spawn tables (weight / group size / biomes):**
  `data/tensura/neoforge/biome_modifier/<mob>_spawn.json` (`neoforge:add_spawns`)
  and `<mob>_spawn_cost.json` (`neoforge:add_spawn_costs`, charge/energy_budget).
  Biome lists are `data/tensura/tags/worldgen/biome/<mob>_spawn.json`; tag
  definitions (`is_hell`, `is_cave`, `is_swamp`, `is_desert`, …) in
  `data/tensura/tags/worldgen/biome/*.json`.
- **Custom-biome spawn settings:** `data/tensura/worldgen/biome/*.json`
  (`spawners.monster` entries — used by the four underworld biomes for
  megalodon/daemons/hound_dog).
- **Spawn placement rules:** `io.github.manasmods.tensura.registry.entity.TensuraEntityTypes.spawnPlacements()`
  registers `(SpawnPlacementType, Heightmap.Type, SpawnPredicate)` per entity;
  predicates are `TensuraTamableEntity.check*TensuraMobSpawnRules` family plus
  per-entity `check*SpawnRules` statics (bytecode via `javap -c -p`).
- **Spawn chance (day/night):** `TensuraEntityTypes.rollSpawn(...)` reads
  `config/tensura/entity/spawn_rate_config.toml` `[SpawnChance]` — value is
  "1 in X" per spawn attempt; first element = day, second = night; `0` =
  disabled. `SPAWNER` spawn type always passes the roll.
- **Structure/boss/bred routes:** `data/tensura/structure/**` NBTs (decompressed
  and string-scanned for entity IDs), `data/tensura/worldgen/structure*/**`,
  `data/tensura/entity_existence/*.json` (evolution chains), and entity class
  bytecode (`getBreedOffspring`, `evolveToDisaster`, `IArenaBoss`, …).
- **Our side:** `src/main/java/com/example/tensuraagriculture/TensuraCrops.java`
  `MOB_CROPS` (tier, souls-per-jar). A seed needs **4 full soul jars**, so
  souls/seed = 4 × souls/jar.

Placement predicate key (from bytecode):

- `checkGrassMobSpawnRules` — block below ∈ `minecraft:animals_spawnable_on`,
  then vanilla `Mob.checkMobSpawnRules`. No peaceful/light check.
- `checkTensuraMobSpawnRules` — same but block below ∈ `tensura:mobs_spawnable_on`.
- `checkHostileGrassMobSpawnRules` — not Peaceful + `animals_spawnable_on` +
  `Mob.checkMobSpawnRules`.
- `checkHostileMobSpawnRules` — not Peaceful + `tensura:mobs_spawnable_on` +
  `Mob.checkMobSpawnRules`.
- `checkFlyingSpawnRules` — always true.
- `SPAWNER` spawn type bypasses every predicate.

## 2. Full table (25 mob crops)

| Crop | Tier | Souls/jar | Souls/seed | Entities (soul sources) | Spawn route | Weight / group | Biomes | Day/Night chance | Placement rules |
|---|---|---|---|---|---|---|---|---|---|
| giant_ant | 2 | 8 | 32 | giant_ant | Natural | 80, 1–4 | `#minecraft:is_forest`, `#minecraft:is_savanna` | [8, 6] | ON_GROUND; hostile rules: non-peaceful, `mobs_spawnable_on` below |
| insectar | 2 | 8 | 32 | army_wasp | Natural | 40, 1–2 | flower_forest, cherry_grove | [11, 8] | NO_RESTRICTIONS; flying rules (always true) |
| black_spider | 2 | 8 | 32 | black_spider | Natural | 80, 1–2 | `#tensura:is_cave`, woodland_mansion | [8, 5] | ON_GROUND; below ∈ `mobs_spawnable_on` **or** `web_blocks`; non-peaceful + block light ≤ 5 |
| evil_centipede | 2 | 8 | 32 | evil_centipede | Natural | 40, 1–1 | jungle/taiga (c: + vanilla), `#tensura:is_cave`, `#tensura:is_swamp`, miasmic_plains | [11, 8] | ON_GROUND; hostile rules |
| giant_bat | 2 | 8 | 32 | giant_bat | Natural | 80, 1–2 | mountain/hill/badlands, dripstone, deep_dark, woodland_mansion | **[0, 4]** (night only) | NO_RESTRICTIONS; non-peaceful + Mob rules; y≤50 needs 5 air blocks above |
| tempest_serpent | 2 | 8 | 32 | tempest_serpent | Natural | 40, 1–1 | woodland_mansion, `#tensura:is_cave`, desert_of_death | [12, 9] | ON_GROUND; hostile rules |
| knight_spider | 3 | 12 | 48 | knight_spider | Natural | 80, 1–1 | `#tensura:is_desert`, `#minecraft:is_badlands`, desert_of_death (−barren_land) | [8, 6] | ON_GROUND; tensura-mob rules (`mobs_spawnable_on`, no peaceful check) |
| unicorn | 3 | 16 | 64 | unicorn | Natural | **7**, 1–3 | `#minecraft:is_mountain`, flower_forest | [24, 12] | ON_GROUND, WORLD_SURFACE heightmap; grass rules |
| hell_moth | 3 | 16 | 64 | hell_moth + hell_caterpillar | Natural | moth 10, 1–2 / caterpillar 20, 1–3 | moth: woodland_mansion only; caterpillar: mansion + cherry_grove | moth [12, 9] / cat [8, 6] | moth: NO_RESTRICTIONS, below ∈ `parrots_spawnable_on` + dark enough; caterpillar: grass rules |
| armorsaurus | 3 | 12 | 48 | armorsaurus | Natural | 60, 1–1 | `#minecraft:is_badlands`, `#tensura:is_cave`, desert_of_death | **[4, 2]** | ON_GROUND; hostile rules |
| blade_tiger | 3 | 12 | 48 | blade_tiger | Natural | 60, 1–1 | `#minecraft:is_forest` | [8, 6] | ON_GROUND; hostile-grass rules (`animals_spawnable_on`) |
| sissie | 3 | 16 | 64 | sissie | Natural | **1**, 1–1 | `#minecraft:is_deep_ocean` | [10, 10] | **IN_WATER**; 30 < y < sea level, in water |
| spear_toro | 3 | 16 | 64 | spear_toro | Natural | **2**, 1–1 | `#minecraft:is_ocean` | [6, 6] | **IN_WATER**; 30 < y < sea level, in water |
| one_eyed_owl | 3 | 12 | 48 | one_eyed_owl | Natural | 50, 1–2 | `#minecraft:is_forest`, woodland_mansion | [10, 7] | ON_GROUND; below ∈ `parrots_spawnable_on` + bright enough |
| dragon_peacock | 3 | 12 | 48 | dragon_peacock | Natural | 80, 1–3 | jungle/savanna/forest | [8, 6] | ON_GROUND; bright enough **and y > 40** |
| cattledeer | 2 | 8 | 32 | cattledeer | Natural | **82**, 1–4 | plains/forest/savanna/taiga + villages + cherry_grove | [6, 4] | ON_GROUND; grass rules |
| megalodon | 4 | 20 | 80 | megalodon | **Custom-biome spawn settings** (no biome_modifier): `underworld_red_sands` w60, `underworld_sands` w70, monster 1–1. Also summoned by Charybdis (`MEGALODON_SUMMON`). | — | underworld biomes only | [30, 15] | NO_RESTRICTIONS; non-peaceful + **y > 90** (air spawn) |
| lizardman | 4 | 16 | 64 | lizardman | **Structure**: `lizardman_spawn.nbt` in lizardmen_village (surface towers + underground); also `dwarf_village_prisoner_lizardman.nbt`. No natural spawn. | per-village | villages | — (structure spawn bypasses roll) | n/a (NBT spawn) |
| pegacorn | 4 | 12 | 48 | pegacorn | **Breeding only**: `PegasusEntity.getBreedOffspring` / `UnicornEntity.getBreedOffspring` → Pegacorn when Pegasus×Unicorn bred; offspring auto-tamed to owner. No wild spawn. | — | — | — | n/a |
| basilisk | 4 | 24 | 96 | basilisk | Natural | 30, 1–2 | savanna/mountain, desert_of_death | [10, 7] | ON_GROUND; hostile rules |
| charybdis | 7 (Magicium) | **1** | **4** | charybdis | **Structure boss**: `charybdis_cave` structure (plains/desert/ice/mesa variants); rooms contain `charybdis_core` + `charybdis_core_block_entity` — boss trigger presumed block-entity driven (exact trigger unverified). | 1 per cave | rare structure | — | n/a |
| orc | 4 | 20 | 80 | orc + orc_disaster + orc_lord | Natural orc: w80, 1–4; tag = c:is_desert/is_badlands + `#tensura:is_desert` + `#minecraft:is_badlands`, with `remove` of desert_of_death & barren_land [4, 3]. Structure: `orc_spawn.nbt` + `orc_lord_spawn.nbt` in orc_village. orc_lord → **evolves to orc_disaster** (`OrcLordEntity.evolveToDisaster`, timer-based). | 80, 1–4 | desert/badlands | [4, 3] | ON_GROUND, WORLD_SURFACE; tensura-mob rules |
| daemon | 7 (Magicium) | 40 | 160 | lesser + greater + arch daemon | Natural: all three `#tensura:is_hell` (4 underworld biomes); lesser w60, greater w30, arch **w1**, all 1–1. Underworld red_sands/sands also list lesser w40 / greater w5 natively. Evolution chain: lesser→greater→arch (`entity_existence/*.json`). | 60/30/1 | underworld only | [40,20] / [60,30] / [80,40] | ON_GROUND; hostile rules |
| moonlight | 5 | **1** | **4** | hinata_sakaguchi | **Variant only**: otherworlder spawn (`kyoya_tachibana` type, w5, 1–1, plains/desert/savanna/badlands/mountain + villages, charge 4.0/4.0) rolls `hinataChance = 50` → 1/50 otherworlders become Hinata (`KyoyaTachinbanaEntity` bytecode). No direct spawn entry. | otherworlder w5 | overworld surface | otherworlder [30, 20] | n/a |
| ruhk | 5 | **1** | **4** | gazel_dwargo | **Boss**: `GazelDwargoEntity implements IArenaBoss`, has `bossFightId`/`ServerBossEvent`. No spawn file, no biome modifier, no breeding — arena/boss-encounter spawn; exact trigger unverified. | — | — | — | n/a |

Notes on combined-soul crops: `hell_moth` accepts souls from hell_moth **or**
hell_caterpillar; `orc` accepts orc / orc_disaster / orc_lord; `daemon` accepts
all three daemon tiers (a single arch_daemon kill fills a jar much faster in
absolute souls but is far rarer).

## 3 Ranking — easiest → hardest to farm souls

1. **cattledeer** — w82, groups to 4, common biomes, day+night. Trivial.
2. **orc** — w80, groups to 4, chance [4,3] (most frequent roll in the mod), plus orc villages. Trivial; orc_lord/disaster add variety.
3. **giant_ant** — w80, groups to 4, forest/savanna.
4. **dragon_peacock** — w80, groups to 3, common biomes (y>40 is no restriction on surface).
5. **black_spider** — w80, caves + mansions; light≤5 fine underground.
6. **giant_bat** — w80, night-only [0,4], wide biome set.
7. **armorsaurus** — w60 but [4,2] spawn roll; badlands/caves.
8. **blade_tiger** — w60, forest, [8,6].
9. **one_eyed_owl** — w50, forest+mansion, [10,7].
10. **evil_centipede** — w40, jungle/taiga/swamp/caves.
11. **insectar (army_wasp)** — w40, flower biomes only, [11,8].
12. **tempest_serpent** — w40, mansion/caves/desert_of_death only.
13. **basilisk** — w30, savanna/mountain/desert_of_death.
14. **knight_spider** — w80 but desert/badlands only.
15. **unicorn** — w**7**, mountains only, [24,12].
16. **hell_caterpillar** — w20 but woodland_mansion + cherry_grove only.
17. **hell_moth** — w10, **woodland_mansion only**, [12,9].
18. **spear_toro** — w**2**, ocean only, must be 30<y<sea level in water.
19. **sissie** — w**1**, deep ocean only, same water band.
20. **megalodon** — underworld biomes only, w60–70 native but [30,15] roll and y>90 air spawn; Charybdis also summons them.
21. **lizardman** — structure-gated: must find a lizardmen village (surface or underground).
22. **daemon (lesser/greater)** — underworld only, w60/w30, [40,20]/[60,30].
23. **arch daemon (daemon crop)** — w**1**, [80,40] — rarest natural spawn on the list; also needs greater-daemon evolution.
24. **pegacorn** — not wild: requires tamed Pegasus **and** Unicorn breeding.
25. **moonlight (hinata)** — otherworlder (w5, charge 4.0 = max budget, itself rare) × 1/50 variant chance.
26. **ruhk (gazel_dwargo)** — arena boss, no natural spawn.

(Ordered within the daemon crop by effective difficulty; charybdis slots
between 24–25 as a one-per-cave boss — see flags.)

## 4. Flagged soul-cost mismatches

Current = souls/jar (×4 = per seed). "Suggest" = proposed souls/jar.

| Crop | Souls/jar | Difficulty | Flag | Decision |
|---|---|---|---|---|
| **charybdis** | **1** | One-per-rare-structure **boss** (1.2M magicule, boss-tier stats) | Severe under-cost on paper | **Rejected: intended design** — 4 boss kills per seed is deliberate; stays 1 |
| **moonlight** | **1** | Rare-otherworlder × 1/50 variant — possibly the rarest farmable soul | Severe under-cost on paper | **Rejected: intended design** — stays 1 |
| **ruhk** | **1** | Arena boss, no natural spawn | Severe under-cost on paper | **Rejected: intended design** — stays 1 |
| **spear_toro** | 12 → **16** | w2, ocean-only, narrow depth band | Moderate under-cost | **Applied**: 16 souls/jar (64/seed) |
| **sissie** | 12 → **16** | w1, deep-ocean-only | Moderate under-cost | **Applied**: 16 souls/jar (64/seed) |
| **unicorn** | 12 → **16** | w7, mountain-only, [24,12] | Borderline under-cost | **Applied**: 16 souls/jar (64/seed) |
| **hell_moth** | 12 → **16** | mansion-only w10 (caterpillar half is easier) | Borderline — moth side is rare | **Applied**: 16 souls/jar (64/seed) |
| **megalodon** | 20 | Underworld-only + air spawn + [30,15] | Borderline OK; Charybdis summons soften it | keep 20 |
| **lizardman** | 16 | Structure-gated but villages contain many | Probably OK | keep 16 |
| **orc** | 20 | Very common natural + village orcs | Borderline over-cost for plain orcs, but jar accepts orc_lord/disaster (rare) which justifies it | keep 20 |
| **daemon** | 40 | Arch daemon w1/[80,40] is the rarest natural mob; lesser/greater easier | OK for the crop as a whole (mixed sources) | keep 40 |
| **pegacorn** | 35 → **12** | Breeding-gated (needs two rare-ish mounts tamed), **no extraction route** — 140 kills/seed was harsher than daemon | Under-cost reversed by user retune | **Applied**: 12 souls/jar (48/seed) via schema v3 |
| **basilisk** | 35 → **24** | w30, decent biomes, [10,7], **no extraction route** | Over-cost for its spawn table | **Applied**: 24 souls/jar (96/seed) via schema v3 |
| T2 crops (8/jar) | 8 | All common-to-moderate natural spawns | OK | keep |
| Remaining T3 crops (12/jar) | 12 | Common natural spawns | OK | keep |

Applied via config schema migrations: v2 reset souls for unicorn,
hell_moth, sissie, spear_toro; v3 reset souls for pegacorn, basilisk.
Bosses keep 1 by design. See CHANGELOG.md.

## 5. Mobs with no natural spawn — how to obtain them

- **lizardman** — lizardmen villages (surface towers + underground complex,
  `structure_set/villages/lizardmen_*.json`); also a prisoner spawn in
  `dwarf_village`. Kill villagers inside.
- **charybdis** — `charybdis_cave` structure; boss triggered by
  `charybdis_core` block entity in the cave rooms (exact trigger unverified).
- **pegacorn** — breed a tamed Pegasus with a tamed Unicorn (either parent
  direction); offspring is auto-tamed.
- **orc_disaster** — not independently spawned: an Orc Lord
  (`orcLordChance = 1/900` orc variant, plus orc_village `orc_lord_spawn.nbt`)
  evolves into Orc Disaster via `OrcLordEntity.evolveToDisaster()`.
- **orc_lord** — ~1/900 wild orc variant + guaranteed-ish spawn NBT in orc
  villages.
- **hinata_sakaguchi (moonlight)** — 1/50 variant of the rare otherworlder
  spawn (`hinataChance` in `spawn_rate_config.toml`).
- **gazel_dwargo (ruhk)** — arena boss (`IArenaBoss`, `bossFightId`); summon
  trigger unverified — likely a quest/boss encounter, possibly boss_area
  dimension related.
- **arch_daemon** — natural but rarest weight (w1) in hell biomes; also the
  end of the lesser→greater→arch evolution chain.

## 6. Unverified items

- Exact trigger that spawns **Charybdis** (charybdis_core block entity
  proximity/interaction presumed from NBT block-entity tags — not traced in
  code).
- Exact trigger that spawns **Gazel Dwargo** (arena boss; no referencing class
  found — likely data-driven encounter or command/quest summon).
- Whether `checkMobSpawnRules` inside the template predicates adds
  category-specific light/space checks beyond obstruction (vanilla behavior —
  assumed standard).
- Whether structure-placed entities (lizardman/orc_lord NBTs) bypass the
  day/night `rollSpawn` chance — presumed yes (`MobSpawnType` is not natural
  spawn), consistent with SPAWNER bypass in predicates.
- `tensura:mobs_spawnable_on` / `web_blocks` / `parrots_spawnable_on` tag
  membership was not enumerated (block-tag JSONs not dumped); descriptions
  above use the tag names only.
