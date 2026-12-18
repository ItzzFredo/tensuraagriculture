# Roadmap — Planned Work

Everything still planned for Tensura Agriculture, roughly in priority
order. Completed systems are documented in `MOD_SUMMARY.md`.

---

## 1. Prodigy Talent Tree (Phase 4/5) — the big remaining feature

Prodigy currently has its core passives done and tested (Quick Study,
Head Start, Hard Lessons, toggle). The talent tree is the last stub.

### Status of the pieces already in place

- `ProdigyData` — per-player persistence (persistent NBT): XP, level,
  skill points, Hard Lessons counters, last-killer damage type.
  Unlocked-node state will live here too.
- `ProdigyEffects` — stub aggregators already wired into the passives:
  - `nodeMasteryMultiplier(entity)` → multiplies into Quick Study
    (clamped by `prodigy.max_mastery_multiplier`)
  - `nodeLearningBonus(entity)` → adds to Head Start's flat bonus
- `ProdigySkill.onPressed` — the "Tree" mode button; currently empty,
  needs to open the tree screen.
- `ProdigyEvents.onDeath` — already records the killing damage type
  (`last_killer_type`/`last_killer_time`) for the planned Survivor /
  Learn-from-Defeat node.
- Commands for testing: `/tensuraagriculture prodigy
  xp|level|points|reset [player]`.
- Config keys already defined: `respec_item`, `respec_count`,
  `max_mastery_multiplier`, `max_resistance_bonus`,
  `nullification_enabled`, `acquire_magicule_cost`,
  `learn_point_requirement`, `head_start_bonus`,
  `hard_lesson_hits_required`, `hard_lesson_hit_interval_seconds`.
- Wiki page already documents the tree's existence — keep the in-game
  behavior in sync with `tensuraagriculture.wiki.skill.prodigy.description`.

### Still to build

- [ ] **Node definitions** — branches, effects, point costs,
      prerequisites. Design pending (owner has a design to provide).
      Planned branches hinted at so far: mastery gain, learning speed,
      resistances/damage reduction, nullification ("Second Nature"),
      Survivor/Learn-from-Defeat.
- [ ] **Tree XP sources** (decided: multiple):
  - small XP/sec while Prodigy is toggled on
  - XP on skill learn / mastery gain, scaled by skill tier
  - activity-based XP from kills and mining — possibly split per
    branch so different activities feed different parts of the tree
- [ ] **Persistence for unlocked nodes** — extend `ProdigyData` with a
      node-unlock set + respec refund logic.
- [ ] **Purchase logic (server)** — validate points/prereqs, consume
      points, apply effects, sync to client.
- [ ] **Tree GUI (client)** — pan/zoom node screen opened by the Tree
      button. Needs:
  - a client screen + packet(s) for node clicks/respec
  - background texture `assets/tensuraagriculture/textures/gui/prodigy_tree.png`
    (512×320 — see `TEXTURES_NEEDED.md`)
  - node icons reuse vanilla/Tensura item sprites (no per-node art)
- [ ] **Respec** — consume `respec_item` × `respec_count`, refund all
      spent points, clear unlocks.
- [ ] **Wire `ProdigyEffects`** — replace stubs with real node lookups
      once nodes exist.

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
- [ ] **Mob crops should feed their own mob.** A crop grown from a
      mob's soul should have a logical use tied to that mob — e.g. its
      essence should be able to craft that mob's spawn egg / summoning
      item. Known gap: Charybdis essence currently can't craft the
      Charybdis egg — check every mob crop for the same problem.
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
