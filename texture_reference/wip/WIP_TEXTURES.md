# WIP — Textures Needed

**4 plant skill icons remaining.** Everything else is done and wired
into `src/` — see `texture_reference/finished/` for completed art.

Drop finished files into `texture_reference/finished/` (flat filenames
are fine), or directly into `src/main/resources/` — then rebuild, no
code changes needed.

## References

`references/skill_icons/` — finished skill icons to match for style
(all 32×32):

- `plant_photosynthesis.png`, `plant_bark_skin.png`,
  `plant_deep_roots.png`, `plant_size.png` — **the current plant set**;
  the four icons below must match THESE
- `plant_verdant_touch.png`, `plant_world_root.png`,
  `plant_world_tree_light.png`, `plant_one_and_only.png` — the old
  icons being replaced (comparison only)
- `prodigy.png` — Unique skill style anchor
- `da_vinci.png` — Ultimate skill style anchor (apex-tier flashiness)
- `undertow.png`, `ore_sense.png` — Extra skills
- `../logo.png` — mod logo

`references/race_icons/` — the finished 16×16 stage icons, for style
reference if the skill icons need to echo them.

---

## Plant skill icons needed (4 × 32×32 PNG, RGBA)

Target root:
`src/main/resources/assets/tensuraagriculture/textures/skill/intrinsic/`
(**tensuraagriculture** namespace — unlike the Extra skills, which
live under `tensura/`).

| File | Skill |
|---|---|
| `plant_verdant_touch.png` | Verdant Touch — nearby crops grow fast (Elder Treant+) |
| `plant_world_tree_light.png` | World Tree's Light — regen anywhere, 2× in sunlight (Yggdrasilian) |
| `plant_world_root.png` | World Root — 32-block domain, mass damage reduction (Yggdrasilian) |
| `plant_one_and_only.png` | One and Only — immunities + seed revival (Yggdrasilian) |

### Themes

- **Verdant Touch** — crops burst into growth: a crop row with one
  plant mid-surge, dew/sparkle accents, maybe a small sprout
  "reaching" toward the player. Fresh greens; active-ish energy but
  still a passive aura.
- **World Tree's Light** — the apex regen: radiant canopy, sun-disc
  crown, light shafts through leaves. Gold/white radiance — the
  grandest icon of the set.
- **World Root** — the domain: wide root network spreading under a
  lone great tree, concentric root rings, faint boundary glow. Deep
  umber + subtle glow.
- **One and Only** — solitary apex: a single mighty tree alone on a
  hill, one star or crown motif, "only one" emphasis. Midnight
  blue/green + gold.

Style notes: siblings of the new set — centered subject, dark outline,
bold simple shapes readable at 16×16, no text. The three Yggdrasilian
icons appear together in the skill list, so keep their silhouettes
distinct from each other and from Verdant Touch.
