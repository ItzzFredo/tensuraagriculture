# WIP — Textures Needed

Boss-mod crops (tensura_neb) + skill icons: **Undertow**, **Ore Sense**
(redesign) and **Da Vinci, Lord of Polymathy**. Drop finished
files into `texture_reference/finished/` mirroring the target
paths, or directly into `src/main/resources/` — then rebuild, no code
changes needed (`customTextures=true` is already set on all three crops).

References live in `texture_reference/wip/references/`:

- `references/tensura_neb/` — actual entity skins + item icons pulled
  from `tensura_neb-neoforge-2.0.0.3.jar`. Entity skins are large PNGs;
  crop textures are 16×16, so steal the **palette and motif**, not the
  resolution.
- `references/ours/` — finished crop triples from crops that already
  have final art (`daemon`, `charybdis`, `moonlight`, `ruhk`) plus
  `prodigy_skill_icon.png` (finished skill-icon style reference) and
  `ore_sense_current.png` (the icon being redesigned). All are
  Magicium/high-tier — match this style.
- `references/others/` — the author's own reference art:
  `rimuruslime.png` (1200×1200 slime render) and
  `mysticalflower.png` (256×256 Mystical Agriculture-style bloom).
  Use these as the literal subjects for the mod icon / rimuru seed —
  match their colors and shapes directly.

## Crop textures (3 files per crop)

Each crop needs **3 files**, all **16×16 PNG (RGBA)**:

| Crop | Flower (crop block bloom) | Essence (crafted material icon) | Seeds (seed item) |
|---|---|---|---|
| `carrion` | `block/flower/carrion_flower.png` | `item/essence/carrion_essence.png` | `item/seeds/carrion_seeds.png` |
| `luminous_valentine` | `block/flower/luminous_valentine_flower.png` | `item/essence/luminous_valentine_essence.png` | `item/seeds/luminous_valentine_seeds.png` |
| `rimuru_tempest` | `block/flower/rimuru_tempest_flower.png` | `item/essence/rimuru_tempest_essence.png` | `item/seeds/rimuru_tempest_seeds.png` |

Target root: `src/main/resources/assets/tensuraagriculture/textures/`

Motif suggestions per boss:

- **Carrion** (Royal Beast — lion/tiger/elephant fusion): golden mane,
  tusks, royal purple accents. `carrion.png` + `carrion_royal_beast.png`
  skins; `white_tiger_azure_dragon_halberd.png` is his weapon — essence
  could echo the halberd head or a mane/fang motif.
- **Luminous Valentine** (Demon Lord, "Queen of Nightmares"): dark
  crimson/violet, roses, seductive-but-terrifying. `luminous_valentine.png`
  skin; `night_rose.png` is her signature item — the flower and/or
  essence could literally be a dark rose.
- **Rimuru Tempest** (Rimuru vs Ogre fight): slime-blue/green, horned
  ogre silhouette fused with Rimuru's calm-blue slime. `rimuru_ogre_fight.png`
  skin; essence could be a slime-core chunk with an ogre-horn twist.

Essence icons depict the *crafted material* (see `references/ours/`),
not a generic gem. Flower = the bloom on the crop block; seeds = the
seed item icon.

## Undertow skill icon

| File | Size | Target |
|---|---|---|
| `undertow.png` | **32×32** | `src/main/resources/assets/tensura/textures/skill/extra/undertow.png` |

Note the **tensura** namespace — skill icons resolve there, not under
`tensuraagriculture`. Currently a placeholder copy of `ore_sense.png`.

Theme: constant magicule + aura regeneration while toggled on
(water/current/undertow). Ideas:

- **Undertow spiral** — teal/blue whirlpool or downward current spiral,
  maybe a subtle upward counter-current (regen = constant flow)
- **Twin streams** — two intertwined currents in magicule-gold and
  aura-blue merging into one flow
- **Wave + down arrow** — stylized wave curling into a downward pull
- **Kelp/root motif** — roots drawing nourishment upward (regen
  metaphor), deep sea greens
- **Bubbles rising** — a cluster of rising bubbles over dark water,
  suggesting continuous replenishment

Style: match `ore_sense.png` (32×32, centered subject, dark outline,
readable scaled to 16×16 in the skill list). Palette cues from the boss
skins in `references/tensura_neb/` (Valentine = pink/dark, Carrion =
gold/brown, Rimuru = slime blue-green).

## Ore Sense skill icon (redesign)

| File | Size | Target |
|---|---|---|
| `ore_sense.png` | **32×32** | `src/main/resources/assets/tensura/textures/skill/extra/ore_sense.png` |

Same **tensura** namespace rule as Undertow — skill icons resolve
there. Current version is in `references/ours/ore_sense_current.png`
for comparison; the redesign should read *better* at a glance.

Theme: x-ray "sixth sense" for ores — every ore you've ever mined is
recorded and glows through walls when tracked. Ideas:

- **Eye + ore gem** — an eye whose pupil is a faceted ore gem (gold/
  teal), maybe with a faint radar/sonar ring around it
- **Pickaxe silhouette in a scanning cone** — cone of light revealing
  gem-colored ore dots inside
- **Radar/sonar dish** — sweeping arc over a field of small ore
  specks, one highlighted
- **Crystal cluster seen through rock** — dark stone block with
  glowing ore veins showing through (literal x-ray)
- **Compass-needle over gem** — a sense/divination motif pointing at
  a hidden ore

Style notes: it sits next to Undertow in the Extra Skills list — keep
the same visual language (centered subject, dark outline, bold simple
shapes). Cool mineral palette (stone grey, ore gold/teal) contrasts
nicely with Undertow's water blues.

## Da Vinci, Lord of Polymathy skill icon

| File | Size | Target |
|---|---|---|
| `da_vinci.png` | **32×32** | `src/main/resources/assets/tensuraagriculture/textures/skill/ultimate/da_vinci.png` |

This one lives in **our** namespace (`tensuraagriculture`) — the skill
overrides `getSkillIcon()` to point here. Currently a placeholder copy
of `prodigy.png`; see `references/ours/prodigy_skill_icon.png` for the
house style of skill icons (they should feel like siblings).

Theme: the ultimate skill — a Renaissance polymath who has mastered
every discipline. It must read as *apex-tier*, grander than Prodigy's
book/gear motif. Ideas:

- **Vitruvian Man + gear** — Da Vinci's iconic proportional figure
  inside a gear or circle of symbols (anatomy + invention in one)
- **Palette + open book + gear** — the three disciplines (art,
  science, craft) fused into one emblem
- **Monochrome + gold** — a classical marble-white/gold Renaissance
  palette; laurel wreath around a central symbol
- **Many-armed sketch** — a figure with multiple arms each holding a
  different tool (sword, staff, brush, gear) — literal polymathy
- **Compass/astrolabe eye** — divine-proportion geometry (golden
  spiral or vesica piscis) around a calm eye/face

Style notes: ultimate = the flashiest icon in the list. Gold/white/
deep crimson Renaissance palette; more detail is OK at 32×32 since
it's the capstone, but keep the silhouette readable. Prodigy's icon
is the style anchor — same line weight and centering.

## Mod icon (also doubles as the rimuru seed)

| File | Size | Target |
|---|---|---|
| `logo.png` | **256×256** PNG | `src/main/resources/logo.png` |

Scene (per author): **a slime sitting on a grass field, sun and
clouds in the background — using the slime from
`references/others/rimuruslime.png` and the flower from
`references/others/mysticalflower.png`** (e.g. the flower blooming in
the grass beside the slime). Bright, cheerful farm/pastoral mood —
this is the mod's face in the mod list and launcher.

The same composition should also work downscaled for the rimuru
boss-crop seed icon — `item/seeds/rimuru_tempest_seeds.png` (16×16,
see the crop table above). Crop the slime+flower tightly for the
seed version so it reads at 16×16.

## Excluded (for reference only)

`veldora.png` is included in references but Veldora Tempest has **no
crop** (non-living entity, excluded by decision). Leon Cromwell and
Milim Nava mods are unfinished — no crops planned yet; their entity
textures aren't in this jar set.
