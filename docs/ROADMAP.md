# Roadmap — Planned Work

Everything still planned for Tensura Agriculture, roughly in priority
order. Completed systems are documented in `MOD_SUMMARY.md`.

---

## 1. Prodigy Talent Tree (Phase 4/5) — the big remaining feature

Prodigy currently has its core passives done and tested (Quick Study,
Head Start, Hard Lessons, toggle). The talent tree is the last stub.

### Status of the pieces already in place

- `ProdigyData` — per-player persistence (persistent NBT): XP, level
  (derived: `xp / xp_per_level`, cap 100), spent points, unlocked-node
  set, Hard Lessons counters, last-killer damage type, Second Wind
  cooldown, seen-mob set for first-kill bonuses.
- `ProdigyEffects` — real node aggregation: attribute-mapped effects
  (max HP, melee damage, attack speed, magic resist, aura/magicule
  regen & gain), combat math helpers, mastery/learning/eureka math.
- `ProdigySkill.onPressed` — opens the tree screen via
  `ProdigyNetwork.sendOpenTree`.
- `ProdigyEvents.onDeath` — records killer + Warrior kill XP + Mentor
  ally-kill XP.
- Commands for testing: `/tensuraagriculture prodigy
  xp|level|points|reset [player]`.
- Config keys: `respec_item`, `respec_count`, `max_mastery_multiplier`,
  `max_resistance_bonus`, `nullification_enabled`, `xp_per_level`,
  `xp_trickle_per_second`, `xp_cap_<source>_per_minute` (scholar,
  warrior, artisan, survivor, mentor), `disabled_branches`,
  `disabled_nodes`, `second_wind_enabled`, `second_wind_cooldown_seconds`,
  plus the passives/hard-lesson keys.
- Wiki page already documents the tree's existence — keep the in-game
  behavior in sync with `tensuraagriculture.wiki.skill.prodigy.description`.

### Implemented (foundation + Scholar branch + partial others)

- [x] **60-node list encoded** — `data/tensuraagriculture/prodigy_tree/
      {scholar,survivor,artisan,warrior,mentor}.json`, reloadable via
      `/reload` (SimpleJsonResourceReloadListener).
- [x] **Auto-layout** — `ProdigyTree.layout()` positions nodes by branch
      column + prerequisite depth for the GUI.
- [x] **Purchase/respec (server)** — `ProdigyTree.purchase/respec`,
      points = level − spent, prereqs = all listed nodes, respec costs
      `respec_item` × `respec_count` (8× medium magic crystal default).
- [x] **Networking** — `ProdigyNetwork`: OpenTree/TreeState S2C,
      Purchase/Respec C2S.
- [x] **Tree GUI** — `ProdigyTreeScreen`: pan (drag), zoom (scroll),
      branch colors, tooltips, click-to-purchase, respec button.
      Placeholder visuals until `prodigy_tree.png` texture exists.
- [x] **XP engine** — `ProdigyXp`: trickle (config/sec), Scholar
      (skill unlock + mastery/learning gains), Warrior (kills, first-of-
      type bonus via seen-mob set), Artisan (block break, crop harvest),
      Survivor (damage taken, near-death), Mentor (ally skill-learn/
      mastery/kill events via `SubordinateHelper`). Per-source 60s caps.
- [x] **Scholar branch** — all 12 nodes live: mastery % via
      `ABILITY_MASTERY_GAIN` attribute (global) + `SKILL_MASTERY` event
      (scoped/low-mastery/Eureka), learning % via `SKILL_LEARNING`
      event, Sage Heart capstone.
- [x] **Survivor partial** — Thick Skin/Hardy/Iron Will (attrs where
      mappable), Tenacious low-HP reduction, Avoidance dodge, Endurance
      regen, Learn from Defeat (killer-type damage reduction + 2x
      resistance learning), Second Wind, Unbreakable reflect. Still
      inert: resistance-effectiveness %, degradation reduction,
      nullification chance, scar-tissue resistance bonus.
- [x] **Warrior partial** — Battle Spirit/Aggressive/Elemental (attrs +
      event damage), Arcane Armor, Duelist attack speed. Still inert:
      Bloodlust, Spell Weave, Battle Momentum, Berserker, Executioner,
      Tyrant extras, crit chance.
- [x] **Mentor partial** — Shared Lessons (mastery sharing implemented),
      Natural Leader/Pack Tactics damage math. Still inert: most ally
      auras/buffs, cooldown reduction, Iron Legion, Teacher, Legend.
- [x] **Artisan partial** — XP on break/harvest only. All node effects
      (yield, growth, mining, vein miner, fortune, etc.) still inert.

### Still to build (branch-by-branch effect handlers)

- [ ] Artisan node effects: harvest yield, crop growth aura, mining
      speed, vein miner, salvager extra drop, tinkerer durability,
      fortune, harvester XP bonus, prospector ore reveal, artificer
      fuel, muscle memory stacks, Master Hand capstone.
- [ ] Warrior node effects: Bloodlust, Spell Weave, Battle Momentum,
      Berserker, Executioner, Duelist crit, Tyrant capstone.
- [ ] Survivor node effects: resistance effectiveness/degradation
      (need Tensura resistance-calc hook), nullification chance,
      scar-tissue resistance bonus.
- [ ] Mentor node effects: ally stat/regen/damage auras, symbiosis,
      tactician combat bonus, war chorus cooldowns, iron legion
      damage reduction + revive, teacher learning aura, inspiring
      presence, Legend capstone.
- [ ] `prodigy.max_resistance_bonus` clamp enforcement on resistance
      nodes once those handlers exist.
- [ ] Tree GUI background texture `textures/gui/prodigy_tree.png`
      (512×320 — see `TEXTURES_NEEDED.md`).

### Design constraints already decided

- Prodigy is opt-in: everything gated behind the skill toggle.
- Never auto-granted by EP gain (`checkAcquiringRequirement` returns
  false — fixed in `083430e`). Obtained via character-creation starter
  pool or admin commands only.
- Caps exist so the tree can't reach immunity: mastery multiplier cap
  and resistance/damage-reduction cap (`max_resistance_bonus`).
- `prodigyNullificationEnabled` gates the Second Nature node's
  nullification effects.

---

## 2. Art / assets still needed

Tracked in `TEXTURES_NEEDED.md` — only two placeholders remain:

- [ ] Prodigy skill icon (`textures/skill/unique/prodigy.png`, 32×32)
- [ ] Talent tree GUI background (`textures/gui/prodigy_tree.png`,
      512×320) — needed when the tree GUI is built

---

## 3. Crop & recipe audit

Full review of every crop's theme, seed material and crafting recipe —
no lazy or illogical assignments.

- [ ] **Audit all crops** (`TensuraCrops.CROPS` + `MOB_CROPS`): each
      crop's material should match what it actually yields and what
      it's used for. Seed ingredient should be thematically/logically
      related to the crop (e.g. a metal crop shouldn't be seeded with
      an unrelated mob drop, a monster crop should use that mob's
      soul/drop, not a generic stand-in).
- [ ] **Audit every recipe** the crops feed: seed crafting, essence
      recipes, and downstream outputs (potions, bottles, gear materials,
      sword/armor mats, spawn eggs, summoning items). Each output should
      pull from the crop that logically produces it — no shortcuts like
      "crop A's essence works for thing B because it was convenient."
- [x] ~~Mob crops should feed their own mob~~ — **decided against:**
      spawn egg recipes were prototyped then removed. Principle: crops
      mirror what mobs actually drop; mobs don't drop their own eggs,
      so essences never craft spawn eggs or other non-drop items.
- [ ] **Known issue — Hinata's swords:** two different crops currently
      feed materials for Hinata's swords, which isn't logical. (Hinata
      is just one example — sweep for every case where unrelated crops
      feed the same gear/material line.) Pick the one correct crop and
      route the recipes through it, or split them properly if two
      distinct materials are actually intended.
- [ ] Fixes land as edits to `TensuraCrops` defs and/or recipe JSONs;
      remember crop `material`/`tier` are also config-overridable, so
      audit the defaults *and* note which keys users may have changed.

---

## 4. Polish / possible follow-ups (not scheduled)

- **GE enchant table** — `EvolutionEnchants` is a hardcoded map
  (paxels + MA/Agradditions gear). Easy to extend if more evolvable
  gear is added; could move to datapack JSON if the list grows.
- **Skill potion tuning** — weights/blacklists/catalysts are all
  config-driven already; balance pass once the tree exists.
- **Ore Sense** — feature-complete; only config tuning if desired.

---

## Notes for future sessions

- Build: `./gradlew build` → `build/libs/tensuraagriculture-1.0.0.jar`,
  copy into the CurseForge instance `mods/` folder manually.
- Decompiled Tensura/GE classes for reference live in `tensura_jar/`
  and `dev/gearevo/` (not committed).
- User tests in single-player with cheats; `/tensura edit ...` commands
  are used heavily for testing.
