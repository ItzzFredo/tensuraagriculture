# Roadmap — Planned Work

Everything still planned for Tensura Agriculture, roughly in priority
order. Completed systems are documented in `MOD_SUMMARY.md`.

---

## 1. Prodigy Talent Tree (Phase 4/5) — the big remaining feature

Prodigy currently has its core passives done and tested (Quick Study,
Head Start, Hard Lessons, toggle). The talent tree is the last stub.

### Status of the pieces already in place

- `ProdigyData` — per-player persistence (persistent NBT): XP, level
  (derived: `xp / xp_per_level`, capped at `ProdigyTree.maxLevel()` =
  combined cost of all enabled nodes), spent points, unlocked-node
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
- [x] **Warrior complete** — all 12 nodes live via a new outgoing-
      damage hook (`onPlayerDealDamage` on LivingIncomingDamageEvent,
      melee = `TensuraDamageHelper.isPhysicalAttack`, magic =
      `isTensuraMagic`): Battle Spirit/Elemental scoped mastery &
      damage, Aggressive melee attr, Bloodlust missing-HP scaling,
      Aura Flow, Spell Weave (magic hit arms next melee attack,
      charge consumption), Battle Momentum hit stacks (5s window),
      Berserker low-HP damage + MAGIC_COST_MULTIPLIER aura discount,
      Arcane Armor, Executioner execute threshold, Duelist attack
      speed + crit rolls, Tyrant capstone (battlewill mastery, cap
      20 momentum, double weave).
- [x] **Mentor partial** — Shared Lessons (mastery sharing implemented),
      Natural Leader/Pack Tactics damage math. Still inert: most ally
      auras/buffs, cooldown reduction, Iron Legion, Teacher, Legend.
- [x] **Artisan complete** — all 12 nodes live: yield bonus drops,
      crop-growth aura (randomTick rate), mining speed (BreakSpeed),
      ore/crop vein miner (cap 16), salvager extra drops, tinkerer
      durability mixin + anvil repair discount, fortune-like bonus
      drops, artisan XP bonus, prospector ore X-ray pulse (reuses
      Ore Sense client state), artificer furnace-fuel aura (accessor
      mixin), Muscle Memory action stacks + Master Hand capstone.

### Still to build (branch-by-branch effect handlers)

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

## 3. Crop & recipe audit — DONE (commit 23c6451, spawn eggs later removed in 59a6844)

Full review of every crop's theme, seed material and crafting recipe —
no lazy or illogical assignments.

- [x] **Audit all crops** (`TensuraCrops.CROPS` + `MOB_CROPS`): each
      crop's material should match what it actually yields and what
      it's used for. Seed ingredient should be thematically/logically
      related to the crop (e.g. a metal crop shouldn't be seeded with
      an unrelated mob drop, a monster crop should use that mob's
      soul/drop, not a generic stand-in).
- [x] **Audit every recipe** the crops feed: seed crafting, essence
      recipes, and downstream outputs (potions, bottles, gear materials,
      sword/armor mats, summoning items). Each output should
      pull from the crop that logically produces it — no shortcuts like
      "crop A's essence works for thing B because it was convenient."
- [x] ~~Mob crops should feed their own mob~~ — **decided against:**
      spawn egg recipes were prototyped then removed. Principle: crops
      mirror what mobs actually drop; mobs don't drop their own eggs,
      so essences never craft spawn eggs or other non-drop items.
- [x] **Known issue — Hinata's swords:** resolved — only moonlight
      essence feeds Dead End Rainbow + Holy Armaments; ruhk essence
      feeds the Battlewill Manual. No other crop feeds those outputs.
- [x] Fixes landed as edits to `TensuraCrops` defs and recipe JSONs;
      config-overridable `material`/`tier` keys documented in
      `tensuraagriculture-common.toml`.
- [x] **Hero/boss soul jars reworked** (af7c22d): moonlight, ruhk and
      charybdis crops need 4 single-soul jars (1 soul per jar,
      soulRequirement=1); other mob crops keep higher soul counts as
      intended sinks. Charybdis essence 3x3 crafts `tensura:charybdis_core`.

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
