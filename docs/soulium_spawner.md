# Soulium Spawner essence costs

Reference for MA's `soulium_spawner` machine recipes: each recipe consumes
`<mob>_essence` items per spawn cycle and rolls the listed entities by weight.
Our mod currently has **no** soulium_spawner recipes — section 2 is the
planning table for adding them.

Recipe format (MA):

```json
{
  "type": "mysticalagriculture:soulium_spawner",
  "neoforge:conditions": [{ "type": "mysticalagriculture:crop_enabled", "crop": "<crop id>" }],
  "input": { "item": "<essence item>", "count": <N> },
  "entities": [{ "entity": "<entity id>", "weight": <w> }]
}
```

## 1. MA's vanilla-mob recipes (21)

Source: `data/mysticalagriculture/recipe/soulium_spawner/*.json` in
`MysticalAgriculture-1.21.1-8.0.30.jar`.

| Mob | Essence item | Count/spawn | Entities spawned (weight) |
|---|---|---|---|
| Armadillo | `mysticalagriculture:armadillo_essence` | 12 | armadillo (1) |
| Bee | `mysticalagriculture:honey_essence` | 12 | bee (1) |
| Blaze | `mysticalagriculture:blaze_essence` | 24 | blaze (1) |
| Breeze | `mysticalagriculture:breeze_essence` | 24 | breeze (1) |
| Chicken | `mysticalagriculture:chicken_essence` | 12 | chicken (1) |
| Cow | `mysticalagriculture:cow_essence` | 12 | cow (1) |
| Creeper | `mysticalagriculture:creeper_essence` | 16 | creeper (1) |
| Enderman | `mysticalagriculture:enderman_essence` | 24 | enderman (1) |
| Fish | `mysticalagriculture:fish_essence` | 12 | cod (8), salmon (8), tropical_fish (3), pufferfish (1) |
| Ghast | `mysticalagriculture:ghast_essence` | 24 | ghast (1) |
| Guardian | `mysticalagriculture:prismarine_essence` | 16 | guardian (1) |
| Phantom | `mysticalagriculture:phantom_essence` | 12 | phantom (1) |
| Pig | `mysticalagriculture:pig_essence` | 12 | pig (1) |
| Rabbit | `mysticalagriculture:rabbit_essence` | 16 | rabbit (1) |
| Sheep | `mysticalagriculture:sheep_essence` | 12 | sheep (1) |
| Skeleton | `mysticalagriculture:skeleton_essence` | 16 | skeleton (19), bogged (1) |
| Slime | `mysticalagriculture:slime_essence` | 12 | slime (1) |
| Spider | `mysticalagriculture:spider_essence` | 16 | spider (1) |
| Squid | `mysticalagriculture:squid_essence` | 12 | squid (9), glow_squid (1) |
| Turtle | `mysticalagriculture:turtle_essence` | 12 | turtle (1) |
| Wither Skeleton | `mysticalagriculture:wither_skeleton_essence` | 32 | wither_skeleton (1) |
| Zombie | `mysticalagriculture:zombie_essence` | 16 | zombie (19), zombie_villager (1) |

Pattern: passive/low-threat mobs cost **12**, standard hostile mobs **16**,
early-game Nether/end-game threats **24**, Wither Skeleton **32**.

## 2. Our mod's mob crops — essence count TBD

All essence items live in the `mysticalagriculture` namespace as
`mysticalagriculture:<crop>_essence` (MA registers crop items itself).
"Soul jars" = soul-jar fill needed per jar; a seed recipe needs 4 full jars.
Entity ids below are the `soul:` material spec — reuse them as the
`soulium_spawner` `entities` list (assign weights as desired).

| Crop | Display name | Tier | Essence item | Soul jars | Entities (soul spec) | Essence/spawn (TBD) |
|---|---|---|---|---|---|---|
| giant_ant | Giant Ant | TWO | `mysticalagriculture:giant_ant_essence` | 8 | tensura:giant_ant | |
| insectar | Insectar | TWO | `mysticalagriculture:insectar_essence` | 8 | tensura:army_wasp | |
| black_spider | Black Spider | TWO | `mysticalagriculture:black_spider_essence` | 8 | tensura:black_spider | |
| evil_centipede | Evil Centipede | TWO | `mysticalagriculture:evil_centipede_essence` | 8 | tensura:evil_centipede | |
| giant_bat | Giant Bat | TWO | `mysticalagriculture:giant_bat_essence` | 8 | tensura:giant_bat | |
| tempest_serpent | Tempest Serpent | TWO | `mysticalagriculture:tempest_serpent_essence` | 8 | tensura:tempest_serpent | |
| cattledeer | Cattledeer | TWO | `mysticalagriculture:cattledeer_essence` | 8 | tensura:cattledeer | |
| knight_spider | Knight Spider | THREE | `mysticalagriculture:knight_spider_essence` | 12 | tensura:knight_spider | |
| unicorn | Unicorn | THREE | `mysticalagriculture:unicorn_essence` | 4 | tensura:unicorn | |
| hell_moth | Hell Moth | THREE | `mysticalagriculture:hell_moth_essence` | 16 | tensura:hell_moth, tensura:hell_caterpillar | |
| armorsaurus | Armorsaurus | THREE | `mysticalagriculture:armorsaurus_essence` | 12 | tensura:armorsaurus | |
| blade_tiger | Blade Tiger | THREE | `mysticalagriculture:blade_tiger_essence` | 12 | tensura:blade_tiger | |
| sissie | Sissie | THREE | `mysticalagriculture:sissie_essence` | 16 | tensura:sissie | |
| spear_toro | Spear Toro | THREE | `mysticalagriculture:spear_toro_essence` | 16 | tensura:spear_toro | |
| one_eyed_owl | One-Eyed Owl | THREE | `mysticalagriculture:one_eyed_owl_essence` | 12 | tensura:one_eyed_owl | |
| dragon_peacock | Dragon Peacock | THREE | `mysticalagriculture:dragon_peacock_essence` | 12 | tensura:dragon_peacock | |
| megalodon | Megalodon | FOUR | `mysticalagriculture:megalodon_essence` | 20 | tensura:megalodon | |
| lizardman | Lizardman | FOUR | `mysticalagriculture:lizardman_essence` | 16 | tensura:lizardman | |
| pegacorn | Pegacorn | FOUR | `mysticalagriculture:pegacorn_essence` | 4 | tensura:pegacorn | |
| orc | Orc | FOUR | `mysticalagriculture:orc_essence` | 20 | tensura:orc, tensura:orc_disaster, tensura:orc_lord | |
| basilisk | Basilisk | FOUR | `mysticalagriculture:basilisk_essence` | 24 | tensura:basilisk | |
| charybdis | Charybdis | MAGICIUM (7) | `mysticalagriculture:charybdis_essence` | 1 | tensura:charybdis | |
| daemon | Daemon | MAGICIUM (7) | `mysticalagriculture:daemon_essence` | 40 | tensura:lesser_daemon, tensura:greater_daemon, tensura:arch_daemon | |
| moonlight | Moonlight | FIVE | `mysticalagriculture:moonlight_essence` | 1 | tensura:hinata_sakaguchi | |
| rukh | Ruhk | FIVE | `mysticalagriculture:ruhk_essence` | 1 | tensura:gazel_dwargo | |
| carrion | Carrion | MAGICIUM (7) | `mysticalagriculture:carrion_essence` | 1 | tensura_neb:carrion | 64 |
| luminous_valentine | Luminous Valentine | MAGICIUM (7) | `mysticalagriculture:luminous_valentine_essence` | 1 | tensura_neb:luminous_valentine | 64 |
| rimuru_tempest | Rimuru Tempest | MAGICIUM (7) | `mysticalagriculture:rimuru_tempest_essence` | 1 | tensura_neb:rimuru_ogre_fight | 64 |

Boss crops are optional: registered only while `tensura_neb` is
installed (`OPTIONAL_MOB_CROPS` in TensuraCrops); their recipes also
carry a `neoforge:mod_loaded` condition. Leon Cromwell and Milim Nava
excluded — unfinished bosses.

Notes:

- Multi-entity crops (hell_moth, orc, daemon) map naturally to weighted
  `entities` lists — e.g. orc could be orc (wN) / orc_disaster (w1) /
  orc_lord (w1) for rarity.
- Hero crops (moonlight, rukh) have soul requirement 1 — decide whether
  they should be spawnable at all.
- Once counts are chosen, recipes go in
  `src/main/resources/data/tensuraagriculture/recipe/soulium_spawner/<crop>.json`
  with the `crop_enabled` condition set to `tensuraagriculture:<crop>`.
