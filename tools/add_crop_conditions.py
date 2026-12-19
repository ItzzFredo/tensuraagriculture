#!/usr/bin/env python3
"""Add tensuraagriculture:feature_enabled crop:<name> conditions to recipes.

- recipe/*.json (root): crafting recipes whose ingredients include
  mysticalagriculture:<crop>_essence for one of our crops get a
  crop:<crop> condition per distinct crop essence used.
- recipe/soul_extraction/*.json: result type tensuraagriculture:soul_<crop>
  maps 1:1 to the mob crop name.

Recipes that already have neoforge:conditions are left untouched.
Run from the repo root:  python tools/add_crop_conditions.py [--dry-run]
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RECIPE_DIR = ROOT / "src/main/resources/data/tensuraagriculture/recipe"

# Crop names registered in TensuraCrops (CropDef + MobCropDef).
CROPS = set()
for m in re.finditer(r'new (?:CropDef|MobCropDef)\("([a-z_]+)"',
                     (ROOT / "src/main/java/com/example/tensuraagriculture/TensuraCrops.java")
                     .read_text(encoding="utf-8")):
    CROPS.add(m.group(1))

COND = {"type": "tensuraagriculture:feature_enabled"}
DRY = "--dry-run" in sys.argv


def essence_crops(recipe: dict) -> set:
    """Crop names whose <crop>_essence items appear as ingredients."""
    found = set()
    key = recipe.get("key", {})
    for entry in key.values():
        item = entry.get("item", "") if isinstance(entry, dict) else ""
        if item.startswith("mysticalagriculture:") and item.endswith("_essence"):
            name = item[len("mysticalagriculture:"):-len("_essence")]
            if name in CROPS:
                found.add(name)
    return found


def add_conditions(path: Path, crops: list[str]) -> bool:
    data = json.loads(path.read_text(encoding="utf-8"))
    if "neoforge:conditions" in data:
        return False
    data["neoforge:conditions"] = [
        {**COND, "feature": f"crop:{c}"} for c in crops
    ]
    if not DRY:
        path.write_text(json.dumps(data, indent=1) + "\n", encoding="utf-8")
    return True


def main():
    changed, skipped_existing, skipped_no_crop = [], [], []

    for path in sorted(RECIPE_DIR.glob("*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        if "neoforge:conditions" in data:
            skipped_existing.append(path.name)
            continue
        crops = sorted(essence_crops(data))
        if not crops:
            skipped_no_crop.append(path.name)
            continue
        if add_conditions(path, crops):
            changed.append((path.name, crops))

    soul_dir = RECIPE_DIR / "soul_extraction"
    for path in sorted(soul_dir.glob("*.json")):
        data = json.loads(path.read_text(encoding="utf-8"))
        soul = data.get("result", {}).get("type", "")
        crop = soul.removeprefix("tensuraagriculture:soul_")
        if "neoforge:conditions" in data:
            skipped_existing.append(f"soul_extraction/{path.name}")
            continue
        if crop not in CROPS:
            skipped_no_crop.append(f"soul_extraction/{path.name}")
            continue
        if add_conditions(path, [crop]):
            changed.append((f"soul_extraction/{path.name}", [crop]))

    for name, crops in changed:
        print(f"+ {name}: {', '.join('crop:' + c for c in crops)}")
    print(f"\n{len(changed)} recipes updated, "
          f"{len(skipped_existing)} already conditioned, "
          f"{len(skipped_no_crop)} skipped (no crop essence / unknown crop)")
    if skipped_no_crop:
        print("skipped:", ", ".join(skipped_no_crop))


if __name__ == "__main__":
    main()
