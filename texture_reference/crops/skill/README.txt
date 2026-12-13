SKILL CROP — texture checklist
==============================

Drop finished PNGs here, then tell me and I'll wire them into
src/main/resources/assets/tensuraagriculture/textures/...

FILES NEEDED
------------

Crop set (same layout as every other crop):

  skill_flower.png    32x32   -> assets/.../textures/block/flower/skill_flower.png
  skill_seeds.png     16x16   -> assets/.../textures/item/seeds/skill_seeds.png
  skill_essence.png   16x16   -> assets/.../textures/item/essence/skill_essence.png

Potion icons — one 16x16 bottle per type, colour-coded to match the
in-game skill categories. Currently placeholders (Tensura potion sprites):

  skill_resistance_potion.png   Resistance   (red-ish?)
  skill_intrinsic_potion.png    Intrinsic    (race/innate skills)
  skill_common_potion.png       Common       (utility skills)
  skill_extra_potion.png        Extra        (elemental manipulation)
  skill_unique_potion.png       Unique       (character-specific skills)
  skill_ultimate_potion.png     Ultimate     (ultimate-tier skills)
  skill_spiritual_potion.png    Spiritual    (contracts elemental spirits)
  skill_mastery_potion.png      Mastery      (grants skill mastery)
  skill_magic_potion.png        Magic        (random Aspectual/Summoning/Misc spell)
  skill_battlewill_potion.png   Battlewill   (random Battlewill art)

  -> assets/.../textures/item/<name>.png  (name must match exactly,
     e.g. skill_resistance_potion.png feeds models/item/resistance_potion.json)

DESIGN NOTES
------------
- All 8 potions share ONE bottle shape; differentiate by liquid/glow colour.
- Suggested colour coding (match Tensura's skill-type chat colours):
    Resistance = red, Intrinsic = gold/yellow, Common = white/gray,
    Extra = green, Unique = purple, Ultimate = dark/red-black,
    Spiritual = blue/cyan (elemental), Mastery = orange or rainbow.
- Keep potion icons readable at 16x16 — bold colour, minimal detail.
