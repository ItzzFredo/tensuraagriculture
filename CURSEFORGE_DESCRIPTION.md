# Tensura Agriculture

**Tensura: Reincarnated × Mystical Agriculture** — a bridge mod that turns farming into Tensura progression. Grow essences from real Tensura materials, brew potions that grant skills and spirits, permanently upgrade your stats, sense ores through walls, and craft paxels that evolve into endgame gear.

---

## ✨ Features

### 🌾 Tensura Crops (33 total)

Grow essences for the full Tensura material ladder. Seeds are crafted from the **actual Tensura items** (4 per seed) and essences craft back into them — a real resource loop, not creative-only items.

**Tensura Metals** — Magic Ore, Low/High/Pure Magisteel, Mithril, Orichalcum, Adamantite, Hihi'Irokane

**Materials & Essences** — Slime Core, Low/Medium/High Magic Crystals, all five Elemental Shards (Earth, Fire, Water, Wind, Space), Monster Leathers (D/C/B/A/Special-A), Beast Horn, Copper Shell, Marionette Heart, Dragon Knuckle, Elemental Essence, Moonlight, Ruhk, Zane's Blood

**Mob Essences (22)** — Grow essence from slain Tensura monsters: Giant Ant, Insectar, Black Spider, Evil Centipede, Giant Bat, Tempest Serpent, Knight Spider, Unicorn, Hell Moth, Armorsaurus, Blade Tiger, Sissie, Spear Toro, One-Eyed Owl, Dragon Peacock, Lizardman, Pegacorn, Basilisk, Charybdis, Orc, Daemon, and more.

Every crop can be **toggled, re-tiered, or re-materialed** in the config — pack makers can fully rebalance the mod.

### 🧪 Life Bottles — permanent stat upgrades

- Craft a **Hihi'Irokane Bottle**, then right-click it to fill: it **permanently sacrifices 1,000,000 of your max EP**
- Drink the filled bottle to brew **Life Seeds** at the altar
- Drink **EP / Magicule / Aura Bottles** to **permanently increase** the matching stat by 10% (configurable)

The loop: raise max EP with bottles → spend 1M max EP filling the Hihi'Irokane bottle → Life Seeds → more stat bottles. A genuine EP sink that converts surplus stats into permanent power.

### ⚗️ Skill Potions — 10 types

Brew **Skill Essence** with a catalyst into potions that grant **one random skill** from their pool. Uniform rolls, configurable catalysts, per-category blacklists, weighted skill distribution, and duplicate handling (`refund` or `levelup`).

- **Resistance** — all resistance skills (Nullifications weighted down by default)
- **Intrinsic** — race/growth intrinsic skills
- **Common** — common skills
- **Extra** — extra skills
- **Unique** — unique skills
- **Ultimate** — ultimate skills
- **Magic** — Aspectual, Summoning & Misc magic
- **Battlewill** — Battlewill arts
- **Spiritual** — random elemental **spirit contract** (rank-weighted, grants its magic + manipulation)
- **Mastery** — +25% mastery to an unmastered skill — or learns a new one if all are mastered

Works with skills added by **other Tensura-based mods** automatically, and plain ManasCore skills via a config assignment table.

### ⛏️ Paxels — evolving tools

Craftable pickaxe/axe/shovel combos in six vanilla materials and eight Tensura metals. With **Gear Evolution** (+ Mystical Agradditions for metal tiers) they earn EP from mining and kills, evolving automatically from Wooden to Hihi'Irokane.

### 🧭 Ore Sense — Tensura ability

Mine **1,000 ores** to unlock **Ore Sense**, which appears as a learnable skill in Tensura's Extra Skills list. Once learned:

- Select which discovered ores to track via a GUI
- Matching ores **glow through walls** within a mastery-scaled radius
- **Search pulse** for active scans, **permanent toggle** at max mastery
- Rarity-weighted mastery gains — rarer ores level it faster

---

## ⚙️ Configuration

Everything lives in `config/tensuraagriculture-common.toml` (in-game `/tensuraagriculture` command also available):

- **`crops.*`** — per-crop `enabled`, `tier`, `material` (33 crops)
- **`ore_sense.*`** — pulse duration/cooldown, base & max radius, pick limits, magicule costs, mastery scan tuning, ores-to-learn
- **`life_bottles.*`** — EP fill cost, stat boost multiplier
- **`skill_potions.*`** — duplicate mode, mastery percent, per-potion catalysts, per-category blacklists, skill weights, spirit rank weights, foreign skill assignments

**⚠️ Life and Skill crops are disabled by default** — enable them in the config to use those features.

## 🔗 Dependencies

- **Required:** Tensura: Reincarnated, Mystical Agriculture
- **Optional:** Mystical Agradditions, Gear Evolution (required for paxels), FTB mods (tested alongside)

## 📝 Notes

- NeoForge **1.21.1**
- Skill potions use Tensura's own skill system — no skill logic is duplicated
- Spirits granted by the Spiritual potion are identical to altar-contract spirits, including their magic and manipulation skills
- Licensed under MIT
