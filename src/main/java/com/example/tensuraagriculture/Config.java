package com.example.tensuraagriculture;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.neoforged.neoforge.common.ModConfigSpec;

// Per-crop balancing settings. Each crop gets an "enabled" toggle, a growth
// tier (which also sets the seed recipe's essence cost) and the material item
// used in the seed crafting recipe.
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    /** Bump when crop defaults change in a way old configs must not keep. */
    private static final int CONFIG_SCHEMA_VERSION = 6;

    /**
     * Mob crops whose souls-per-jar default changed in schema v2
     * (spawn-rarity review: unicorn/hell_moth/sissie/spear_toro 12 -> 16).
     */
    private static final java.util.Set<String> SOULS_V2_CROPS =
            java.util.Set.of("unicorn", "hell_moth", "sissie", "spear_toro");

    /**
     * Mob crops whose souls-per-jar default changed in schema v3
     * (pegacorn 35 -> 12, basilisk 35 -> 24; no soul-extraction route).
     */
    private static final java.util.Set<String> SOULS_V3_CROPS =
            java.util.Set.of("pegacorn", "basilisk");

    /**
     * Mob crops whose souls-per-jar default changed in schema v4
     * (unicorn 16 -> 4, pegacorn 12 -> 4; 16 souls per seed total).
     */
    private static final java.util.Set<String> SOULS_V4_CROPS =
            java.util.Set.of("unicorn", "pegacorn");

    /**
     * Mob crops whose souls-per-jar default changed in schema v5
     * (aggressive global reduction ~60%: 8->3, 12->5, 16->6, 20->8,
     * 24->10, daemon 40->20; unicorn/pegacorn already at 4, untouched).
     */
    private static final java.util.Set<String> SOULS_V5_CROPS =
            java.util.Set.of("giant_ant", "insectar", "black_spider",
                    "evil_centipede", "giant_bat", "tempest_serpent",
                    "cattledeer", "knight_spider", "hell_moth",
                    "armorsaurus", "blade_tiger", "sissie", "spear_toro",
                    "one_eyed_owl", "dragon_peacock", "megalodon",
                    "lizardman", "basilisk", "orc", "daemon");

    /**
     * Mob crops whose souls-per-jar default changed in schema v6
     * (user-tuned rebalance: giant_ant/cattledeer 3->8, most T3/T4 down
     * to 3-4, megalodon 8->6, daemon 20->15; see SOUL_JAR_CAPACITY.txt).
     */
    private static final java.util.Set<String> SOULS_V6_CROPS =
            java.util.Set.of("giant_ant", "cattledeer", "knight_spider",
                    "unicorn", "hell_moth", "armorsaurus", "blade_tiger",
                    "sissie", "spear_toro", "one_eyed_owl", "dragon_peacock",
                    "megalodon", "lizardman", "pegacorn", "basilisk",
                    "orc", "daemon");

    /**
     * One-time migrations for the common config file, run before NeoForge
     * parses it:
     *  - growth_core -> growth_accelerator section/key rename.
     *  - schema version: when the stored version is older, every
     *    crops.*.tier is reset to the code default (enabled, material,
     *    souls etc. are kept). This also carries the Magicium 6 -> 7 move.
     */
    public static void migrateLegacyConfig() {
        try {
            java.nio.file.Path file = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get()
                    .resolve("tensuraagriculture-common.toml");
            if (!java.nio.file.Files.exists(file)) {
                return;
            }
            String text = java.nio.file.Files.readString(file);
            String migrated = text
                    .replace("[growth_core]", "[growth_accelerator]")
                    .replace("growth_core_enabled", "growth_accelerator_enabled")
                    .replace("vertical_range", "range");

            int stored = storedSchemaVersion(migrated);
            if (stored < 1 && looksLikeRecentBuild(migrated)) {
                // schema_version was stripped by NeoForge on builds that
                // predate it being defined in the spec, so files written
                // by recent builds read as v0 and would get one final
                // unwanted reset of crop tiers and mob souls. Stamp the
                // version and skip the resets entirely.
                migrated = setSchemaVersion(migrated, CONFIG_SCHEMA_VERSION);
                TensuraAgriculture.LOGGER.info(
                        "Config has no schema_version but matches a recent "
                                + "build; skipping migration resets");
                if (!migrated.equals(text)) {
                    java.nio.file.Files.writeString(file, migrated);
                }
                return;
            }
            if (stored < 1) {
                // Cannot tell an ancient config from a stripped recent
                // one — preserve the file before resetting anything.
                try {
                    java.nio.file.Path bak = file.resolveSibling(
                            file.getFileName() + ".bak");
                    java.nio.file.Files.copy(file, bak,
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    TensuraAgriculture.LOGGER.info(
                            "Config schema v{} -> v1: backed up pre-migration "
                                    + "config to {}", stored, bak);
                } catch (java.io.IOException e) {
                    TensuraAgriculture.LOGGER.warn(
                            "Failed to back up pre-migration config", e);
                }
                int[] reset = {0};
                migrated = resetCropTiersToDefaults(migrated, reset);
                TensuraAgriculture.LOGGER.info(
                        "Config schema v{} -> v1: reset {} crop tier(s) to defaults",
                        stored, reset[0]);
            }
            if (stored < 2) {
                int[] reset = {0};
                migrated = resetMobCropSouls(migrated, reset, SOULS_V2_CROPS);
                TensuraAgriculture.LOGGER.info(
                        "Config schema v{} -> v2: reset souls to defaults for {} crop(s)",
                        stored, reset[0]);
            }
            if (stored < 3) {
                int[] reset = {0};
                migrated = resetMobCropSouls(migrated, reset, SOULS_V3_CROPS);
                TensuraAgriculture.LOGGER.info(
                        "Config schema v{} -> v3: reset souls to defaults for {} crop(s)",
                        stored, reset[0]);
            }
            if (stored < 4) {
                int[] reset = {0};
                migrated = resetMobCropSouls(migrated, reset, SOULS_V4_CROPS);
                TensuraAgriculture.LOGGER.info(
                        "Config schema v{} -> v4: reset souls to defaults for {} crop(s)",
                        stored, reset[0]);
            }
            if (stored < 5) {
                int[] reset = {0};
                migrated = resetMobCropSouls(migrated, reset, SOULS_V5_CROPS);
                TensuraAgriculture.LOGGER.info(
                        "Config schema v{} -> v5: reset souls to defaults for {} crop(s)",
                        stored, reset[0]);
            }
            if (stored < 6) {
                int[] reset = {0};
                migrated = resetMobCropSouls(migrated, reset, SOULS_V6_CROPS);
                TensuraAgriculture.LOGGER.info(
                        "Config schema v{} -> v6: reset souls to defaults for {} crop(s)",
                        stored, reset[0]);
            }
            if (stored < CONFIG_SCHEMA_VERSION) {
                migrated = setSchemaVersion(migrated, CONFIG_SCHEMA_VERSION);
            }
            if (!migrated.equals(text)) {
                java.nio.file.Files.writeString(file, migrated);
            }
        } catch (Exception e) {
            TensuraAgriculture.LOGGER.warn("Failed to migrate legacy config keys", e);
        }
    }

    /**
     * Keys/sections that only exist in recent builds. A config missing
     * schema_version but containing any of these was written after the
     * last schema-affecting change, so its values are already current
     * and must not be reset.
     */
    private static final String[] RECENT_BUILD_MARKERS = {
            "[skill_protection]",   // copy/steal protection section
            "copy_steal_protection",
            "mastery_points",       // plant_size mastery grants
            "growth_targets",       // verdant_touch multi-crop growth
            "growth_targets_mastery_bonus" };

    private static boolean looksLikeRecentBuild(String toml) {
        for (String marker : RECENT_BUILD_MARKERS) {
            if (toml.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static int storedSchemaVersion(String toml) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?m)^\\s*schema_version\\s*=\\s*(\\d+)").matcher(toml);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** Rewrites each [crops.<name>] tier value to the code default. */
    private static String resetCropTiersToDefaults(String toml, int[] resetCount) {
        Map<String, String> defaults = new LinkedHashMap<>();
        for (TensuraCrops.CropDefBase def : TensuraCrops.allDefs()) {
            defaults.put(def.name(), def.tier().getName());
        }
        StringBuilder out = new StringBuilder(toml.length());
        String currentCrop = null;
        for (String line : toml.split("\n", -1)) {
            String trimmed = line.trim();
            java.util.regex.Matcher section = java.util.regex.Pattern
                    .compile("\\[crops\\.([A-Za-z0-9_]+)\\]").matcher(trimmed);
            if (section.matches()) {
                currentCrop = section.group(1);
            } else if (trimmed.startsWith("[")) {
                currentCrop = null;
            }
            if (currentCrop != null && defaults.containsKey(currentCrop)
                    && trimmed.matches("tier\\s*=.*")) {
                String indent = line.substring(0, line.length() - line.stripLeading().length());
                out.append(indent).append("tier = \"").append(defaults.get(currentCrop)).append("\"")
                        .append(line.endsWith("\r") ? "\r" : "").append('\n');
                resetCount[0]++;
                continue;
            }
            out.append(line).append('\n');
        }
        // split(-1) keeps a trailing empty element; drop the extra newline it adds.
        String result = out.toString();
        return result.endsWith("\n\n") && !toml.endsWith("\n\n") ? result.substring(0, result.length() - 1) : result;
    }

    /**
     * Rewrites the souls value of the given crop sections to the code default.
     * Only those crops are touched; every other value is kept.
     */
    private static String resetMobCropSouls(String toml, int[] resetCount,
            java.util.Set<String> crops) {
        Map<String, String> defaults = new LinkedHashMap<>();
        for (String name : crops) {
            TensuraCrops.MobCropDef def = TensuraCrops.mobDef(name);
            if (def != null) {
                defaults.put(name, Double.toString(def.souls()));
            }
        }
        StringBuilder out = new StringBuilder(toml.length());
        String currentCrop = null;
        for (String line : toml.split("\n", -1)) {
            String trimmed = line.trim();
            java.util.regex.Matcher section = java.util.regex.Pattern
                    .compile("\\[crops\\.([A-Za-z0-9_]+)\\]").matcher(trimmed);
            if (section.matches()) {
                currentCrop = section.group(1);
            } else if (trimmed.startsWith("[")) {
                currentCrop = null;
            }
            if (currentCrop != null && defaults.containsKey(currentCrop)
                    && trimmed.matches("souls\\s*=.*")) {
                String indent = line.substring(0, line.length() - line.stripLeading().length());
                out.append(indent).append("souls = ").append(defaults.get(currentCrop))
                        .append(line.endsWith("\r") ? "\r" : "").append('\n');
                resetCount[0]++;
                continue;
            }
            out.append(line).append('\n');
        }
        String result = out.toString();
        return result.endsWith("\n\n") && !toml.endsWith("\n\n") ? result.substring(0, result.length() - 1) : result;
    }

    private static String setSchemaVersion(String toml, int version) {
        if (storedSchemaVersion(toml) > 0) {
            return toml.replaceAll("(?m)^(\\s*schema_version\\s*=\\s*)\\d+", "$1" + version);
        }
        // Top-level keys must precede the first [section]; prepend.
        return "schema_version = " + version + "\n\n" + toml;
    }

    public record CropSettings(
            ModConfigSpec.BooleanValue enabled,
            ModConfigSpec.ConfigValue<String> tier,
            ModConfigSpec.ConfigValue<String> material) {}

    public static final Map<String, CropSettings> crops = new LinkedHashMap<>();
    /** Souls required to fill one soul jar, per mob crop (mob crops only). */
    public static final Map<String, ModConfigSpec.DoubleValue> mobCropSouls = new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.ConfigValue<String>> skillPotionCatalysts = new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.IntValue> skillPotionEssenceCounts = new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.ConfigValue<java.util.List<? extends String>>> skillPotionBlacklists = new LinkedHashMap<>();
    private static final Map<SkillPotionItem.Kind, ModConfigSpec.BooleanValue> potionEnabled =
            new java.util.EnumMap<>(SkillPotionItem.Kind.class);
    private static final Map<LifeBottleItem.Type, ModConfigSpec.BooleanValue> lifeBottleEnabled =
            new java.util.EnumMap<>(LifeBottleItem.Type.class);
    // Spec defaults per feature key, recorded while the spec is built so
    // `config all default` can restore them without hardcoding twice.
    private static final Map<String, Boolean> featureDefaults = new LinkedHashMap<>();

    /** Plant race stage paths, in evolution order (must match PlantStage). */
    private static final String[] PLANT_RACE_STAGES = {
        "sproutling", "saplingkin", "treant", "elder_treant", "yggdrasilian" };

    /** All plant race skill toggles under plant_race.skills (Phase 3+ included early). */
    private static final String[] PLANT_SKILLS = {
        "photosynthesis", "bark_skin", "deep_roots", "verdant_touch",
        "world_tree_light", "world_root", "one_and_only", "plant_size" };

    /** Stages where each early passive applies. */
    private static final String[] PLANT_BARK_SKIN_STAGES = {
        "saplingkin", "treant", "elder_treant", "yggdrasilian" };
    private static final String[] PLANT_DEEP_ROOTS_STAGES = {
        "treant", "elder_treant", "yggdrasilian" };

    private static final Map<String, PlantStageStats> plantStageStats = new LinkedHashMap<>();
    private static final Map<String, PlantEvolutionCost> plantEvolutionCosts = new LinkedHashMap<>();
    // Declared before the spec builder: the builder calls .put() on these,
    // which is an illegal forward reference if they were declared later.
    private static final Map<String, ModConfigSpec.BooleanValue> plantSkillToggles =
            new HashMap<>();
    private static final Map<String, ModConfigSpec.DoubleValue> plantBarkSkinReduction =
            new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.DoubleValue> plantDeepRootsReduction =
            new LinkedHashMap<>();

    private static double plantEvolutionEpDefault(String stage) {
        // EPRequirement checks the player's EP POOL CAP (base max
        // magicule + aura), which grows with every kill — so values
        // above the stage's starting pool are grindable, not locks.
        return switch (stage) {
            case "saplingkin" -> 5000.0;
            case "treant" -> 100000.0;
            case "elder_treant" -> 400000.0;
            case "yggdrasilian" -> 1400000.0;
            default -> 0.0;
        };
    }

    private static String plantEvolutionItemDefault(String stage) {
        return switch (stage) {
            case "saplingkin" -> "tensura:hipokute_grass";
            case "treant" -> "tensura:magic_stone";
            case "elder_treant" -> "tensura:elemental_essence";
            case "yggdrasilian" -> "tensura:dragon_essence";
            default -> "";
        };
    }

    private static int plantEvolutionItemCountDefault(String stage) {
        return switch (stage) {
            case "saplingkin" -> 8;
            case "treant" -> 8;
            case "elder_treant" -> 8;
            case "yggdrasilian" -> 8;
            default -> 0;
        };
    }

    private static double plantBarkSkinDefault(String stage) {
        return switch (stage) {
            case "saplingkin" -> 0.10;
            case "treant" -> 0.20;
            case "elder_treant" -> 0.30;
            case "yggdrasilian" -> 0.40;
            default -> 0.0;
        };
    }

    private static double plantDeepRootsDefault(String stage) {
        return switch (stage) {
            case "treant" -> 0.10;
            case "elder_treant" -> 0.20;
            case "yggdrasilian" -> 0.30;
            default -> 0.0;
        };
    }

    private static double plantStatDefault(String stage, String stat) {
        // Rows: sproutling, saplingkin, treant, elder_treant, yggdrasilian.
        return switch (stage + "." + stat) {
            // EP/aura pools (EP = magicule + aura; min/max roll
            // independently at character creation)
            case "sproutling.min_aura" -> 250.0;
            case "sproutling.max_aura" -> 500.0;
            case "sproutling.min_magicule" -> 500.0;
            case "sproutling.max_magicule" -> 750.0;
            case "saplingkin.min_aura" -> 15000.0;
            case "saplingkin.max_aura" -> 20000.0;
            case "saplingkin.min_magicule" -> 25000.0;
            case "saplingkin.max_magicule" -> 30000.0;
            case "treant.min_aura" -> 80000.0;
            case "treant.max_aura" -> 100000.0;
            case "treant.min_magicule" -> 100000.0;
            case "treant.max_magicule" -> 120000.0;
            case "elder_treant.min_aura" -> 350000.0;
            case "elder_treant.max_aura" -> 500000.0;
            case "elder_treant.min_magicule" -> 450000.0;
            case "elder_treant.max_magicule" -> 600000.0;
            case "yggdrasilian.min_aura" -> 700000.0;
            case "yggdrasilian.max_aura" -> 900000.0;
            case "yggdrasilian.min_magicule" -> 850000.0;
            case "yggdrasilian.max_magicule" -> 1000000.0;
            // size
            case "sproutling.size" -> -0.30;
            case "saplingkin.size" -> -0.15;
            case "treant.size" -> 0.0;
            case "elder_treant.size" -> 0.25;
            case "yggdrasilian.size" -> 0.75;
            // max health (bonus; sproutling is deliberately frail)
            case "sproutling.max_health" -> -10.0;
            case "saplingkin.max_health" -> 60.0;
            case "treant.max_health" -> 250.0;
            case "elder_treant.max_health" -> 600.0;
            case "yggdrasilian.max_health" -> 1600.0;
            // spiritual health
            case "sproutling.max_spiritual_health" -> 50.0;
            case "saplingkin.max_spiritual_health" -> 400.0;
            case "treant.max_spiritual_health" -> 1800.0;
            case "elder_treant.max_spiritual_health" -> 4500.0;
            case "yggdrasilian.max_spiritual_health" -> 10000.0;
            // attack damage
            case "sproutling.attack" -> 0.5;
            case "saplingkin.attack" -> 1.0;
            case "treant.attack" -> 2.0;
            case "elder_treant.attack" -> 4.0;
            case "yggdrasilian.attack" -> 9.0;
            // attack speed
            case "saplingkin.attack_speed" -> 0.1;
            case "treant.attack_speed" -> 0.3;
            case "elder_treant.attack_speed" -> 0.5;
            case "yggdrasilian.attack_speed" -> 0.8;
            // knockback resistance
            case "saplingkin.knockback_resistance" -> 0.1;
            case "treant.knockback_resistance" -> 0.3;
            case "elder_treant.knockback_resistance" -> 0.6;
            case "yggdrasilian.knockback_resistance" -> 1.0;
            // movement speed (ADD_VALUE on vanilla 0.1: -0.01 = -10%, +0.02 = +20%)
            case "sproutling.movement_speed" -> -0.01;
            case "saplingkin.movement_speed" -> -0.005;
            case "elder_treant.movement_speed" -> 0.01;
            case "yggdrasilian.movement_speed" -> 0.02;
            // swim speed
            case "saplingkin.swim_speed" -> 0.05;
            case "treant.swim_speed" -> 0.2;
            case "elder_treant.swim_speed" -> 0.4;
            case "yggdrasilian.swim_speed" -> 0.8;
            default -> 0.0;
        };
    }

    private static ModConfigSpec.DoubleValue plantStatDouble(String key, double def) {
        return BUILDER.defineInRange(key, def, -1000000.0, 1000000.0);
    }

    static {
        // Must be a spec value: NeoForge strips undefined keys on save,
        // which made migrateLegacyConfig() re-run its resets every launch.
        // Default = current version so fresh configs never migrate.
        BUILDER.comment("Internal config schema version — do not edit.")
                .defineInRange("schema_version", CONFIG_SCHEMA_VERSION, 0, 1000000);

        BUILDER.push("crops");
        for (TensuraCrops.CropDefBase def : TensuraCrops.allDefs()) {
            BUILDER.push(def.name());
            boolean cropDefault = !TensuraCrops.DEFAULT_DISABLED.contains(def.name());
            var enabled = BUILDER
                    .comment("Set to false to disable the '" + def.name() + "' crop entirely.")
                    .define("enabled", cropDefault);
            featureDefaults.put("crop:" + def.name(), cropDefault);
            var tier = BUILDER
                    .comment("Growth tier and seed recipe essence cost. One of: elemental, 1, 2, 3, 4, 5, 7 (or magicium)")
                    .define("tier", def.tier().getName());
            var material = BUILDER
                    .comment("Seed ingredient: item id, '#tag' for an item tag, or 'soul:' + entity id(s joined by '+') for mob crops.")
                    .define("material", def.material());
            crops.put(def.name(), new CropSettings(enabled, tier, material));
            if (def instanceof TensuraCrops.MobCropDef mob) {
                mobCropSouls.put(def.name(), BUILDER
                        .comment("Souls needed to fill one soul jar for '" + def.name()
                                + "'. A seed needs 4 full jars. Souls come from")
                        .comment("Soulium Dagger kills or soul_extraction recipes.")
                        .defineInRange("souls", mob.souls(), 0.0, 100000.0));
            }
            BUILDER.pop();
        }
        BUILDER.pop();

        BUILDER.push("farming");
        BUILDER.comment("Farmland and growth tuning.");
        magiciumStrictFarmland = BUILDER
                .comment("Only used when Mystical Agriculture's 'requiresEffectiveFarmland'")
                .comment("option is enabled (it is off by default, so farmland is not")
                .comment("tier-gated at all). When that option is on: true = Magicium crops")
                .comment("only grow on magicium_farmland; false = Supremium farmland also")
                .comment("works (migration-friendly, and the default). Also affects the")
                .comment("secondary seed-drop bonus, which checks effective farmland")
                .comment("regardless of that option.")
                .define("magicium_strict_farmland", false);
        BUILDER.pop();

        BUILDER.push("growth_accelerator");
        BUILDER.comment("Magicium Growth Accelerator tuning. Place the accelerator under")
                .comment("farmland; it randomTicks the crop above every ~tick_seconds")
                .comment("(randomized +/-10% each cycle, like the MA accelerators),")
                .comment("applying growth_multiplier ticks per cycle with no fuel cost.")
                .comment("Stronger than the Awakened Supremium accelerator (range 63 vs 54,")
                .comment("5 growth ticks vs 1 per cycle). The legacy [growth_core] section")
                .comment("and growth_core_enabled key are migrated automatically on first load.");
        growthAcceleratorRange = BUILDER
                .comment("How far above the accelerator the crop may be. The MA")
                .comment("accelerators use 10/20/30/54; the Awakened Supremium one is 54.")
                .defineInRange("range", 63, 1, 256);
        growthAcceleratorGrowthMultiplier = BUILDER
                .comment("Random growth ticks applied per cycle on every crop tier.")
                .defineInRange("growth_multiplier", 5, 1, 64);
        growthAcceleratorTickSeconds = BUILDER
                .comment("Seconds between growth cycles (actual delay varies +/-10%).")
                .defineInRange("tick_seconds", 10, 1, 600);
        growthAcceleratorCropsOnly = BUILDER
                .comment("When true, the accelerator only boosts Mystical Agriculture crops;")
                .comment("when false, any bonemealable block (grass, saplings, etc.) counts.")
                .define("crops_only", false);
        BUILDER.pop();

        BUILDER.push("ore_sense");
        BUILDER.comment("Ore Sense ability tuning.").push("general");
        oreSensePulseTicks = BUILDER
                .comment("How long (in ticks) ore highlights stay visible after a manual search.")
                .defineInRange("pulse_ticks", 100, 20, 20 * 60 * 5);
        oreSensePulseCooldownSeconds = BUILDER
                .comment("Cooldown (in seconds) between manual ore sense searches. Does not apply to the toggle.")
                .defineInRange("pulse_cooldown_seconds", 30, 0, 600);
        oreSenseBaseRadius = BUILDER
                .comment("Sense radius in blocks at 0 mastery.")
                .defineInRange("base_radius", 10, 1, 256);
        oreSenseMaxRadius = BUILDER
                .comment("Sense radius in blocks at max mastery.")
                .defineInRange("max_radius", 30, 1, 256);
        oreSenseBasePickLimit = BUILDER
                .comment("How many ore types can be selected at 0 mastery.")
                .defineInRange("base_pick_limit", 1, 1, 64);
        oreSenseMaxPickLimit = BUILDER
                .comment("How many ore types can be selected just below max mastery (unlimited once mastered).")
                .defineInRange("max_pick_limit", 10, 1, 256);
        oreSensePulseMagiculeCost = BUILDER
                .comment("Magicule cost per manual ore sense use.")
                .defineInRange("pulse_magicule_cost", 5.0, 0.0, 100000.0);
        oreSenseToggleMagiculePerSecond = BUILDER
                .comment("Magicule drained per second while the sense is toggled on.")
                .defineInRange("toggle_magicule_per_second", 1.0, 0.0, 100000.0);
        oreSenseMasteryScanDivisor = BUILDER
                .comment("Mastery points = rarity-weighted ore blocks found / this value (minimum 1 per scan).")
                .defineInRange("mastery_scan_divisor", 10.0, 0.1, 100000.0);
        oreSenseScanIntervalTicks = BUILDER
                .comment("How often (in ticks) the toggled sense rescans the area for mastery. 20 ticks = 1 second.")
                .defineInRange("scan_interval_ticks", 100, 20, 4000);
        oreSenseOresToLearn = BUILDER
                .comment("How many ore blocks must be mined before Ore Sense can be learned.")
                .defineInRange("ores_to_learn", 1000, 0, 1000000);
        BUILDER.pop();
        BUILDER.pop();

        BUILDER.push("life_bottles");
        BUILDER.comment("Life Seed bottle tuning.").push("general");
        lifeBottleEpCost = BUILDER
                .comment("Max EP permanently removed when an empty Hihi'Irokane Bottle is filled.")
                .defineInRange("ep_cost", 1_000_000.0, 0.0, 1.0E12);
        lifeBottleBoost = BUILDER
                .comment("Stat multiplier applied by the EP/Magicule/Aura bottles (1.1 = +10%).")
                .defineInRange("boost_multiplier", 1.1, 1.0, 100.0);
        lifeBottleMaxPerType = BUILDER
                .comment("Max drinks per bottle type per player (0 = unlimited). The counter is")
                .comment("stored in player data and survives death. Creative mode bypasses it.")
                .defineInRange("max_per_type", 0, 0, 1000000);
        lifeBottleDiminishing = BUILDER
                .comment("When true, each extra drink of the same bottle type shrinks the")
                .comment("boost increment by diminishing_factor, so repeated drinks stop compounding.")
                .define("diminishing_returns", false);
        lifeBottleDiminishingFactor = BUILDER
                .comment("Per-drink multiplier applied to the boost increment when")
                .comment("diminishing_returns is on (0.5 = halving, 0.9 = gentle decay).")
                .defineInRange("diminishing_factor", 0.5, 0.0, 1.0);
        BUILDER.pop();
        BUILDER.pop();

        BUILDER.push("skill_potions");
        BUILDER.comment("Skill crop potion tuning (opt-in content).").push("general");
        skillPotionDuplicateMode = BUILDER
                .comment("What happens when every skill in a potion's category is already owned: 'refund' returns the potion, 'levelup' grants mastery to a random owned skill instead.")
                .define("duplicate_mode", "refund");
        skillPotionMasteryPercent = BUILDER
                .comment("Fraction of a skill's max mastery granted by the Mastery Potion (0.25 = 25%).")
                .defineInRange("mastery_percent", 0.25, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("catalysts");
        BUILDER.comment("Item id used as the second ingredient for each skill potion, next to skill essence.");
        for (String kind : SkillPotionItem.Kind.configNames()) {
            skillPotionCatalysts.put(kind, BUILDER
                    .comment("Catalyst item id for the " + kind + " potion.")
                    .define(kind + "_catalyst", SkillPotionItem.Kind.defaultCatalyst(kind)));
        }
        BUILDER.pop();

        BUILDER.push("essence_counts");
        BUILDER.comment("Skill essence items required per potion, next to one catalyst.",
                "The crafting grid holds 9 slots, so 8 essences + 1 catalyst is the maximum.");
        for (String kind : SkillPotionItem.Kind.configNames()) {
            skillPotionEssenceCounts.put(kind, BUILDER
                    .comment("Essence count for the " + kind + " potion.")
                    .defineInRange(kind, SkillPotionItem.Kind.defaultEssenceCount(kind), 0, 64));
        }
        BUILDER.pop();

        BUILDER.push("blacklists");
        BUILDER.comment("Skill ids excluded from each potion's random pool (namespace:id format).");
        for (String kind : SkillPotionItem.Kind.poolNames()) {
            skillPotionBlacklists.put(kind, BUILDER
                    .comment("Blacklisted skill ids for the " + kind + " potion.")
                    .defineList(kind + "_blacklist",
                            kind.equals("extra") ? java.util.List.of("tensuraagriculture:ore_sense") : java.util.List.of(),
                            o -> o instanceof String));
        }
        BUILDER.pop();

        BUILDER.push("weights");
        BUILDER.comment("Per-skill roll weights for skill potions, format 'namespace:id=weight'.",
                "Skills not listed weigh 1.0. Lower a skill's weight to make it rarer; raise above 1.0 to make it more common.",
                "Defaults down-weight Tensura's Nullification skills so plain Resistances drop more often.");
        skillPotionWeights = BUILDER.defineList("skill_weights",
                java.util.List.of(
                        "tensura:abnormal_condition_nullification=0.2",
                        "tensura:cold_nullification=0.2",
                        "tensura:corrosion_nullification=0.2",
                        "tensura:darkness_attack_nullification=0.2",
                        "tensura:earth_attack_nullification=0.2",
                        "tensura:electricity_nullification=0.2",
                        "tensura:flame_attack_nullification=0.2",
                        "tensura:gravity_attack_nullification=0.2",
                        "tensura:heat_nullification=0.2",
                        "tensura:holy_attack_nullification=0.2",
                        "tensura:light_attack_nullification=0.2",
                        "tensura:magic_nullification=0.2",
                        "tensura:pain_nullification=0.2",
                        "tensura:paralysis_nullification=0.2",
                        "tensura:physical_attack_nullification=0.2",
                        "tensura:pierce_nullification=0.2",
                        "tensura:poison_nullification=0.2",
                        "tensura:spatial_attack_nullification=0.2",
                        "tensura:spiritual_attack_nullification=0.2",
                        "tensura:thermal_fluctuation_nullification=0.2",
                        "tensura:water_attack_nullification=0.2",
                        "tensura:wind_attack_nullification=0.2"),
                o -> o instanceof String);
        BUILDER.pop();

        BUILDER.push("foreign");
        BUILDER.comment("Assign foreign-mod skills (plain ManasCore skills carry no category) to a potion pool.",
                "Format 'namespace:path=pool' for one skill, or 'namespace:*=pool' for a whole mod namespace.",
                "Pool must be one of: resistance, intrinsic, common, extra, unique, ultimate, magic, battlewill.");
        skillPotionForeign = BUILDER.defineList("assignments", java.util.List.of(), o -> o instanceof String);
        BUILDER.pop();

        BUILDER.push("spirits");
        BUILDER.comment("Spirit rank roll weights for the Spiritual Potion (higher ranks are rarer).");
        spiritLesserWeight = BUILDER.defineInRange("lesser_weight", 70, 0, 1000000);
        spiritMediumWeight = BUILDER.defineInRange("medium_weight", 25, 0, 1000000);
        spiritGreaterWeight = BUILDER.defineInRange("greater_weight", 5, 0, 1000000);
        BUILDER.pop();
        BUILDER.pop();

        BUILDER.push("features");
        BUILDER.comment("Master toggles. A disabled feature cannot be crafted or used",
                "and is hidden from the creative tab and recipe viewers.");
        for (SkillPotionItem.Kind kind : SkillPotionItem.Kind.values()) {
            potionEnabled.put(kind, BUILDER
                    .comment("Enable the " + kind.configName() + " skill potion.")
                    .define(kind.configName() + "_potion_enabled", true));
            featureDefaults.put("potion:" + kind.configName(), true);
        }
        for (LifeBottleItem.Type type : LifeBottleItem.Type.values()) {
            lifeBottleEnabled.put(type, BUILDER
                    .comment("Enable the " + type.name().toLowerCase(java.util.Locale.ROOT)
                            + " Life Bottle.")
                    .define(type.name().toLowerCase(java.util.Locale.ROOT) + "_bottle_enabled", true));
            featureDefaults.put("life_bottle:"
                    + type.name().toLowerCase(java.util.Locale.ROOT), true);
        }
        oreSenseEnabled = BUILDER
                .comment("Enable the Ore Sense ability.")
                .define("ore_sense_enabled", true);
        featureDefaults.put("ore_sense", true);
        paxelsEnabled = BUILDER
                .comment("Enable paxels. Recipes additionally require Mystical Agradditions;")
                .comment("Gear Evolution adds EP gain and evolution chains when installed.")
                .define("paxels_enabled", true);
        featureDefaults.put("paxels", true);
        hihiirokaneBottleEnabled = BUILDER
                .comment("Enable the Hihi'Irokane Bottle (Life Seed altar material).")
                .define("hihiirokane_bottle_enabled", true);
        featureDefaults.put("hihiirokane_bottle", true);
        growthAcceleratorEnabled = BUILDER
                .comment("Enable the Magicium Growth Accelerator block and recipe.")
                .define("growth_accelerator_enabled", true);
        featureDefaults.put("growth_accelerator", true);
        magiciumGearEnabled = BUILDER
                .comment("Enable the Magicium gear line: ingot, gemstone, nugget,")
                .comment("coal, coal block, storage blocks, apple and machine")
                .comment("upgrade. Recipes are hidden and the machine upgrade")
                .comment("stops working when disabled.")
                .define("magicium_gear_enabled", true);
        featureDefaults.put("magicium_gear", true);
        BUILDER.pop();

        BUILDER.push("prodigy");
        BUILDER.comment("Prodigy unique skill and its talent tree.");
        prodigyEnabled = BUILDER
                .comment("Enable the Prodigy skill.")
                .define("enabled", true);
        featureDefaults.put("prodigy", true);
        prodigyMaxMasteryMultiplier = BUILDER
                .comment("Hard cap on the total mastery multiplier granted by Prodigy itself")
                .comment("(core passives + talent nodes combined). Does not limit other mods.")
                .defineInRange("max_mastery_multiplier", 12.0, 1.0, 100.0);
        prodigyMaxResistanceBonus = BUILDER
                .comment("Hard cap on the total bonus Prodigy grants to resistances and")
                .comment("damage reduction, as a fraction (1.0 = +100%). Prevents near-immunity.")
                .defineInRange("max_resistance_bonus", 1.0, 0.0, 10.0);
        prodigyNullificationEnabled = BUILDER
                .comment("Allow the Second Nature node to grant Nullification effects.")
                .define("nullification_enabled", true);
        prodigyRespecItem = BUILDER
                .comment("Item consumed per respec of the Prodigy talent tree.")
                .define("respec_item", "tensura:medium_quality_magic_crystal");
        prodigyRespecCount = BUILDER
                .comment("How many respec items a full respec costs.")
                .defineInRange("respec_count", 8, 1, 640);
        prodigyAcquireMagiculeCost = BUILDER
                .comment("Magicule cost to learn the Prodigy skill (kept very low so it")
                .comment("can be taken at the start).")
                .defineInRange("acquire_magicule_cost", 100.0, 0.0, 1.0E9);
        prodigyLearnPointRequirement = BUILDER
                .comment("Learn-point requirement to finish learning Prodigy.")
                .defineInRange("learn_point_requirement", 1, 1, 100000);
        prodigyHeadStartBonus = BUILDER
                .comment("Flat bonus added to learn-point gains while Prodigy is owned")
                .comment("(Head Start passive).")
                .defineInRange("head_start_bonus", 1.0, 0.0, 100.0);
        prodigyHardLessonHits = BUILDER
                .comment("Hits of the same damage type needed before Hard Lessons")
                .comment("teaches the matching resistance skill.")
                .comment("Renamed from 'hard_lesson_hits'; old configs keep their")
                .comment("value under the dead key and use this new default.")
                .defineInRange("hard_lesson_hits_required", 5, 1, 1000);
        prodigyHardLessonIntervalSeconds = BUILDER
                .comment("Minimum seconds between counted Hard Lessons hits.")
                .comment("0 counts every hit.")
                .defineInRange("hard_lesson_hit_interval_seconds", 1, 0, 3600);
        // --- Talent tree ---
        prodigyXpPerLevel = BUILDER
                .comment("Total Prodigy XP required per talent-tree level.")
                .comment("Level 1 point per level, max level 100.")
                .defineInRange("xp_per_level", 100.0, 1.0, 1.0E9);
        prodigyXpTrickle = BUILDER
                .comment("Small Prodigy XP granted per second while the skill is toggled on.")
                .defineInRange("xp_trickle_per_second", 1.0, 0.0, 1000.0);
        prodigyXpCapScholar = BUILDER
                .comment("Max Scholar-branch XP per minute (anti-AFK). 0 = unlimited.")
                .defineInRange("xp_cap_scholar_per_minute", 600.0, 0.0, 1.0E9);
        prodigyXpCapWarrior = BUILDER
                .comment("Max Warrior-branch XP per minute (anti-AFK). 0 = unlimited.")
                .defineInRange("xp_cap_warrior_per_minute", 400.0, 0.0, 1.0E9);
        prodigyXpCapArtisan = BUILDER
                .comment("Max Artisan-branch XP per minute (anti-AFK). 0 = unlimited.")
                .defineInRange("xp_cap_artisan_per_minute", 400.0, 0.0, 1.0E9);
        prodigyXpCapSurvivor = BUILDER
                .comment("Max Survivor-branch XP per minute (anti-AFK). 0 = unlimited.")
                .defineInRange("xp_cap_survivor_per_minute", 300.0, 0.0, 1.0E9);
        prodigyXpCapMentor = BUILDER
                .comment("Max Mentor-branch XP per minute (anti-AFK). 0 = unlimited.")
                .defineInRange("xp_cap_mentor_per_minute", 300.0, 0.0, 1.0E9);
        prodigyDisabledBranches = BUILDER
                .comment("Talent-tree branches disabled entirely.")
                .comment("Valid: scholar, survivor, artisan, warrior, mentor")
                .defineListAllowEmpty("disabled_branches",
                        java.util.List.of(), o -> o instanceof String);
        prodigyDisabledNodes = BUILDER
                .comment("Individual talent-tree node ids disabled.")
                .defineListAllowEmpty("disabled_nodes",
                        java.util.List.of(), o -> o instanceof String);
        prodigySecondWindEnabled = BUILDER
                .comment("Allow the Second Wind node to save the player from fatal damage.")
                .define("second_wind_enabled", true);
        prodigySecondWindCooldown = BUILDER
                .comment("Seconds between Second Wind triggers.")
                .defineInRange("second_wind_cooldown_seconds", 300, 0, 86400);
        BUILDER.pop();

        BUILDER.push("undertow");
        BUILDER.comment("Undertow extra skill: toggle for magicule + aura regen.");
        undertowEnabled = BUILDER
                .comment("Enable the Undertow skill.")
                .define("enabled", true);
        featureDefaults.put("undertow", true);
        undertowUnlockEp = BUILDER
                .comment("Magicule the player must hold before Undertow appears")
                .comment("in the Extra Skills list.")
                .defineInRange("unlock_ep", 50000.0, 0.0, 1.0E9);
        undertowLearnCost = BUILDER
                .comment("Magicule cost to learn Undertow once it is unlocked.")
                .defineInRange("learn_cost", 5000.0, 0.0, 1.0E9);
        BUILDER.pop();

        BUILDER.push("da_vinci");
        BUILDER.comment("Da Vinci, Lord of Polymathy ultimate skill: evolved from");
        BUILDER.comment("Prodigy (max mastery + True Demon Lord/Hero). Toggle-on");
        BUILDER.comment("passive kit; Eureka + Adaptive Intellect in DaVinciEvents.");
        daVinciEnabled = BUILDER
                .comment("Enable the Da Vinci skill.")
                .define("enabled", true);
        featureDefaults.put("da_vinci", true);
        daVinciRequireEpCost = BUILDER
                .comment("Charge the acquire_ep_cost in magicules when learning Da")
                .comment("Vinci. false = the skill is free once its other")
                .comment("requirements (maxed Prodigy + True Demon Lord/Hero) are met.")
                .define("require_ep_cost", false);
        daVinciAcquireEpCost = BUILDER
                .comment("Magicule cost to learn Da Vinci when require_ep_cost is")
                .comment("true (the 1.5M EP gate).")
                .defineInRange("acquire_ep_cost", 1500000.0, 0.0, 1.0E9);
        daVinciMasteryGainBonus = BUILDER
                .comment("Grand Learning: bonus ABILITY_MASTERY_GAIN while toggled")
                .comment("(added to the attribute; 2.0 = +200% mastery gain).")
                .defineInRange("mastery_gain_bonus", 2.0, 0.0, 100.0);
        daVinciMasteryGainMasteryBonus = BUILDER
                .comment("Grand Learning: extra mastery gain scaled by Da Vinci's own")
                .comment("mastery (2.0 = up to +2 more at max mastery, +4 total).")
                .defineInRange("mastery_gain_mastery_bonus", 2.0, 0.0, 100.0);
        daVinciLearningGainBonus = BUILDER
                .comment("Grand Learning: bonus ABILITY_LEARNING_GAIN while toggled.")
                .defineInRange("learning_gain_bonus", 1.0, 0.0, 100.0);
        daVinciLearningSpeedBonus = BUILDER
                .comment("Grand Learning: flat ABILITY_LEARNING_GAIN bonus while toggled")
                .comment("(added on top of learning_gain_bonus; 5.0 = +5 learning speed).")
                .defineInRange("learning_speed_bonus", 5.0, 0.0, 100.0);
        daVinciLearningSpeedMasteryBonus = BUILDER
                .comment("Grand Learning: extra learning speed scaled by Da Vinci's own")
                .comment("mastery (5.0 = up to +5 more at max mastery, +10 total).")
                .defineInRange("learning_speed_mastery_bonus", 5.0, 0.0, 100.0);
        daVinciMagicCostReduction = BUILDER
                .comment("Efficient Genius: fraction removed from magicule costs")
                .comment("(0.30 = skills/magic cost 30% less).")
                .defineInRange("magic_cost_reduction", 0.30, 0.0, 0.95);
        daVinciChantSpeedBonus = BUILDER
                .comment("Efficient Genius: CHANT_SPEED bonus (divisor on chant")
                .comment("time; 1.5 makes chants ~2.5x faster).")
                .defineInRange("chant_speed_bonus", 1.5, 0.0, 100.0);
        daVinciMagiculeGainPercent = BUILDER
                .comment("Polymath's Fortune: percent bonus to magicule (EP) gain.")
                .defineInRange("magicule_gain_percent", 50.0, 0.0, 10000.0);
        daVinciAuraGainPercent = BUILDER
                .comment("Polymath's Fortune: percent bonus to aura gain.")
                .defineInRange("aura_gain_percent", 50.0, 0.0, 10000.0);
        daVinciMagiculeRegenBonus = BUILDER
                .comment("Polymath's Fortune: magicule regeneration multiplier")
                .comment("bonus (1.5 = +150% regen).")
                .defineInRange("magicule_regen_bonus", 1.5, 0.0, 100.0);
        daVinciAuraRegenBonus = BUILDER
                .comment("Polymath's Fortune: aura regeneration multiplier")
                .comment("bonus (1.5 = +150% regen).")
                .defineInRange("aura_regen_bonus", 1.5, 0.0, 100.0);
        daVinciAnalysisLevelBonus = BUILDER
                .comment("Omniscience: bonus ANALYSIS_LEVEL while toggled.")
                .defineInRange("analysis_level_bonus", 4.0, 0.0, 100.0);
        daVinciAnalysisDistanceBonus = BUILDER
                .comment("Omniscience: bonus ANALYSIS_DISTANCE while toggled.")
                .defineInRange("analysis_distance_bonus", 32.0, 0.0, 10000.0);
        daVinciDodgeChanceBonus = BUILDER
                .comment("Auto-dodge chance bonus for melee and projectile hits")
                .comment("(0.10 = +10% each).")
                .defineInRange("dodge_chance_bonus", 0.10, 0.0, 1.0);
        daVinciEurekaBaseChance = BUILDER
                .comment("Eureka: base percent chance a skill mastery gain echoes")
                .comment("into a random other learned skill.")
                .defineInRange("eureka_base_chance", 10.0, 0.0, 100.0);
        daVinciEurekaMasteryChance = BUILDER
                .comment("Eureka: extra percent chance at max Da Vinci mastery")
                .comment("(added on top of base, scaled by mastery fraction).")
                .defineInRange("eureka_mastery_chance", 15.0, 0.0, 100.0);
        daVinciEurekaEchoMult = BUILDER
                .comment("Eureka: fraction of the mastery gain echoed to the")
                .comment("random skill (1.0 = full mirror).")
                .defineInRange("eureka_echo_mult", 1.0, 0.0, 100.0);
        daVinciBlessingPerSkill = BUILDER
                .comment("Polymath's Blessing: percent EP gain per mastered skill.")
                .defineInRange("blessing_per_skill", 2.0, 0.0, 100.0);
        daVinciBlessingCapPercent = BUILDER
                .comment("Polymath's Blessing: cap on the stacked EP gain bonus.")
                .defineInRange("blessing_cap_percent", 40.0, 0.0, 10000.0);
        BUILDER.pop();

        BUILDER.push("plant_race");
        BUILDER.comment("Plant race line: Sproutling -> Saplingkin -> Treant ->")
                .comment("Elder Treant -> Yggdrasilian. Fully passive, single line.")
                .comment("Stage stat blocks live under stats.<stage>; evolution")
                .comment("costs (EP + items consumed on evolve) under evolution.<stage>.")
                .comment("Stage names must match race/PlantStage.java paths.");
        plantRaceEnabled = BUILDER
                .comment("Enable the plant race line (registration, stats, passives).")
                .define("enabled", true);
        featureDefaults.put("plant_race", true);
        plantRaceSubordinateRestriction = BUILDER
                .comment("One and Only: Yggdrasilians cannot name or keep")
                .comment("subordinates (naming cancelled, owned entities released).")
                .define("subordinate_restriction", true);
        plantRaceFireVulnerability = BUILDER
                .comment("Stages 1-4 take extra fire damage (fraction added;")
                .comment("0.5 = fire hits for 150%). Removed at Yggdrasilian.")
                .defineInRange("fire_vulnerability", 0.5, 0.0, 10.0);
        plantRaceMaxDamageReduction = BUILDER
                .comment("Cap on the COMBINED damage reduction of Bark Skin,")
                .comment("Deep Roots and World Root (0.9 = never below 10%")
                .comment("damage taken, no stacking to immunity).")
                .defineInRange("max_damage_reduction", 0.9, 0.0, 1.0);
        plantSoloTrialSubordinateRadius = BUILDER
                .comment("Yggdrasilian solo trial: a trial boss kill only counts")
                .comment("if none of the killer's subordinates are within this")
                .comment("many blocks of the boss when it dies.")
                .defineInRange("solo_trial_subordinate_radius", 48, 0, 256);

        BUILDER.push("skills");
        BUILDER.comment("Per-skill toggles for the plant race passives.")
                .comment("world_tree_light, world_root and one_and_only take")
                .comment("effect in a later phase; their toggles are here early.");
        for (String skill : PLANT_SKILLS) {
            // "<skill>_enabled" — the bare skill name is reused as a
            // subsection for tuning values, so it can't be a leaf too.
            plantSkillToggles.put(skill, BUILDER
                    .comment("Enable the " + skill.replace('_', ' ') + " passive.")
                    .define(skill + "_enabled", true));
        }

        BUILDER.push("photosynthesis");
        BUILDER.comment("Stages 1-4 only (replaced by World Tree's Light at")
                .comment("Yggdrasilian). Requires direct sky access; hunger and")
                .comment("magicule pulses also need daytime. Rain or water adds")
                .comment("the health pulse. Nothing works without sky access.");
        plantPhotoIntervalSeconds = BUILDER
                .comment("Seconds between effect pulses.")
                .defineInRange("interval_seconds", 5.0, 1.0, 600.0);
        plantPhotoHunger = BUILDER
                .comment("Food points restored per pulse in sunlight.")
                .defineInRange("hunger", 1.0, 0.0, 20.0);
        plantPhotoSaturation = BUILDER
                .comment("Saturation restored per pulse in sunlight.")
                .defineInRange("saturation", 0.5, 0.0, 20.0);
        plantPhotoMagicule = BUILDER
                .comment("Magicule restored per pulse in sunlight.")
                .defineInRange("magicule", 10.0, 0.0, 1.0E7);
        plantPhotoHealth = BUILDER
                .comment("Health restored per pulse while in rain or water.")
                .defineInRange("health", 1.0, 0.0, 100.0);
        plantPhotoMasteryBonus = BUILDER
                .comment("Mastery scaling: all restore amounts are multiplied")
                .comment("by 1 + mastery_fraction * bonus (1.0 = double at max).")
                .defineInRange("mastery_bonus", 1.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("bark_skin");
        BUILDER.comment("Physical damage reduction per stage (fraction; 0.3 =")
                .comment("take 70% physical damage). Stacks with Deep Roots under")
                .comment("the combined max_damage_reduction cap.");
        for (String stage : PLANT_BARK_SKIN_STAGES) {
            BUILDER.push(stage);
            plantBarkSkinReduction.put(stage, BUILDER
                    .comment("Physical damage reduction at this stage.")
                    .defineInRange("reduction", plantBarkSkinDefault(stage), 0.0, 0.95));
            BUILDER.pop();
        }
        plantBarkSkinMasteryBonus = BUILDER
                .comment("Mastery scaling: damage reduction is multiplied by")
                .comment("1 + mastery_fraction * bonus (0.5 = +50% DR at max).")
                .defineInRange("mastery_bonus", 0.5, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("deep_roots");
        BUILDER.comment("Stages 3+. Standing still on soil builds a defence")
                .comment("bonus (all damage) and regen; it decays after moving.");
        plantRootsRampSeconds = BUILDER
                .comment("Seconds of stillness on soil to reach full bonus.")
                .defineInRange("ramp_seconds", 10.0, 1.0, 600.0);
        plantRootsDecaySeconds = BUILDER
                .comment("Seconds for the bonus to fully decay once moving.")
                .defineInRange("decay_seconds", 5.0, 1.0, 600.0);
        plantRootsPulseSeconds = BUILDER
                .comment("Seconds between regen pulses while rooted.")
                .defineInRange("pulse_seconds", 2.0, 1.0, 600.0);
        plantRootsRegen = BUILDER
                .comment("Health restored per pulse at full buildup.")
                .defineInRange("regen", 0.5, 0.0, 100.0);
        BUILDER.comment("Damage reduction per stage at full buildup.");
        for (String stage : PLANT_DEEP_ROOTS_STAGES) {
            BUILDER.push(stage);
            plantDeepRootsReduction.put(stage, BUILDER
                    .defineInRange("reduction", plantDeepRootsDefault(stage), 0.0, 0.95));
            BUILDER.pop();
        }
        plantDeepRootsMasteryBonus = BUILDER
                .comment("Mastery scaling: damage reduction and regen are")
                .comment("multiplied by 1 + mastery_fraction * bonus.")
                .defineInRange("mastery_bonus", 0.5, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("verdant_touch");
        BUILDER.comment("Stages 4+. Each growth cycle picks crops near")
                .comment("the player — growth_targets of them at zero")
                .comment("mastery, scaling up with mastery — and spreads")
                .comment("the cycle's growth ticks across them (crop-like")
                .comment("blocks preferred). Output shares ONE per-player")
                .comment("budget with World Root: growth_ticks per")
                .comment("growth_accelerator.tick_seconds cycle, scaling with")
                .comment("skill mastery.");
        plantVerdantRadius = BUILDER
                .comment("Radius around the player scanned for crops.")
                .defineInRange("radius", 8, 1, 32);
        plantVerdantMasteryRadiusBonus = BUILDER
                .comment("Mastery scaling: extra scan radius at max mastery.")
                .defineInRange("mastery_radius_bonus", 4, 0, 64);
        plantVerdantGrowthTargets = BUILDER
                .comment("Crops grown per cycle at zero mastery; the")
                .comment("cycle's growth ticks are split across them.")
                .defineInRange("growth_targets", 2, 1, 32);
        plantVerdantGrowthTargetsMasteryBonus = BUILDER
                .comment("Mastery scaling: extra simultaneous targets at")
                .comment("max mastery (2 + 8 = 10 crops at full mastery).")
                .defineInRange("growth_targets_mastery_bonus", 8, 0, 64);
        plantVerdantGrowthTicks = BUILDER
                .comment("Growth ticks per growth_accelerator.tick_seconds")
                .comment("cycle, shared with World Root, split across the")
                .comment("cycle's target crops.")
                .defineInRange("growth_ticks", 50, 1, 256);
        plantVerdantGrowthMasteryBonus = BUILDER
                .comment("Mastery scaling: the per-cycle growth budget is")
                .comment("multiplied by 1 + mastery_fraction * bonus")
                .comment("(1.0 = double at max mastery; uses the better-")
                .comment("mastered of Verdant Touch and World Root).")
                .defineInRange("growth_mastery_bonus", 1.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("world_tree_light");
        BUILDER.comment("Yggdrasilian only. Replaces Photosynthesis: rapid")
                .comment("hunger, health and magicule regen ANYWHERE (no sky")
                .comment("needed); every amount is doubled in direct sunlight.");
        plantTreeLightIntervalSeconds = BUILDER
                .comment("Seconds between effect pulses.")
                .defineInRange("interval_seconds", 2.0, 0.5, 600.0);
        plantTreeLightHunger = BUILDER
                .comment("Food points restored per pulse (x2 in sunlight).")
                .defineInRange("hunger", 2.0, 0.0, 20.0);
        plantTreeLightSaturation = BUILDER
                .comment("Saturation restored per pulse (x2 in sunlight).")
                .defineInRange("saturation", 1.0, 0.0, 20.0);
        plantTreeLightHealth = BUILDER
                .comment("Health restored per pulse (x2 in sunlight).")
                .defineInRange("health", 1.0, 0.0, 100.0);
        plantTreeLightMagicule = BUILDER
                .comment("Magicule restored per pulse (x2 in sunlight).")
                .defineInRange("magicule", 25.0, 0.0, 1.0E8);
        plantTreeLightSunlightMultiplier = BUILDER
                .comment("Multiplier applied to all restores in direct")
                .comment("sunlight (2.0 = doubled).")
                .defineInRange("sunlight_multiplier", 2.0, 1.0, 100.0);
        plantTreeLightMasteryBonus = BUILDER
                .comment("Mastery scaling: all restore amounts are multiplied")
                .comment("by 1 + mastery_fraction * bonus.")
                .defineInRange("mastery_bonus", 1.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("world_root");
        BUILDER.comment("Yggdrasilian only. After standing still on ANY")
                .comment("ground for form_seconds a domain forms: damage")
                .comment("reduction (builds to max_reduction), knockback")
                .comment("immunity, hostile mobs slowed and struck by roots")
                .comment("(damage scales with current EP), faster crops.")
                .comment("Small steps don't break it; it fades on walking.");
        plantRootFormSeconds = BUILDER
                .comment("Seconds of stillness to fully form the domain.")
                .defineInRange("form_seconds", 3.0, 0.5, 600.0);
        plantRootDecaySeconds = BUILDER
                .comment("Seconds for the domain to fully fade once moving.")
                .defineInRange("decay_seconds", 3.0, 0.5, 600.0);
        plantRootRadius = BUILDER
                .comment("Domain radius in blocks.")
                .defineInRange("radius", 32, 4, 256);
        plantRootMaxReduction = BUILDER
                .comment("Maximum damage reduction at full domain (0.8 =")
                .comment("take 20% damage). Stacks under the shared")
                .comment("max_damage_reduction cap.")
                .defineInRange("max_reduction", 0.8, 0.0, 0.95);
        plantRootPulseSeconds = BUILDER
                .comment("Seconds between root strikes on hostiles.")
                .defineInRange("pulse_seconds", 2.0, 0.5, 600.0);
        plantRootDamageEpFactor = BUILDER
                .comment("Root damage = current EP x this factor, capped by")
                .comment("damage_cap. EP is magicule + aura.")
                .defineInRange("damage_ep_factor", 0.0005, 0.0, 1.0);
        plantRootDamageCap = BUILDER
                .comment("Maximum damage per root strike.")
                .defineInRange("damage_cap", 500.0, 0.0, 1.0E7);
        plantRootSlowSeconds = BUILDER
                .comment("Seconds of Slowness applied to hostiles in the")
                .comment("domain per pulse.")
                .defineInRange("slow_seconds", 3.0, 0.0, 600.0);
        plantRootMasteryBonus = BUILDER
                .comment("Mastery scaling: damage reduction and root")
                .comment("damage are multiplied by 1 + frac * bonus; the")
                .comment("Slowness duration scales by the same factor.")
                .defineInRange("mastery_bonus", 0.5, 0.0, 100.0);
        plantRootMasteryRadiusBonus = BUILDER
                .comment("Mastery scaling: extra domain radius at max")
                .comment("mastery (frac * bonus blocks).")
                .defineInRange("mastery_radius_bonus", 8, 0, 256);
        BUILDER.pop();

        BUILDER.push("one_and_only");
        BUILDER.comment("Yggdrasilian only. Immunity to harmful status")
                .comment("effects (poison, paralysis and similar), seed")
                .comment("revival on death, and no naming/keeping")
                .comment("subordinates (see plant_race.subordinate_restriction).");
        plantOneOnlyRevivalSeconds = BUILDER
                .comment("Seed revival cooldown in seconds (10 min).")
                .defineInRange("revival_cooldown_seconds", 600.0, 1.0, 86400.0);
        plantOneOnlyRevivalCooldownReduction = BUILDER
                .comment("Mastery scaling: the revival cooldown is reduced")
                .comment("by mastery_fraction * this (0.5 = half cooldown")
                .comment("at max mastery).")
                .defineInRange("revival_cooldown_mastery_reduction", 0.5, 0.0, 0.95);
        BUILDER.pop();

        BUILDER.push("plant_size");
        BUILDER.comment("Elder Treant+. Active skill: hold the skill key and")
                .comment("scroll to resize the player. The multiplier")
                .comment("persists across relogging and resets on death.")
                .comment("At Yggdrasilian, sizes x1.0 and larger also gain")
                .comment("the jump bonus below.");
        plantSizeMinScale = BUILDER
                .comment("Smallest size multiplier.")
                .defineInRange("min_scale", 0.1, 0.01, 1.0);
        plantSizeMaxScale = BUILDER
                .comment("Largest size multiplier.")
                .defineInRange("max_scale", 2.0, 1.0, 10.0);
        plantSizeAdjustStep = BUILDER
                .comment("Size change per mouse-wheel notch.")
                .defineInRange("adjust_step", 0.1, 0.01, 1.0);
        plantSizeStealthEnabled = BUILDER
                .comment("At max Plant Size mastery, shrinking below x1.0")
                .comment("shrinks the range at which mobs detect you.")
                .define("stealth_enabled", true);
        plantSizeStealthRangeFactor = BUILDER
                .comment("Stealth: allowed detection range = mob follow")
                .comment("range * size * this factor. 1.0 = range scales")
                .comment("linearly with size; 0.5 halves it again.")
                .defineInRange("stealth_range_factor", 1.0, 0.0, 4.0);
        plantSizeMasteryCooldownSeconds = BUILDER
                .comment("Mastery: mastery points are granted while")
                .comment("resizing, at most once per this many seconds.")
                .defineInRange("mastery_cooldown_seconds", 10.0, 0.1, 600.0);
        plantSizeMasteryPoints = BUILDER
                .comment("Mastery points granted per cooldown window.")
                .comment("20 matches the passive accrual rate (1 point")
                .comment("per 10 ticks) over a 10-second window.")
                .defineInRange("mastery_points", 20, 1, 10000);
        BUILDER.pop();

        BUILDER.pop();

        BUILDER.push("jump");
        BUILDER.comment("Yggdrasilian: jump bonus while Plant Size is x1.0")
                .comment("or larger (shrinking below x1.0 disables it).")
                .comment("The bonus is multiplied by the current size")
                .comment("multiplier, so bigger plants jump higher.")
                .comment("Added to the player's jump_strength attribute;")
                .comment("vanilla base is 0.42 (~1.25 blocks). 0.25 reaches")
                .comment("roughly 2.8 blocks at x1.0 — enough for 2-high")
                .comment("ledges, and grows to ~4+ blocks at x2.0.");
        plantJumpStrengthBonus = BUILDER
                .comment("Jump_strength bonus per x1.0 of Plant Size.")
                .defineInRange("strength_bonus", 0.25, 0.0, 2.0);
        BUILDER.pop();

        BUILDER.push("evolution");
        for (String stage : PLANT_RACE_STAGES) {
            if ("sproutling".equals(stage)) {
                continue; // starting stage has no incoming evolution
            }
            BUILDER.push(stage);
            PlantEvolutionCost cost = new PlantEvolutionCost();
            cost.epRequirement = BUILDER
                    .comment("EP (max pool) required to evolve into this stage.")
                    .defineInRange("ep_requirement", plantEvolutionEpDefault(stage), 0.0, 1.0E9);
            cost.itemId = BUILDER
                    .comment("Item consumed on evolution (namespaced id).")
                    .define("item", plantEvolutionItemDefault(stage));
            cost.itemCount = BUILDER
                    .comment("How many of the item are consumed.")
                    .defineInRange("item_count", plantEvolutionItemCountDefault(stage), 0, 100000);
            plantEvolutionCosts.put(stage, cost);
            BUILDER.pop();
        }
        BUILDER.pop();

        BUILDER.push("stats");
        for (String stage : PLANT_RACE_STAGES) {
            BUILDER.push(stage);
            PlantStageStats stats = new PlantStageStats();
            stats.minAura = plantStatDouble("min_aura", plantStatDefault(stage, "min_aura"));
            stats.maxAura = plantStatDouble("max_aura", plantStatDefault(stage, "max_aura"));
            stats.minMagicule = plantStatDouble("min_magicule", plantStatDefault(stage, "min_magicule"));
            stats.maxMagicule = plantStatDouble("max_magicule", plantStatDefault(stage, "max_magicule"));
            stats.size = plantStatDouble("size", plantStatDefault(stage, "size"));
            stats.maxHealth = plantStatDouble("max_health", plantStatDefault(stage, "max_health"));
            stats.maxSpiritualHealth = plantStatDouble("max_spiritual_health", plantStatDefault(stage, "max_spiritual_health"));
            stats.attack = plantStatDouble("attack", plantStatDefault(stage, "attack"));
            stats.attackSpeed = plantStatDouble("attack_speed", plantStatDefault(stage, "attack_speed"));
            stats.knockbackResistance = plantStatDouble("knockback_resistance", plantStatDefault(stage, "knockback_resistance"));
            stats.movementSpeed = plantStatDouble("movement_speed", plantStatDefault(stage, "movement_speed"));
            stats.swimSpeed = plantStatDouble("swim_speed", plantStatDefault(stage, "swim_speed"));
            plantStageStats.put(stage, stats);
            BUILDER.pop();
        }
        BUILDER.pop();
        BUILDER.pop();

        BUILDER.push("gear_evolution");
        BUILDER.comment("Gear Evolution integration tuning.");
        fishingEpPerCatch = BUILDER
                .comment("EP granted to a fishing rod per catch. Gear Evolution has no")
                .comment("fishing EP source, so rods chained through addon_chains would")
                .comment("otherwise never gain EP. Only applies while Gear Evolution is")
                .comment("installed and the rod carries EP components.")
                .defineInRange("fishing_ep_per_catch", 5.0, 0.0, 100000.0);
        BUILDER.pop();

        BUILDER.push("skill_protection");
        BUILDER.comment("Blocks Tensura's skill-stealing mechanics (Drain,");
        BUILDER.comment("Possession, Analyst, etc.) from taking this mod's");
        BUILDER.comment("skills off players, clones and subordinates.");
        skillCopyProtectionEnabled = BUILDER
                .comment("Cancel skill plunder whenever the skill being")
                .comment("stolen is one of ours. Spellbinding/tomes can't")
                .comment("reach our skills anyway (not magic-tagged).")
                .define("copy_steal_protection", true);
        BUILDER.pop();
    }

    private static ModConfigSpec.BooleanValue skillCopyProtectionEnabled;
    private static ModConfigSpec.IntValue oreSensePulseTicks;
    private static ModConfigSpec.IntValue oreSensePulseCooldownSeconds;
    private static ModConfigSpec.IntValue oreSenseBaseRadius;
    private static ModConfigSpec.IntValue oreSenseMaxRadius;
    private static ModConfigSpec.IntValue oreSenseBasePickLimit;
    private static ModConfigSpec.IntValue oreSenseMaxPickLimit;
    private static ModConfigSpec.DoubleValue oreSensePulseMagiculeCost;
    private static ModConfigSpec.DoubleValue oreSenseToggleMagiculePerSecond;
    private static ModConfigSpec.DoubleValue oreSenseMasteryScanDivisor;
    private static ModConfigSpec.IntValue oreSenseScanIntervalTicks;
    private static ModConfigSpec.IntValue oreSenseOresToLearn;
    private static ModConfigSpec.DoubleValue lifeBottleEpCost;
    private static ModConfigSpec.DoubleValue lifeBottleBoost;
    private static ModConfigSpec.IntValue lifeBottleMaxPerType;
    private static ModConfigSpec.BooleanValue lifeBottleDiminishing;
    private static ModConfigSpec.DoubleValue lifeBottleDiminishingFactor;
    private static ModConfigSpec.BooleanValue magiciumStrictFarmland;
    private static ModConfigSpec.BooleanValue growthAcceleratorEnabled;
    private static ModConfigSpec.BooleanValue magiciumGearEnabled;
    private static ModConfigSpec.IntValue growthAcceleratorRange;
    private static ModConfigSpec.IntValue growthAcceleratorGrowthMultiplier;
    private static ModConfigSpec.IntValue growthAcceleratorTickSeconds;
    private static ModConfigSpec.BooleanValue growthAcceleratorCropsOnly;
    private static ModConfigSpec.ConfigValue<String> skillPotionDuplicateMode;
    private static ModConfigSpec.DoubleValue skillPotionMasteryPercent;
    private static ModConfigSpec.ConfigValue<java.util.List<? extends String>> skillPotionWeights;
    private static ModConfigSpec.ConfigValue<java.util.List<? extends String>> skillPotionForeign;
    private static ModConfigSpec.IntValue spiritLesserWeight;
    private static ModConfigSpec.IntValue spiritMediumWeight;
    private static ModConfigSpec.IntValue spiritGreaterWeight;
    private static ModConfigSpec.BooleanValue oreSenseEnabled;
    private static ModConfigSpec.BooleanValue paxelsEnabled;
    private static ModConfigSpec.BooleanValue hihiirokaneBottleEnabled;
    private static ModConfigSpec.BooleanValue prodigyEnabled;
    private static ModConfigSpec.DoubleValue fishingEpPerCatch;
    private static ModConfigSpec.DoubleValue prodigyMaxMasteryMultiplier;
    private static ModConfigSpec.DoubleValue prodigyMaxResistanceBonus;
    private static ModConfigSpec.BooleanValue prodigyNullificationEnabled;
    private static ModConfigSpec.ConfigValue<String> prodigyRespecItem;
    private static ModConfigSpec.IntValue prodigyRespecCount;
    private static ModConfigSpec.DoubleValue prodigyAcquireMagiculeCost;
    private static ModConfigSpec.IntValue prodigyLearnPointRequirement;
    private static ModConfigSpec.DoubleValue prodigyHeadStartBonus;
    private static ModConfigSpec.IntValue prodigyHardLessonHits;
    private static ModConfigSpec.IntValue prodigyHardLessonIntervalSeconds;
    private static ModConfigSpec.DoubleValue prodigyXpPerLevel;
    private static ModConfigSpec.DoubleValue prodigyXpTrickle;
    private static ModConfigSpec.DoubleValue prodigyXpCapScholar;
    private static ModConfigSpec.DoubleValue prodigyXpCapWarrior;
    private static ModConfigSpec.DoubleValue prodigyXpCapArtisan;
    private static ModConfigSpec.DoubleValue prodigyXpCapSurvivor;
    private static ModConfigSpec.DoubleValue prodigyXpCapMentor;
    private static ModConfigSpec.ConfigValue<java.util.List<? extends String>> prodigyDisabledBranches;
    private static ModConfigSpec.ConfigValue<java.util.List<? extends String>> prodigyDisabledNodes;
    private static ModConfigSpec.BooleanValue prodigySecondWindEnabled;
    private static ModConfigSpec.IntValue prodigySecondWindCooldown;
    private static ModConfigSpec.BooleanValue undertowEnabled;
    private static ModConfigSpec.DoubleValue undertowUnlockEp;
    private static ModConfigSpec.DoubleValue undertowLearnCost;
    private static ModConfigSpec.BooleanValue daVinciEnabled;
    private static ModConfigSpec.BooleanValue daVinciRequireEpCost;
    private static ModConfigSpec.DoubleValue daVinciAcquireEpCost;
    private static ModConfigSpec.DoubleValue daVinciMasteryGainBonus;
    private static ModConfigSpec.DoubleValue daVinciMasteryGainMasteryBonus;
    private static ModConfigSpec.DoubleValue daVinciLearningGainBonus;
    private static ModConfigSpec.DoubleValue daVinciLearningSpeedBonus;
    private static ModConfigSpec.DoubleValue daVinciLearningSpeedMasteryBonus;
    private static ModConfigSpec.DoubleValue daVinciMagicCostReduction;
    private static ModConfigSpec.DoubleValue daVinciChantSpeedBonus;
    private static ModConfigSpec.DoubleValue daVinciMagiculeGainPercent;
    private static ModConfigSpec.DoubleValue daVinciAuraGainPercent;
    private static ModConfigSpec.DoubleValue daVinciMagiculeRegenBonus;
    private static ModConfigSpec.DoubleValue daVinciAuraRegenBonus;
    private static ModConfigSpec.DoubleValue daVinciAnalysisLevelBonus;
    private static ModConfigSpec.DoubleValue daVinciAnalysisDistanceBonus;
    private static ModConfigSpec.DoubleValue daVinciDodgeChanceBonus;
    private static ModConfigSpec.DoubleValue daVinciEurekaBaseChance;
    private static ModConfigSpec.DoubleValue daVinciEurekaMasteryChance;
    private static ModConfigSpec.DoubleValue daVinciEurekaEchoMult;
    private static ModConfigSpec.DoubleValue daVinciBlessingPerSkill;
    private static ModConfigSpec.DoubleValue daVinciBlessingCapPercent;
    private static ModConfigSpec.BooleanValue plantRaceEnabled;
    private static ModConfigSpec.BooleanValue plantRaceSubordinateRestriction;
    private static ModConfigSpec.DoubleValue plantRaceFireVulnerability;
    private static ModConfigSpec.DoubleValue plantRaceMaxDamageReduction;
    private static ModConfigSpec.IntValue plantSoloTrialSubordinateRadius;
    private static ModConfigSpec.DoubleValue plantPhotoIntervalSeconds;
    private static ModConfigSpec.DoubleValue plantPhotoHunger;
    private static ModConfigSpec.DoubleValue plantPhotoSaturation;
    private static ModConfigSpec.DoubleValue plantPhotoMagicule;
    private static ModConfigSpec.DoubleValue plantPhotoHealth;
    private static ModConfigSpec.DoubleValue plantPhotoMasteryBonus;
    private static ModConfigSpec.DoubleValue plantBarkSkinMasteryBonus;
    private static ModConfigSpec.DoubleValue plantDeepRootsMasteryBonus;
    private static ModConfigSpec.DoubleValue plantRootsRampSeconds;
    private static ModConfigSpec.DoubleValue plantRootsDecaySeconds;
    private static ModConfigSpec.DoubleValue plantRootsPulseSeconds;
    private static ModConfigSpec.DoubleValue plantRootsRegen;
    private static ModConfigSpec.IntValue plantVerdantRadius;
    private static ModConfigSpec.IntValue plantVerdantMasteryRadiusBonus;
    private static ModConfigSpec.IntValue plantVerdantGrowthTargets;
    private static ModConfigSpec.IntValue plantVerdantGrowthTargetsMasteryBonus;
    private static ModConfigSpec.IntValue plantVerdantGrowthTicks;
    private static ModConfigSpec.DoubleValue plantVerdantGrowthMasteryBonus;
    private static ModConfigSpec.DoubleValue plantTreeLightIntervalSeconds;
    private static ModConfigSpec.DoubleValue plantTreeLightHunger;
    private static ModConfigSpec.DoubleValue plantTreeLightSaturation;
    private static ModConfigSpec.DoubleValue plantTreeLightHealth;
    private static ModConfigSpec.DoubleValue plantTreeLightMagicule;
    private static ModConfigSpec.DoubleValue plantTreeLightSunlightMultiplier;
    private static ModConfigSpec.DoubleValue plantTreeLightMasteryBonus;
    private static ModConfigSpec.DoubleValue plantRootFormSeconds;
    private static ModConfigSpec.DoubleValue plantRootDecaySeconds;
    private static ModConfigSpec.IntValue plantRootRadius;
    private static ModConfigSpec.DoubleValue plantRootMaxReduction;
    private static ModConfigSpec.DoubleValue plantRootPulseSeconds;
    private static ModConfigSpec.DoubleValue plantRootDamageEpFactor;
    private static ModConfigSpec.DoubleValue plantRootDamageCap;
    private static ModConfigSpec.DoubleValue plantRootSlowSeconds;
    private static ModConfigSpec.DoubleValue plantRootMasteryBonus;
    private static ModConfigSpec.IntValue plantRootMasteryRadiusBonus;
    private static ModConfigSpec.DoubleValue plantOneOnlyRevivalSeconds;
    private static ModConfigSpec.DoubleValue plantOneOnlyRevivalCooldownReduction;
    private static ModConfigSpec.DoubleValue plantSizeMinScale;
    private static ModConfigSpec.DoubleValue plantSizeMaxScale;
    private static ModConfigSpec.DoubleValue plantSizeAdjustStep;
    private static ModConfigSpec.BooleanValue plantSizeStealthEnabled;
    private static ModConfigSpec.DoubleValue plantSizeStealthRangeFactor;
    private static ModConfigSpec.DoubleValue plantSizeMasteryCooldownSeconds;
    private static ModConfigSpec.IntValue plantSizeMasteryPoints;
    private static ModConfigSpec.DoubleValue plantJumpStrengthBonus;

    /**
     * Race objects are constructed during RegisterEvent, before COMMON
     * configs load — ConfigValue.get() throws there. Fall back to the spec
     * default so early reads (e.g. race stat application) never crash.
     */
    private static <T> T cfg(ModConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return value.getDefault();
        }
    }

    /** Per-stage race stat block, read live from plant_race.stats.<stage>. */
    public static final class PlantStageStats {
        private ModConfigSpec.DoubleValue minAura;
        private ModConfigSpec.DoubleValue maxAura;
        private ModConfigSpec.DoubleValue minMagicule;
        private ModConfigSpec.DoubleValue maxMagicule;
        private ModConfigSpec.DoubleValue size;
        private ModConfigSpec.DoubleValue maxHealth;
        private ModConfigSpec.DoubleValue maxSpiritualHealth;
        private ModConfigSpec.DoubleValue attack;
        private ModConfigSpec.DoubleValue attackSpeed;
        private ModConfigSpec.DoubleValue knockbackResistance;
        private ModConfigSpec.DoubleValue movementSpeed;
        private ModConfigSpec.DoubleValue swimSpeed;

        public double minAura() { return cfg(minAura); }
        public double maxAura() { return cfg(maxAura); }
        public double minMagicule() { return cfg(minMagicule); }
        public double maxMagicule() { return cfg(maxMagicule); }
        public double size() { return cfg(size); }
        public double maxHealth() { return cfg(maxHealth); }
        public double maxSpiritualHealth() { return cfg(maxSpiritualHealth); }
        public double attack() { return cfg(attack); }
        public double attackSpeed() { return cfg(attackSpeed); }
        public double knockbackResistance() { return cfg(knockbackResistance); }
        public double movementSpeed() { return cfg(movementSpeed); }
        public double swimSpeed() { return cfg(swimSpeed); }
    }

    /** Evolution cost for one target stage (plant_race.evolution.<stage>). */
    public static final class PlantEvolutionCost {
        private ModConfigSpec.DoubleValue epRequirement;
        private ModConfigSpec.ConfigValue<String> itemId;
        private ModConfigSpec.IntValue itemCount;

        public double epRequirement() { return cfg(epRequirement); }
        public String itemId() { return cfg(itemId); }
        public int itemCount() { return cfg(itemCount); }
    }

    public static int oreSensePulseTicks() { return oreSensePulseTicks.get(); }
    public static int oreSensePulseCooldownSeconds() { return oreSensePulseCooldownSeconds.get(); }
    public static int oreSenseBaseRadius() { return oreSenseBaseRadius.get(); }
    public static int oreSenseMaxRadius() { return oreSenseMaxRadius.get(); }
    public static int oreSenseBasePickLimit() { return oreSenseBasePickLimit.get(); }
    public static int oreSenseMaxPickLimit() { return oreSenseMaxPickLimit.get(); }
    public static double oreSensePulseMagiculeCost() { return oreSensePulseMagiculeCost.get(); }
    public static double oreSenseToggleMagiculePerSecond() { return oreSenseToggleMagiculePerSecond.get(); }
    public static double oreSenseMasteryScanDivisor() { return oreSenseMasteryScanDivisor.get(); }
    public static int oreSenseScanIntervalTicks() { return oreSenseScanIntervalTicks.get(); }
    public static int oreSenseOresToLearn() { return oreSenseOresToLearn.get(); }
    public static double lifeBottleEpCost() { return lifeBottleEpCost.get(); }
    public static double lifeBottleBoost() { return lifeBottleBoost.get(); }
    public static int lifeBottleMaxPerType() { return lifeBottleMaxPerType.get(); }
    public static boolean lifeBottleDiminishingReturns() { return lifeBottleDiminishing.get(); }
    public static double lifeBottleDiminishingFactor() { return lifeBottleDiminishingFactor.get(); }
    public static boolean magiciumStrictFarmland() { return magiciumStrictFarmland.get(); }
    public static boolean growthAcceleratorEnabled() { return growthAcceleratorEnabled.get(); }
    public static boolean magiciumGearEnabled() { return magiciumGearEnabled.get(); }
    public static int growthAcceleratorRange() { return growthAcceleratorRange.get(); }
    public static int growthAcceleratorGrowthMultiplier() { return growthAcceleratorGrowthMultiplier.get(); }
    public static int growthAcceleratorTickSeconds() { return growthAcceleratorTickSeconds.get(); }
    public static boolean growthAcceleratorCropsOnly() { return growthAcceleratorCropsOnly.get(); }
    public static String skillPotionDuplicateMode() { return skillPotionDuplicateMode.get(); }
    public static boolean skillPotionLevelUpMode() { return "levelup".equalsIgnoreCase(skillPotionDuplicateMode.get()); }
    public static double skillPotionMasteryPercent() { return skillPotionMasteryPercent.get(); }
    /** Roll weight for a skill id ("namespace:id"); unlisted skills weigh 1.0. */
    public static double skillPotionWeight(String skillId) {
        for (String entry : skillPotionWeights.get()) {
            int eq = entry.indexOf('=');
            if (eq > 0 && entry.substring(0, eq).trim().equals(skillId)) {
                try {
                    return Double.parseDouble(entry.substring(eq + 1).trim());
                } catch (NumberFormatException ignored) {
                    return 1.0;
                }
            }
        }
        return 1.0;
    }
    /**
     * Potion pool ("resistance".."battlewill") a foreign skill is assigned to via
     * skill_potions.foreign.assignments, or null when unassigned. Exact
     * "namespace:path=pool" entries win over "namespace:*=pool" wildcards.
     */
    public static String skillPotionForeignPool(String skillId) {
        String wildcard = null;
        for (String entry : skillPotionForeign.get()) {
            int eq = entry.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String pattern = entry.substring(0, eq).trim();
            String pool = entry.substring(eq + 1).trim();
            if (pattern.equals(skillId)) {
                return pool;
            }
            if (pattern.endsWith(":*")) {
                String namespace = pattern.substring(0, pattern.length() - 2);
                if (skillId.startsWith(namespace + ":")) {
                    wildcard = pool;
                }
            }
        }
        return wildcard;
    }
    public static int spiritLesserWeight() { return spiritLesserWeight.get(); }
    public static int spiritMediumWeight() { return spiritMediumWeight.get(); }
    public static int spiritGreaterWeight() { return spiritGreaterWeight.get(); }
    public static String skillPotionCatalyst(String kind) { return skillPotionCatalysts.get(kind).get(); }
    public static int skillPotionEssenceCount(String kind) {
        var v = skillPotionEssenceCounts.get(kind);
        return v == null ? SkillPotionItem.Kind.defaultEssenceCount(kind) : v.get();
    }
    public static java.util.List<? extends String> skillPotionBlacklist(String kind) {
        var v = skillPotionBlacklists.get(kind);
        return v == null ? java.util.List.of() : v.get();
    }

    /** True when the named crop's "enabled" flag is on (missing = enabled). */
    public static boolean cropEnabled(String name) {
        CropSettings s = crops.get(name);
        return s == null || s.enabled().get();
    }

    public static boolean potionEnabled(SkillPotionItem.Kind kind) {
        var v = potionEnabled.get(kind);
        // Potions brew from Skill Essence — unavailable without the crop.
        return (v == null || v.get()) && cropEnabled("skill");
    }
    public static boolean lifeBottleEnabled(LifeBottleItem.Type type) {
        var v = lifeBottleEnabled.get(type);
        // Bottles are brewed from Life Essence — unavailable without the crop.
        return (v == null || v.get()) && cropEnabled("life");
    }
    public static boolean oreSenseEnabled() { return oreSenseEnabled.get(); }
    public static boolean paxelsEnabled() { return paxelsEnabled.get(); }
    public static boolean hihiirokaneBottleEnabled() { return hihiirokaneBottleEnabled.get(); }
    /** Bottle toggle AND the Life crop being enabled — its only purpose is Life Seeds. */
    public static boolean hihiirokaneBottleAvailable() {
        return hihiirokaneBottleEnabled() && cropEnabled("life");
    }
    public static boolean prodigyEnabled() { return prodigyEnabled.get(); }
    public static double fishingEpPerCatch() { return fishingEpPerCatch.get(); }
    public static double prodigyMaxMasteryMultiplier() { return prodigyMaxMasteryMultiplier.get(); }
    public static double prodigyMaxResistanceBonus() { return prodigyMaxResistanceBonus.get(); }
    public static boolean prodigyNullificationEnabled() { return prodigyNullificationEnabled.get(); }
    public static String prodigyRespecItem() { return prodigyRespecItem.get(); }
    public static int prodigyRespecCount() { return prodigyRespecCount.get(); }
    public static double prodigyAcquireMagiculeCost() { return prodigyAcquireMagiculeCost.get(); }
    public static int prodigyLearnPointRequirement() { return prodigyLearnPointRequirement.get(); }
    public static double prodigyHeadStartBonus() { return prodigyHeadStartBonus.get(); }
    public static int prodigyHardLessonHits() { return prodigyHardLessonHits.get(); }
    public static int prodigyHardLessonIntervalTicks() {
        return prodigyHardLessonIntervalSeconds.get() * 20;
    }
    public static double prodigyXpPerLevel() { return prodigyXpPerLevel.get(); }
    public static double prodigyXpTrickle() { return prodigyXpTrickle.get(); }
    public static double prodigyXpCap(String source) {
        return switch (source) {
            case "scholar" -> prodigyXpCapScholar.get();
            case "warrior" -> prodigyXpCapWarrior.get();
            case "artisan" -> prodigyXpCapArtisan.get();
            case "survivor" -> prodigyXpCapSurvivor.get();
            case "mentor" -> prodigyXpCapMentor.get();
            default -> 0.0;
        };
    }
    public static boolean isBranchDisabled(String branch) {
        return prodigyDisabledBranches.get().contains(branch);
    }
    public static boolean isNodeDisabled(String nodeId) {
        return prodigyDisabledNodes.get().contains(nodeId);
    }
    public static boolean prodigySecondWindEnabled() { return prodigySecondWindEnabled.get(); }
    public static int prodigySecondWindCooldownTicks() {
        return prodigySecondWindCooldown.get() * 20;
    }
    public static boolean undertowEnabled() { return undertowEnabled.get(); }
    public static double undertowUnlockEp() { return undertowUnlockEp.get(); }
    public static double undertowLearnCost() { return undertowLearnCost.get(); }
    public static boolean daVinciEnabled() { return daVinciEnabled.get(); }
    public static boolean daVinciRequireEpCost() { return daVinciRequireEpCost.get(); }
    public static double daVinciAcquireEpCost() { return daVinciAcquireEpCost.get(); }
    public static double daVinciMasteryGainBonus() { return daVinciMasteryGainBonus.get(); }
    public static double daVinciMasteryGainMasteryBonus() { return daVinciMasteryGainMasteryBonus.get(); }
    public static double daVinciLearningGainBonus() { return daVinciLearningGainBonus.get(); }
    public static double daVinciLearningSpeedBonus() { return daVinciLearningSpeedBonus.get(); }
    public static double daVinciLearningSpeedMasteryBonus() { return daVinciLearningSpeedMasteryBonus.get(); }
    public static double daVinciMagicCostReduction() { return daVinciMagicCostReduction.get(); }
    public static double daVinciChantSpeedBonus() { return daVinciChantSpeedBonus.get(); }
    public static double daVinciMagiculeGainPercent() { return daVinciMagiculeGainPercent.get(); }
    public static double daVinciAuraGainPercent() { return daVinciAuraGainPercent.get(); }
    public static double daVinciMagiculeRegenBonus() { return daVinciMagiculeRegenBonus.get(); }
    public static double daVinciAuraRegenBonus() { return daVinciAuraRegenBonus.get(); }
    public static double daVinciAnalysisLevelBonus() { return daVinciAnalysisLevelBonus.get(); }
    public static double daVinciAnalysisDistanceBonus() { return daVinciAnalysisDistanceBonus.get(); }
    public static double daVinciDodgeChanceBonus() { return daVinciDodgeChanceBonus.get(); }
    public static double daVinciEurekaBaseChance() { return daVinciEurekaBaseChance.get(); }
    public static double daVinciEurekaMasteryChance() { return daVinciEurekaMasteryChance.get(); }
    public static double daVinciEurekaEchoMult() { return daVinciEurekaEchoMult.get(); }
    public static double daVinciBlessingPerSkill() { return daVinciBlessingPerSkill.get(); }
    public static double daVinciBlessingCapPercent() { return daVinciBlessingCapPercent.get(); }
    public static boolean skillCopyProtectionEnabled() { return skillCopyProtectionEnabled.get(); }
    public static boolean plantRaceEnabled() { return plantRaceEnabled.get(); }
    public static boolean plantRaceSubordinateRestriction() { return plantRaceSubordinateRestriction.get(); }
    public static double plantRaceFireVulnerability() { return plantRaceFireVulnerability.get(); }
    public static double plantRaceMaxDamageReduction() { return plantRaceMaxDamageReduction.get(); }
    public static int plantSoloTrialSubordinateRadius() { return plantSoloTrialSubordinateRadius.get(); }
    public static PlantStageStats plantRaceStats(String stage) { return plantStageStats.get(stage); }
    public static PlantEvolutionCost plantRaceEvolutionCost(String stage) { return plantEvolutionCosts.get(stage); }

    // --- plant_race.skills ---
    public static boolean plantSkillEnabled(String skill) {
        ModConfigSpec.BooleanValue v = plantSkillToggles.get(skill);
        return v == null || v.get();
    }
    public static int plantPhotoIntervalTicks() {
        return (int) Math.round(plantPhotoIntervalSeconds.get() * 20);
    }
    public static int plantPhotoHunger() { return (int) Math.round(plantPhotoHunger.get()); }
    public static float plantPhotoSaturation() { return plantPhotoSaturation.get().floatValue(); }
    public static double plantPhotoMagicule() { return plantPhotoMagicule.get(); }
    public static float plantPhotoHealth() { return plantPhotoHealth.get().floatValue(); }
    public static double plantPhotoMasteryBonus() { return plantPhotoMasteryBonus.get(); }
    public static double plantBarkSkinMasteryBonus() { return plantBarkSkinMasteryBonus.get(); }
    public static double plantDeepRootsMasteryBonus() { return plantDeepRootsMasteryBonus.get(); }
    public static double plantBarkSkinReduction(String stage) {
        ModConfigSpec.DoubleValue v = plantBarkSkinReduction.get(stage);
        return v == null ? 0.0 : v.get();
    }
    public static int plantRootsRampTicks() {
        return (int) Math.round(plantRootsRampSeconds.get() * 20);
    }
    public static int plantRootsDecayTicks() {
        return (int) Math.round(plantRootsDecaySeconds.get() * 20);
    }
    public static int plantRootsPulseTicks() {
        return (int) Math.round(plantRootsPulseSeconds.get() * 20);
    }
    public static float plantRootsRegen() { return plantRootsRegen.get().floatValue(); }
    public static double plantDeepRootsReduction(String stage) {
        ModConfigSpec.DoubleValue v = plantDeepRootsReduction.get(stage);
        return v == null ? 0.0 : v.get();
    }
    public static int plantVerdantRadius() { return plantVerdantRadius.get(); }
    public static int plantVerdantMasteryRadiusBonus() { return plantVerdantMasteryRadiusBonus.get(); }
    public static int plantVerdantGrowthTargets() { return plantVerdantGrowthTargets.get(); }
    public static int plantVerdantGrowthTargetsMasteryBonus() { return plantVerdantGrowthTargetsMasteryBonus.get(); }
    public static int plantVerdantGrowthTicks() { return plantVerdantGrowthTicks.get(); }
    public static double plantVerdantGrowthMasteryBonus() { return plantVerdantGrowthMasteryBonus.get(); }
    public static int plantTreeLightIntervalTicks() {
        return (int) Math.round(plantTreeLightIntervalSeconds.get() * 20);
    }
    public static int plantTreeLightHunger() { return (int) Math.round(plantTreeLightHunger.get()); }
    public static float plantTreeLightSaturation() { return plantTreeLightSaturation.get().floatValue(); }
    public static float plantTreeLightHealth() { return plantTreeLightHealth.get().floatValue(); }
    public static double plantTreeLightMagicule() { return plantTreeLightMagicule.get(); }
    public static double plantTreeLightSunlightMultiplier() { return plantTreeLightSunlightMultiplier.get(); }
    public static double plantTreeLightMasteryBonus() { return plantTreeLightMasteryBonus.get(); }
    public static int plantRootFormTicks() {
        return (int) Math.round(plantRootFormSeconds.get() * 20);
    }
    public static int plantRootDecayTicks() {
        return (int) Math.round(plantRootDecaySeconds.get() * 20);
    }
    public static int plantRootRadius() { return plantRootRadius.get(); }
    public static double plantRootMaxReduction() { return plantRootMaxReduction.get(); }
    public static int plantRootPulseTicks() {
        return (int) Math.round(plantRootPulseSeconds.get() * 20);
    }
    public static double plantRootDamageEpFactor() { return plantRootDamageEpFactor.get(); }
    public static double plantRootDamageCap() { return plantRootDamageCap.get(); }
    public static int plantRootSlowTicks() {
        return (int) Math.round(plantRootSlowSeconds.get() * 20);
    }
    public static double plantRootMasteryBonus() { return plantRootMasteryBonus.get(); }
    public static int plantRootMasteryRadiusBonus() { return plantRootMasteryRadiusBonus.get(); }
    public static long plantOneOnlyRevivalCooldownTicks() {
        return (long) Math.round(plantOneOnlyRevivalSeconds.get() * 20);
    }
    public static double plantOneOnlyRevivalCooldownMasteryReduction() {
        return plantOneOnlyRevivalCooldownReduction.get();
    }
    public static double plantSizeMinScale() { return plantSizeMinScale.get(); }
    public static double plantSizeMaxScale() { return plantSizeMaxScale.get(); }
    public static double plantSizeAdjustStep() { return plantSizeAdjustStep.get(); }
    public static boolean plantSizeStealthEnabled() { return plantSizeStealthEnabled.get(); }
    public static double plantSizeStealthRangeFactor() { return plantSizeStealthRangeFactor.get(); }
    public static long plantSizeMasteryCooldownTicks() {
        return (long) Math.round(plantSizeMasteryCooldownSeconds.get() * 20);
    }
    public static double plantSizeMasteryPoints() { return plantSizeMasteryPoints.get(); }
    public static double plantJumpStrengthBonus() { return plantJumpStrengthBonus.get(); }

    /**
     * Raw toggle behind a feature key (ignores cross-feature dependencies
     * like potions requiring the skill crop). Null for unknown keys.
     */
    private static ModConfigSpec.BooleanValue featureToggle(String feature) {
        if (feature == null) {
            return null;
        }
        if (feature.startsWith("crop:")) {
            CropSettings s = crops.get(feature.substring(5));
            return s == null ? null : s.enabled();
        }
        if (feature.startsWith("potion:")) {
            SkillPotionItem.Kind kind = SkillPotionItem.Kind.byName(feature.substring(7));
            return kind == null ? null : potionEnabled.get(kind);
        }
        if (feature.startsWith("life_bottle:")) {
            String name = feature.substring(12).toUpperCase(java.util.Locale.ROOT);
            for (LifeBottleItem.Type type : LifeBottleItem.Type.values()) {
                if (type.name().equals(name)) {
                    return lifeBottleEnabled.get(type);
                }
            }
            return null;
        }
        return switch (feature) {
            case "paxels" -> paxelsEnabled;
            case "hihiirokane_bottle" -> hihiirokaneBottleEnabled;
            case "ore_sense" -> oreSenseEnabled;
            case "prodigy" -> prodigyEnabled;
            case "undertow" -> undertowEnabled;
            case "da_vinci" -> daVinciEnabled;
            case "plant_race" -> plantRaceEnabled;
            case "growth_accelerator", "growth_core" -> growthAcceleratorEnabled;
            case "magicium_gear" -> magiciumGearEnabled;
            default -> null;
        };
    }

    /** Spec default for a feature key; null for unknown keys. */
    public static Boolean featureDefault(String feature) {
        return featureDefaults.get(feature);
    }

    /** Persists runtime changes (e.g. /tensuraagriculture config set) to disk. */
    public static void saveConfig() {
        SPEC.save();
    }

    /** Sets a feature toggle at runtime; persists to the config file. */
    public static boolean setFeatureEnabled(String feature, boolean value) {
        ModConfigSpec.BooleanValue v = featureToggle(feature);
        if (v == null) {
            return false;
        }
        v.set(value);
        return true;
    }

    /** Every settable feature key, for command suggestions/listing. */
    public static java.util.List<String> featureKeys() {
        java.util.List<String> keys = new java.util.ArrayList<>();
        for (String name : crops.keySet()) {
            keys.add("crop:" + name);
        }
        for (SkillPotionItem.Kind kind : SkillPotionItem.Kind.values()) {
            keys.add("potion:" + kind.configName());
        }
        for (LifeBottleItem.Type type : LifeBottleItem.Type.values()) {
            keys.add("life_bottle:" + type.name().toLowerCase(java.util.Locale.ROOT));
        }
        keys.add("paxels");
        keys.add("hihiirokane_bottle");
        keys.add("ore_sense");
        keys.add("prodigy");
        keys.add("undertow");
        keys.add("da_vinci");
        keys.add("plant_race");
        keys.add("growth_accelerator");
        keys.add("magicium_gear");
        return keys;
    }

    /**
     * Feature key used by the tensuraagriculture:feature_enabled recipe
     * condition and internal checks. Returns false for unknown keys.
     */
    public static boolean isFeatureEnabled(String feature) {
        if (feature == null) {
            return false;
        }
        if (feature.startsWith("crop:")) {
            return cropEnabled(feature.substring(5));
        }
        if (feature.startsWith("potion:")) {
            SkillPotionItem.Kind kind = SkillPotionItem.Kind.byName(feature.substring(7));
            return kind != null && potionEnabled(kind);
        }
        if (feature.startsWith("life_bottle:")) {
            String name = feature.substring(12).toUpperCase(java.util.Locale.ROOT);
            for (LifeBottleItem.Type type : LifeBottleItem.Type.values()) {
                if (type.name().equals(name)) {
                    return lifeBottleEnabled(type);
                }
            }
            return false;
        }
        ModConfigSpec.BooleanValue v = featureToggle(feature);
        return v != null && v.get();
    }

    static final ModConfigSpec SPEC = BUILDER.build();
}
