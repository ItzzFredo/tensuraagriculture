# Texture reference

Staging area for pixel art. Two folders:

- **`finished/`** — completed art waiting to be integrated into
  `src/main/resources/assets/`. Drop finished files here first, then they
  get copied to their real paths in the jar.
- **`wip/`** — work in progress. `wip/WIP_TEXTURES.md` lists every texture
  still needed, its exact target path, and the reference images to paint
  from (`wip/references/`).

Everything is **16×16 PNG (RGBA)** for crop/item/block textures and
**32×32 PNG** for skill icons, unless noted otherwise.

## Currently needed

| What | Files | Spec |
|---|---|---|
| Boss crops (tensura_neb) | `carrion`, `luminous_valentine`, `rimuru_tempest` — flower + essence + seeds each (9 files) | `wip/WIP_TEXTURES.md` |
| Undertow skill icon | `undertow.png` (1 file, 32×32) | ideas below + `wip/WIP_TEXTURES.md` |

## Undertow skill icon — ideas

Target: `src/main/resources/assets/tensura/textures/skill/extra/undertow.png`
(**32×32**, Tensura namespace — the skill icon resolver looks there).
Currently a placeholder copy of `ore_sense.png`.

The skill is a toggle that grants constant magicule + aura regeneration,
mastery-scaled. Water/current theme fits the name. Ideas:

- **Undertow spiral** — a teal/blue whirlpool or downward current spiral,
  maybe with a subtle upward counter-current (regen = constant flow)
- **Twin streams** — two intertwined currents in magicule-gold and
  aura-blue merging into one flow
- **Wave + down arrow** — a stylized wave curling into a downward pull
- **Kelp/root motif** — roots drawing nourishment upward (regen metaphor),
  in deep sea greens
- **Bubbles rising** — a cluster of rising bubbles over dark water,
  suggesting continuous replenishment

Match the style of `ore_sense.png` / `tensura:textures/skill/extra/*` —
centered subject, dark outline, readable at 16×16 scaled down in the
skill list. References: the boss entity skins in
`wip/references/tensura_neb/` for palette cues (Valentine = pink/dark,
Carrion = gold/brown, Rimuru = slime blue-green).
