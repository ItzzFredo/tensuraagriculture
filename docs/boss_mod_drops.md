# Boss mod drops — research for crop planning

Bosses under consideration for Magicium-tier mob crops (soul-jar seeds).
Rimuru Clone and Veldora Tempest are excluded per user decision.
Dragon Star (`foxboss:dragon_star`) is a projectile entity, not a
killable boss — excluded.

Soul viability: none of these mods use Tensura's `soul_drop_excluded`
tag, so all five should drop souls on kill (Soulium Dagger ~1 soul/kill,
or soul_extraction recipes). NEB bosses are in `no_synthesise`, which
only blocks Tensura's soul-synthesis skill, not drops.

Legend: ✅ confirmed from jar data / ⚠️ inferred from Tensura systems /
❓ needs in-game verification.

---

## tensura_neb (Not Enough Bosses)

### Carrion — `tensura_neb:carrion`
Royal Beast boss (lion/tiger/elephant fusion).
Stats: 3000 spiritualHealth, ~500–525k aura, ~100–125k magicule.
Abilities: royal_beast, elephant_stampede, roaring_lion_punch, aura_slash,
plus all-rampart resistances.

| Drop | Source | Status |
|---|---|---|
| Soul (soul jar fill) | Tensura DeathHandler | ⚠️ |
| Gear/equipment | `dropEquipment()` — spawns with loot-table gear | ⚠️ |
| EP orbs / magicule | Tensura kill rewards | ⚠️ |
| Vanilla loot table | `loot_table/entities/carrion.json` — **EMPTY, no pools** | ✅ |

❓ Does it drop the White Tiger Azure Dragon Halberd? (It's Carrion's
signature weapon; `gear_existence` lists it at minEP 80,000 — may be a
craftable/loot item rather than a drop.)

### Luminous Valentine — `tensura_neb:luminous_valentine`
Demon Lord-tier boss, "Queen of Nightmares".
Stats: 10000 spiritualHealth, 1M aura, **4–4.05M magicule** (highest of
the five). Abilities: lust, charm, blood_mist, divine_ki_release,
physical_attack_nullification, shadow_bind, near-full nullification
coverage.

| Drop | Source | Status |
|---|---|---|
| `tensura:zane_blood` ×1–3 | entity loot table | ✅ |
| Soul | Tensura DeathHandler | ⚠️ |
| Gear/equipment | dropEquipment | ⚠️ |
| EP orbs | Tensura kill rewards | ⚠️ |

❓ Does she drop `tensura_neb:night_rose`? It's registered as gear with
minEP 1,000,000 and an `energy_steal` engraving — thematically her
weapon/relic. Check in-game.

### Rimuru Tempest — `tensura_neb:rimuru_ogre_fight`
"Rimuru vs Ogre" fight variant — statistically much weaker than the
other bosses (110k magicule, 50k aura, 3000 HP) but carries Rimuru's
kit: predator, great_sage, degenerate, coercion, black lightning,
black flame, molecular manipulation, body double.

| Drop | Source | Status |
|---|---|---|
| `tensura:slime_core` ×1 | entity loot table | ✅ |
| `tensura:slime_chunk` ×10–20 | entity loot table | ✅ |
| `tensura:hipokute_flower` ×1–5 | entity loot table | ✅ |
| Soul | Tensura DeathHandler | ⚠️ |
| Gear/equipment | dropEquipment | ⚠️ |

Note: this is a "tempest"/event fight entity — verify it's summonable
or farmable repeatedly, not a one-off cutscene boss.

---

## foxboss_leon_cromwell

### Leon Cromwell — `foxboss_leon_cromwell:leon_cromwell`
Humanoid raid boss, spawns in the Golden City of El Dorado structure.
Stats: 4000 spiritualHealth, ~500–525k... (see entity_existence:
1M magicule, 600k aura). Abilities: hero_haki, thought_acceleration,
universal_perception, chant_annulment, multilayer_barrier,
ultraspeed_regeneration, spatial_motion, warp_portal, solar_beam,
solar_wave, aura_sword, aura_slash.

| Drop | Source | Status |
|---|---|---|
| Soul | Tensura DeathHandler | ⚠️ |
| Gear/equipment | dropEquipment (TensuraHumanoidEntity) | ⚠️ |
| EP orbs | Tensura kill rewards | ⚠️ |
| Vanilla-style loot | **No loot table in jar** — drops are code/Tensura-driven | ✅ |

Special: `leon_cromwell_spawner` block exists (boss spawner, likely
structure-placed or craftable — check recipe). Spiritron mechanic
(sword/body modes) is a fight gimmick, not a drop.

❓ Any unique drops? Check if it drops skill books, magic crystals, or
gear with spiritron-related effects.

---

## foxboss

### Milim Nava — `foxboss:milim`
Humanoid raid boss. Stats: 4000 spiritualHealth, 1M magicule,
600k aura. Huge ability list incl. wrath, dragon_eye, demon_lord_haki,
infinite_regeneration, spatial_storage, ~20 resistances.
`MilimCarrionHostility` class suggests she hunts Carrion — possible
summon/rival mechanic.

| Drop | Source | Status |
|---|---|---|
| Soul | Tensura DeathHandler | ⚠️ |
| Gear/equipment | dropEquipment | ⚠️ |
| EP orbs | Tensura kill rewards | ⚠️ |
| Vanilla-style loot | **No loot table in jar** | ✅ |

Special: `MilimJukeboxMusic` — she may play music / drop a music disc?
`MilimEnergyUpgrade` — check if it's an entity upgrade or drop.

❓ Does she drop anything unique (disc, weapon, crafting material)?

---

## Open questions for in-game verification

1. Carrion: halberd drop or craft-only? Any material drops at all?
2. Luminous Valentine: night_rose drop?
3. Rimuru Tempest: repeatable spawn method? (summon item? structure?)
4. Leon Cromwell: unique drops? Is `leon_cromwell_spawner` obtainable?
5. Milim Nava: music disc / energy upgrade drops? Spawn method?
6. All: confirm soul jars actually fill from these bosses (dagger test).
