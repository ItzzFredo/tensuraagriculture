# WIP — Plant Race Stage Icons Needed

All five plant-race stage icons are **the same placeholder image**
(a copied seed icon). They show in the race selection / evolution UI —
ManasCore resolves them automatically as
`tensuraagriculture:textures/icons/races/<stage>.png`, so dropping in
finished PNGs needs **no code changes**.

Drop finished files into `texture_reference/finished/` mirroring the
target paths, or directly into `src/main/resources/` — then rebuild.

## Files needed (all 16×16 PNG, RGBA)

Target root:
`src/main/resources/assets/tensuraagriculture/textures/icons/races/`

| File | Stage | Fantasy |
|---|---|---|
| `sproutling.png` | Sproutling (stage 1) | newborn seedling, frail |
| `saplingkin.png` | Saplingkin (stage 2) | young plant-person, bark skin |
| `treant.png` | Treant (stage 3) | walking tree, sturdy |
| `elder_treant.png` | Elder Treant (stage 4) | ancient treant, crowned |
| `yggdrasilian.png` | Yggdrasilian (stage 5) | world tree, apex |

## Design direction

The five should read as **one evolving bloodline** — same silhouette
family, increasing mass/detail/presence top to bottom:

- **Sproutling** — a tiny sprout with two leaves, maybe a dew drop.
  Small and low on the canvas; "fragile starter" energy.
- **Saplingkin** — a sapling with a hint of a face/arms (it's a
  sapling-*kin*), still slim, brighter spring greens.
- **Treant** — a proper treant: thick trunk body, branch arms, mossy
  beard of leaves. First stage that reads as a "person".
- **Elder Treant** — same treant motif but heavier: wider trunk,
  bark plates like armor, maybe a crown of autumn/gold leaves or a
  faint glowing ring. Should feel "ancient and dangerous".
- **Yggdrasilian** — the world tree: massive trunk, roots spreading
  below, full canopy above, perhaps a glowing world/seven-point star
  motif or star-speckled night canopy. The apex — most detail allowed,
  but silhouette must still read at 16×16.

Palette progression suggestion: pale spring green → leaf green →
forest green → deep bark brown + gold → midnight blue/green canopy
with gold accents (matching World Tree's Light's radiant theme).

Style: match the skill icons — centered subject, dark outline, bold
simple shapes, no text, readable at 16×16 (these are shown small in
menus). They are **icons, not sprites** — a character bust or emblem
reads better than a full scene.

## Reference

- `src/main/resources/assets/tensuraagriculture/textures/skill/intrinsic/plant_*.png`
  — finished plant skill icons; the Yggdrasilian one (World Root /
  One and Only) already has a lone-tree motif — the race icon should
  echo but not copy it (icon = the *person*, skill = the *power*).
- `texture_reference/finished/assets/tensuraagriculture/textures/item/seeds/rimuru_tempest_seeds.png`
  — note this seed icon currently shares the same placeholder image
  as these race icons; it is marked finished so leave it alone, but
  be aware the "placeholder" look is what a generic plant sprite
  looks like in this set.
