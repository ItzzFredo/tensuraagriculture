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
