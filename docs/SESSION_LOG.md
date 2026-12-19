# Session Log

Running log of work sessions, newest first. Each session gets its own
dated file; this index links them all.

- [2026-12-18](SESSION_2026-12-18.md) — Prodigy EP-grant fix, Hard
  Lessons tuning, `config all` command, crop audit + hero crops,
  talent-tree plan

## 2026-12-18 (cont.) — Prodigy talent tree foundation

- 60-node approved list encoded as datapack JSON
  (`data/tensuraagriculture/prodigy_tree/*.json`), reloadable via `/reload`.
- Full stack built: `ProdigyNode`/`ProdigyTree` (loader + auto-layout +
  purchase/respec), `ProdigyData` node/points persistence,
  `ProdigyXp` 6-source XP engine with per-minute anti-AFK caps,
  `ProdigyNetwork` packets, `ProdigyTreeScreen` pan/zoom GUI.
- Scholar branch fully live (mastery/learning/Eureka via skill events);
  Survivor/Warrior/Mentor partially implemented; Artisan effects pending.
- Config: `xp_per_level`, trickle rate, 5 XP caps, `disabled_branches`,
  `disabled_nodes`, Second Wind toggles.

## 2026-12-19 — Talent tree complete + finished art

- Artisan branch: all 12 nodes live (yield/growth/mining/vein miner/
  salvager/tinkerer/fortune/xp/prospector/artificer/muscle memory/
  Master Hand). Vein miner restricted to ores + crops.
- Warrior branch: all 12 nodes live; fixed dead `outgoingDamageMultiplier`
  (was never called — Aggressive/Elemental Edge/Pack Tactics silently
  inert until wired via LivingIncomingDamageEvent).
- Mentor branch: all 12 nodes live via new `MentorAuras` — attribute
  grants with expiry-based cleanup, event-driven legion/teacher/chorus.
- Survivor resistance nodes: cracked Tensura's pipeline — resistance is
  attribute-driven (`damage -= damage*attr`), ResistSkill multiplier is
  a global config constant. Iron Will/Unbreakable/Scar Tissue apply
  flat ADD_VALUE to all `*_RESISTANCE` attrs (also fixed dead
  arcane-armor magic_resistance). Thick Skin/Second Nature applied in
  LivingIncomingDamageEvent vs mastered-resist coverage. Symbiosis +
  Legend resist_inherit share mentor resistance with allies.
- Boss soul jars: moonlight/ruhk/charybdis cap at 1 soul/jar, seeds
  need 4 jars (4 kills). Other mob crops unchanged.
- Charybdis core recipe (essence x9 shapeless->3x3).
- Textures: user art installed; fixed two wiring bugs — tree screen
  never blit the backdrop (flat fill since blur fix) and
  Skill.getSkillIcon() hardcodes tensura namespace (overrode
  getSkillIcon in ProdigySkill).
- ALL 60 talent-tree nodes now implemented. Tree feature-complete.

## Audit rework — Phase A (commit be3bee1) + Phase C
- Plan v2 saved to docs/AUDIT_REWORK_PLAN.md (owner corrections: C before
  D, D split into D1-D3 then Growth Core, chestplate count fix confirmed).
- A1 pure_magisteel essence recipe; A2 seven unique stop-gap shapes;
  A3 crop: conditions on 105 recipes via tools/add_crop_conditions.py
  (silver_ingot_from_essence exempt); A5 potion conditions.
- A4 Gear Evolution: 36 addon chains (shears/bow/crossbow/fishing_rod/
  scythe/sickle x 6 tiers), MA_PIECES + mining_ep_tools extended,
  GearFishingEp ItemFishedEvent handler (GE has no fishing EP source;
  writes tensura:ep/max_ep components, config gear_evolution.
  fishing_ep_per_catch=5, gated on gearevolution loaded).
- C1 skill potion essence counts now config-driven
  (skill_potions.essence_counts.<kind>; defaults 1/2/2/3/3/3/4/8 by
  kind); SkillPotionRecipe.matches sums essence stacks.
- C2 life bottle cap: life_bottles.max_per_type (0=unlimited, off by
  default) + diminishing_returns (halves boost increment per prior
  drink); counters in NeoForge attachment LifeBottleData.COUNTS with
  copyOnDeath; creative bypasses.
- In-game check pending: 7 reshaped recipes + pure magisteel, crop
  toggle reload, inferium shears EP, fishing rod EP + evolution.

## Phase D1-D3 (commit 9bc15bc)
- MAGICIUM CropTier (value 6, gold) via MA plugin registerTier;
  anonymous subclass makes Supremium farmland still valid (migration).
- 9 crops moved to Magicium + audit re-tier (mithril 4, elementals
  3/4, crystals 2/3/4, slime_core 3, lizardman/marionette 4).
- magicium_essence (4 supremium + high crystal) feeds seed infusion
  via CropTier.setEssence; magicium_farmland = InfusedFarmlandBlock,
  crafted farmland+essence+high crystal.
- Deferred: D4 Growth Core (needs Awakened Supremium accelerator
  range/growth from tooltip), B1/B3 (need tiers, now unblocked),
  B2 cost ladder.
