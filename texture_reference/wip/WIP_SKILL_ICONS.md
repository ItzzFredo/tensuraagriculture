# WIP — Plant Skill Icons Needed

Four plant-race skill icons are still **placeholder copies** of sibling
icons. Boss-crop textures, Undertow, Ore Sense, Da Vinci and the logo
are already finished — see `texture_reference/finished/`.

Drop finished files into `texture_reference/finished/` mirroring the
target paths, or directly into `src/main/resources/` — then rebuild,
no code changes needed.

## Style references (already in the repo)

- `src/main/resources/assets/tensuraagriculture/textures/skill/intrinsic/`
  — the finished plant icons: `plant_verdant_touch.png` (growth ticks),
  `plant_world_root.png` (root domain), `plant_world_tree_light.png`
  (radiant canopy), `plant_one_and_only.png` (lone great tree). All are
  **32×32**, centered subject, dark outline, readable at 16×16.
- `src/main/resources/assets/tensuraagriculture/textures/skill/unique/prodigy.png`
  and `texture_reference/finished/assets/tensuraagriculture/textures/skill/ultimate/da_vinci.png`
  — house style anchors for skill icons generally.

## Icons needed (all 32×32 PNG, RGBA)

All targets are under
`src/main/resources/assets/tensuraagriculture/textures/skill/intrinsic/`
— note this is the **tensuraagriculture** namespace (unlike the Extra
skills, which live under `tensura/textures/skill/extra/`).

| File | Currently | Skill (stage) |
|---|---|---|
| `plant_photosynthesis.png` | copy of `plant_world_tree_light.png` | Photosynthesis (Sproutling→Bloom) |
| `plant_bark_skin.png` | copy of `plant_one_and_only.png` | Bark Skin (mid stages) |
| `plant_deep_roots.png` | copy of `plant_world_root.png` | Deep Roots (mid stages) |
| `plant_size.png` | copy of `plant_verdant_touch.png` | Plant Size (Elder Treant+, newest) |

### Photosynthesis

Theme: living off sunlight — HP/MP/aura regen in daylight, doubled
under open sky. Ideas:

- **Sun disc + leaf** — a bold sun with a single green leaf across it,
  light rays spilling outward
- **Leaf with sunburst veins** — leaf whose veins glow like sun rays
- **Sprout under a sun** — small sprout with a radiant sun half-buried
  behind it
- **Sunflower head** — simplified bloom tracking the sun

Palette: warm gold/yellow sun against deep leaf green; this is the
"light" counterpart to World Tree's Light (which should read grander,
canopy-scale).

### Bark Skin

Theme: damage reduction — skin hardens into bark/wood armor. Ideas:

- **Oak cross-section shield** — a round shield of layered tree rings
  with bark texture on the rim
- **Bark plate** — a curved bark slab with a faint wood-grain highlight,
  like armor plating grown on
- **Trunk knot + crack** — a tree-trunk knot sealed in bark, suggesting
  hardened hide
- **Shield of woven branches** — interlocking twigs forming a buckler

Palette: bark browns, mossy green accents, pale sap highlights. Should
read "armor", not "tree".

### Deep Roots

Theme: earth damage reduction + regen while standing on soil — roots
grip the ground and draw nourishment upward. Ideas:

- **Root cross-section in soil** — a cutaway of dirt with thick roots
  spreading downward, one glowing tip
- **Hand of roots** — a root cluster gripping a stone, earth tones
- **Taproot with drops** — a central taproot with dew/nutrient drops
  rising along it
- **Roots through cracked stone** — roots bursting through rock,
  emphasizing "untouchable below"

Palette: soil browns, deep umber, pale root-cream tips, maybe faint
glow where roots drink. Must differ from `plant_world_root.png` — that
one is the Yggdrasilian *domain* (wide reach); this one is personal
defense, so keep it compact and grounded.

### Plant Size

Theme: active resize skill — the player grows or shrinks on demand.
Ideas:

- **Seedling ↔ treetop** — a vertical split: tiny sprout on the left,
  full canopy on the right (or top/bottom), with a subtle double-arrow
- **Measuring vine** — a vine wrapped around a vertical ruler/arrow
  markers at small and large heights
- **Stretching plant** — one stem drawn tall with a small ghost-image
  of itself at the bottom
- **Two arrows around a sprout** — up/down chevrons flanking a central
  seedling, resize metaphor

Palette: fresh spring greens with a gold accent for the "active" feel;
it's an *active* skill (hold + scroll), so something directional or
adjustable should show — the other plant icons are passive auras.

Style notes for all four: keep them siblings of the finished plant
icons — same canvas use, centered subject, dark outline, bold simple
shapes, no text. They should be distinguishable at 16×16 in the skill
list, where Photosynthesis/Bark Skin/Deep Roots appear together on
lower stages.
