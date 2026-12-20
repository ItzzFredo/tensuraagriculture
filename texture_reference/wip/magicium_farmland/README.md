# Magicium Farmland — texture request

Magicium Farmland has its own model now (it no longer borrows MA's orange
`infused_farmland` look). It needs **two 16×16 PNGs** — the top face of the
block in its dry and moist states. The sides use vanilla dirt automatically.

## Files to paint

| Template (paint over this) | Final destination |
|---|---|
| `magicium_farmland_dry_TEMPLATE.png` | `src/main/resources/assets/tensuraagriculture/textures/block/magicium_farmland.png` |
| `magicium_farmland_moist_TEMPLATE.png` | `src/main/resources/assets/tensuraagriculture/textures/block/magicium_farmland_moist.png` |

The templates are vanilla farmland textures — same UV layout as the model
expects (top face fills the whole 16×16). Just recolor/redesign over them.

## Notes

- The top face is **biome-tinted** like vanilla farmland (the model keeps
  `tintindex`). If your design shouldn't shift color per biome, say so and
  the tint can be stripped.
- Moist version = the look when the block is hydrated (moisture level 7),
  usually a slightly darker/richer variant of the dry one — same as vanilla.

Send the finished PNGs back (or drop them at the paths above) and I'll wire
them in and rebuild the jar.
