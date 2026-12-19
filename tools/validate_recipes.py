#!/usr/bin/env python3
"""Validate tensuraagriculture recipe JSON files.

Checks (run from the repo root:  python tools/validate_recipes.py):

- duplicate (essence set, normalized shape) crafting recipes
- every registered crop has at least one recipe consuming its essence
- every essence-consuming recipe and soul-extraction file carries a
  crop: feature_enabled condition, except an explicit exemption list
- no recipe uses an essence from a higher tier than its result item
  (result tier = tier of the crop named by the recipe filename prefix,
  falling back to a single crop: condition)
- every mob crop has a soul-extraction route or is on the kill-only list

Crop names and tiers are scraped from TensuraCrops.java, so the script
stays in sync with the registry.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RECIPE_DIR = ROOT / "src/main/resources/data/tensuraagriculture/recipe"
CROPS_JAVA = ROOT / "src/main/java/com/example/tensuraagriculture/TensuraCrops.java"

TIER_VALUES = {
    "ELEMENTAL": 1, "ONE": 1, "TWO": 2, "THREE": 3, "FOUR": 4,
    "FIVE": 5, "MAGICIUM": 6,
}

# Recipes allowed to have no crop: condition.
CONDITION_EXEMPT = {
    "silver_ingot_from_essence",   # silver is Mystical Agriculture's crop
    "magicium_essence",            # core tier recipe
    "magicium_farmland",           # core tier block recipe
}

# Mob crops that intentionally have no soul-extraction recipe: their
# essence must come from killing the mob itself (or they are unfinished).
KILL_ONLY = {"pegacorn", "basilisk", "moonlight", "ruhk"}


def load_crops():
    """Return {crop_name: tier_value} for resource and mob crops."""
    src = CROPS_JAVA.read_text(encoding="utf-8")
    crops = {}
    for m in re.finditer(
            r'new (?:CropDef|MobCropDef)\("([a-z_]+)",\s*(MAGICIUM|CropTier\.([A-Z]+))',
            src):
        name, tier_tok, tier_const = m.groups()
        crops[name] = 6 if tier_tok == "MAGICIUM" else TIER_VALUES[tier_const]
    mob_crops = set(re.findall(r'new MobCropDef\("([a-z_]+)"', src))
    return crops, mob_crops


def essence_crops(recipe: dict, crops: dict) -> set:
    """Our crop names whose <crop>_essence appears as a key ingredient."""
    found = set()
    for entry in recipe.get("key", {}).values():
        if not isinstance(entry, dict):
            continue
        item = entry.get("item", "")
        if item.startswith("mysticalagriculture:") and item.endswith("_essence"):
            name = item[len("mysticalagriculture:"):-len("_essence")]
            if name in crops:
                found.add(name)
    return found


def crop_conditions(recipe: dict) -> set:
    out = set()
    for cond in recipe.get("neoforge:conditions", []):
        if cond.get("type") == "tensuraagriculture:feature_enabled":
            feature = cond.get("feature", "")
            if feature.startswith("crop:"):
                out.add(feature[len("crop:"):])
    return out


def normalized_pattern(recipe: dict):
    return tuple(row.rstrip() for row in recipe.get("pattern", []))


def owner_crop(stem: str, crops: dict, cond_crops: set):
    """Crop the recipe belongs to: filename prefix first, then conditions."""
    best = None
    for name in crops:
        if stem == name or stem.startswith(name + "_"):
            if best is None or len(name) > len(best):
                best = name
    if best:
        return best
    if len(cond_crops) == 1:
        return next(iter(cond_crops))
    return None


def main():
    crops, mob_crops = load_crops()
    failures = []
    warnings = []

    files = sorted(RECIPE_DIR.glob("*.json"))
    extraction = sorted((RECIPE_DIR / "soul_extraction").glob("*.json"))

    seen_keys = {}
    crops_with_recipe = set()
    extracted_soul_crops = set()

    for path in files + extraction:
        stem = path.stem
        try:
            recipe = json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as e:
            failures.append(f"{path.name}: invalid JSON: {e}")
            continue

        rtype = recipe.get("type", "")
        cond_crops = crop_conditions(recipe)

        # --- essence usage / per-crop coverage ---
        used = essence_crops(recipe, crops)
        # skill potions consume skill essence in code, not in JSON
        if rtype == "tensuraagriculture:skill_potion":
            used.add("skill")
        crops_with_recipe.update(used)

        # --- condition check ---
        # Required on essence-consuming recipes and soul-extraction files
        # (plan A3 scope). Paxels and other non-crop recipes are exempt.
        is_soul = rtype == "mysticalagriculture:soul_extraction"
        if (is_soul or used) and stem not in CONDITION_EXEMPT and not cond_crops:
            failures.append(f"{path.name}: no crop: condition")

        if is_soul:
            soul_type = recipe.get("result", {}).get("type", "")
            prefix = "tensuraagriculture:soul_"
            if soul_type.startswith(prefix):
                extracted_soul_crops.add(soul_type[len(prefix):])
            continue

        if not used:
            continue  # not an essence recipe (paxels, bottles base, etc.)

        # --- duplicate (essence set, shape) check ---
        if rtype.startswith("minecraft:crafting"):
            key = (frozenset(used), normalized_pattern(recipe))
            if key in seen_keys:
                failures.append(
                    f"{path.name}: duplicate essence-set+shape with {seen_keys[key]}")
            else:
                seen_keys[key] = path.name

            # --- tier-order check ---
            owner = owner_crop(stem, crops, cond_crops)
            if owner is None:
                warnings.append(f"{path.name}: cannot determine result crop; tier check skipped")
            else:
                cap = crops[owner]
                too_high = sorted(c for c in used if crops[c] > cap)
                if too_high:
                    failures.append(
                        f"{path.name}: uses higher-tier essence(s) "
                        f"{', '.join(too_high)} (tiers {[crops[c] for c in too_high]}) "
                        f"for {owner} result (tier {cap})")

    # --- every crop has an essence recipe ---
    for name in sorted(crops):
        if name not in crops_with_recipe:
            failures.append(f"crop '{name}': no recipe consumes its essence")

    # --- mob crops need a soul-extraction route or kill-only status ---
    for name in sorted(mob_crops):
        if name not in extracted_soul_crops and name not in KILL_ONLY:
            failures.append(
                f"mob crop '{name}': no soul_extraction recipe and not kill-only")

    for w in warnings:
        print(f"WARN  {w}")
    for f in failures:
        print(f"FAIL  {f}")
    print(f"\n{len(files)} recipes + {len(extraction)} soul-extraction files checked, "
          f"{len(crops)} crops, {len(mob_crops)} mob crops, "
          f"{len(failures)} failure(s), {len(warnings)} warning(s)")
    sys.exit(1 if failures else 0)


if __name__ == "__main__":
    main()
