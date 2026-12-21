# Magicium Farmland — texture request

Magicium Farmland has its own model now (it no longer borrows MA's orange
`infused_farmland` look). It needs **two 16×16 PNGs** — the top face of the
block in its dry and moist states. The sides use vanilla dirt automatically.

## Files delivered

| File | Purpose |
|---|---|
| `magicium_farmland.png` (finished-textures) | dry top → `textures/block/magicium_farmland.png` |
| `magicium_farmland_moist.png` | moist top → `textures/block/magicium_farmland_moist.png` |
| `magicium_farmland_side.png` | dry sides+particle → `textures/block/magicium_farmland_side.png` |
| `magicium_farmland_moist_side.png` | moist sides+particle → `textures/block/magicium_farmland_moist_side.png` |

All four are integrated. Models use the side textures for the four vertical
faces and break particles; vanilla dirt is no longer used anywhere.

## Notes

- ~~The top face is biome/tier-tinted~~ — RESOLVED: the model originally
  copied MA's `tintindex` faces, which made MA's tier-color handler tint
  the top gold (Magicium's tier color is `0xFFD700`) — that was the
  "orange" look. `tintindex` has been stripped; textures now render
  exactly as painted, like vanilla farmland.
- Moist version = the look when the block is hydrated (moisture level 7),
  usually a slightly darker/richer variant of the dry one — same as vanilla.

Send the finished PNGs back (or drop them at the paths above) and I'll wire
them in and rebuild the jar.
