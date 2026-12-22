# WIP — Textures Needed

Remaining placeholder art for the plant race: **8 skill icons** and
**5 race stage icons**. Everything else (boss crops, Undertow, Ore
Sense, Da Vinci, logo, all item/block textures) is finished — see
`texture_reference/finished/`.

Drop finished files into `texture_reference/finished/` mirroring the
target paths, or directly into `src/main/resources/` — then rebuild,
no code changes needed.

## References

`references/skill_icons/` — finished skill icons to match for style
(all 32×32 unless noted):

- `plant_verdant_touch.png`, `plant_world_root.png`,
  `plant_world_tree_light.png`, `plant_one_and_only.png` — the plant
  skill set; the four icons below should feel like siblings of these
- `prodigy.png` — Unique skill style anchor
- `da_vinci.png` — Ultimate skill style anchor (apex-tier flashiness)
- `undertow.png`, `ore_sense.png` — Extra skills (tensura namespace)
- `../logo.png` — mod logo, pastoral slime-and-flower mood

There are **no race-icon references** — Tensura ships none and our
five are placeholders. Match the skill-icon style (centered subject,
dark outline, bold simple shapes) and read `docs/PLANT_RACE.txt` for
each stage's fantasy.

---

## Plant skill icons (8 × 32×32 PNG, RGBA)

Target root:
`src/main/resources/assets/tensuraagriculture/textures/skill/intrinsic/`
(**tensuraagriculture** namespace — unlike the Extra skills, which
live under `tensura/`).

| File | Status | Skill |
|---|---|---|
| `plant_photosynthesis.png` | placeholder | Photosynthesis — sunlight regen (early) |
| `plant_bark_skin.png` | placeholder | Bark Skin — physical damage reduction |
| `plant_deep_roots.png` | placeholder | Deep Roots — stillness on soil = DR + regen |
| `plant_verdant_touch.png` | **existing** | Verdant Touch — nearby crops grow fast |
| `plant_size.png` | placeholder | Plant Size — active resize (Elder Treant+) |
| `plant_world_tree_light.png` | **existing** | World Tree's Light — regen anywhere, 2× in sun |
| `plant_world_root.png` | **existing** | World Root — 32-block domain, mass DR |
| `plant_one_and_only.png` | **existing** | One and Only — immunities + revival (Yggdrasilian) |

The four "existing" icons work but were drawn early — **optional
refresh**: if the art pass does the whole set, redo them so all eight
share one style. Required regardless: the four placeholders.

### Themes per skill

- **Photosynthesis** — living off sunlight: sun disc + leaf, leaf with
  sunburst veins, sprout under a sun, or sunflower head. Warm gold +
  deep green. The humble counterpart to World Tree's Light.
- **Bark Skin** — damage reduction as bark armor: oak cross-section
  shield, bark-plated hide, sealed trunk knot, woven-twig buckler.
  Bark browns + moss; must read "armor", not "tree".
- **Deep Roots** — personal defense rooted in soil: root cross-section
  in dirt, root hand gripping stone, taproot with rising dew, roots
  through cracked rock. Soil browns + pale root tips. Keep compact —
  World Root is the *domain* version; this is the personal one.
- **Verdant Touch** (existing) — crops burst into growth: a crop row
  with one plant mid-surge, dew/sparkle accents. (Refresh only.)
- **Plant Size** — the only *active* skill: resize on demand. Sprout
  ↔ treetop with arrows, vine-wrapped ruler, stretching stem, or
  up/down chevrons flanking a seedling. Fresh greens + gold "active"
  accent; should feel adjustable/directional.
- **World Tree's Light** (existing) — the apex regen: radiant canopy,
  sun-disc crown, light shafts through leaves. Gold/white radiance;
  grandest of the set.
- **World Root** (existing) — the domain: wide root network under a
  lone great tree, concentric root rings, domain boundary glow.
  Deep umber + faint glow.
- **One and Only** (existing) — solitary apex: a single mighty tree
  alone on a hill, one star or crown motif, "only one" emphasis.
  Midnight blue/green + gold.

Style notes: siblings of the finished set — centered subject, dark
outline, bold simple shapes readable at 16×16, no text. Lower-stage
icons (Photosynthesis/Bark Skin/Deep Roots) appear side by side in
the skill list, so keep their silhouettes distinct.

---

## Plant race stage icons (5 × 16×16 PNG, RGBA)

Target root:
`src/main/resources/assets/tensuraagriculture/textures/icons/races/`

All five currently share **one identical placeholder image**. They
appear in race selection / evolution UI.

| File | Stage | Fantasy |
|---|---|---|
| `sproutling.png` | stage 1 | newborn seedling, frail |
| `saplingkin.png` | stage 2 | young plant-person, bark skin |
| `treant.png` | stage 3 | walking tree, sturdy |
| `elder_treant.png` | stage 4 | ancient treant, crowned |
| `yggdrasilian.png` | stage 5 | world tree, apex |

Design direction — **one evolving bloodline**: same silhouette family,
increasing mass/detail/presence:

- **Sproutling** — tiny sprout, two leaves, maybe a dew drop. Small
  and low on canvas; fragile-starter energy.
- **Saplingkin** — sapling with a hint of face/arms, slim, bright
  spring greens.
- **Treant** — proper treant: thick trunk body, branch arms, mossy
  leaf-beard. First stage that reads as a "person".
- **Elder Treant** — heavier: wider trunk, bark-plate armor, crown of
  gold/autumn leaves or faint glowing ring. Ancient and dangerous.
- **Yggdrasilian** — world tree: massive trunk, roots below, full
  canopy above, star-speckled night canopy or seven-point motif.
  Most detail allowed; silhouette must still read at 16×16.

Palette progression: pale spring green → leaf green → forest green →
bark brown + gold → midnight blue/green + gold.

Style: match the skill icons — centered subject, dark outline, bold
simple shapes, no text. These are **menu icons** (character bust or
emblem), not sprites — a bust reads better than a full scene.
