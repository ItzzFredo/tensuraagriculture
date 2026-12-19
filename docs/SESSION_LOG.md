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
