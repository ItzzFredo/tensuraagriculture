# Skills Requiring Design

Backlog of skill ideas that are **not yet designed or implemented**.
Each entry needs: mechanic description, numbers, mastery scaling,
config keys, wiki text, icon, and acquisition path decided before
coding. Move finished designs to the bottom or delete the entry.

Legend: `[ ]` needs design · `[~]` partially designed · `[x]` done

---

## Plant race / agriculture line

- [ ] **Gardener-style crop sense** — reference: Tensura Mysticism's
  `Gardener` (unique skill, decompiled). It passively scans nearby
  crops (CropBlock / HipokuteGrass / StemBlock), grows them a stage
  with a per-harvest mastery chance, counts "matured crops" into
  Entwine charges (1 per 25), and has 3 modes: Blessing (enchant held
  food with a time-of-day buff), Overgrow (toggle buff while 25+
  mature crops nearby), Entwine (spend charges to strike hostiles in
  10 blocks). Our Verdant Touch covers only the growth half — a
  dedicated agriculture skill could take the blessing/entwine side.
  Decide: new race stage skill, learnable EXTRA skill, or unique?

- [ ] **Green Thumb (Prodigy artisan node idea)** — bonus growth/
  harvest yield for crops the player tends. Overlaps Verdant Touch;
  decide whether it stays a tree node or becomes its own skill.

- [ ] **Seed recall / harvest sense** — notify or auto-collect fully
  grown crops in radius. Strong QoL; decide radius, tick cost, and
  whether it conflicts with One and Only's "no subordinates" theme.

- [ ] **Living fertilizer / soil blessing** — standing on fertilized
  soil grants buffs; ties into Deep Roots' "on soil" mechanic.

## Prodigy / learning line

- [ ] **Unused talent-node params** — `second_wind.hp/cooldown`,
  `tinker.durability`, `learn_from_defeat.learning_speed`,
  `teacher.requires_mastered` exist in the tree JSON but behavior is
  hardcoded/config-driven. Either wire them up or prune the JSON.

- [ ] **Eureka chain tuning** — echoed mastery gains can re-trigger
  Eureka. Decide: allow chains (current), cap at one echo, or add
  diminishing returns.

- [ ] **Ally filter for mentor systems** — auras / Shared Lessons /
  Pack Tactics currently treat ANY nearby player as an ally.
  Decide: keep co-op generosity or restrict to party/subordinate.

## Utility / extra skills

- [ ] **Second Wind edge cases** — dodge/save can trigger on void
  damage and checks pre-armor damage. Decide intended behavior.

- [ ] **Size-based skill synergies** — Plant Size (x0.1–x2.0) is live;
  decide whether other skills should interact (e.g., Vermin-sense at
  small size, reach bonus at large size).

- [ ] **Flavor pass** — addon/Tensura descriptions are in-fiction
  ("A mysterious ritual that reverses the principle of..."), ours
  are mechanical specs. Optional rewrite in Tensura's voice.

## Reference material

- Gardener bytecode notes: `mysticism-neoforge-2.2.1.jar` (disabled
  in the CF instance) — `UniqueMysticismSkillConfig$Gardener` +
  `GardenerHandler` classes.
- Tensura scale attributes verified: `Attributes.SCALE` (race size
  uses ADD_VALUE; we use ADD_MULTIPLIED_TOTAL), `JUMP_STRENGTH`,
  `STEP_HEIGHT` all exist in 1.21.1.
- TNO extras (`tno_tensura_extras`, currently disabled): All-Rounder
  can copy skills — worth checking whether it filters by SkillType
  before deciding if it can duplicate our EXTRA skills.
