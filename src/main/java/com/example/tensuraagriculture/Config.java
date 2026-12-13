package com.example.tensuraagriculture;

import java.util.LinkedHashMap;
import java.util.Map;

import net.neoforged.neoforge.common.ModConfigSpec;

// Per-crop balancing settings. Each crop gets an "enabled" toggle, a growth
// tier (which also sets the seed recipe's essence cost) and the material item
// used in the seed crafting recipe.
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public record CropSettings(
            ModConfigSpec.BooleanValue enabled,
            ModConfigSpec.ConfigValue<String> tier,
            ModConfigSpec.ConfigValue<String> material) {}

    public static final Map<String, CropSettings> crops = new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.ConfigValue<String>> skillPotionCatalysts = new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.ConfigValue<java.util.List<? extends String>>> skillPotionBlacklists = new LinkedHashMap<>();

    static {
        BUILDER.push("crops");
        for (TensuraCrops.CropDefBase def : TensuraCrops.allDefs()) {
            BUILDER.push(def.name());
            var enabled = BUILDER
                    .comment("Set to false to disable the '" + def.name() + "' crop entirely.")
                    .define("enabled", !TensuraCrops.DEFAULT_DISABLED.contains(def.name()));
            var tier = BUILDER
                    .comment("Growth tier and seed recipe essence cost. One of: elemental, 1, 2, 3, 4, 5")
                    .define("tier", def.tier().getName());
            var material = BUILDER
                    .comment("Seed ingredient: item id, '#tag' for an item tag, or 'soul:' + entity id(s joined by '+') for mob crops.")
                    .define("material", def.material());
            crops.put(def.name(), new CropSettings(enabled, tier, material));
            BUILDER.pop();
        }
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
    }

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
    private static ModConfigSpec.ConfigValue<String> skillPotionDuplicateMode;
    private static ModConfigSpec.DoubleValue skillPotionMasteryPercent;
    private static ModConfigSpec.ConfigValue<java.util.List<? extends String>> skillPotionWeights;
    private static ModConfigSpec.ConfigValue<java.util.List<? extends String>> skillPotionForeign;
    private static ModConfigSpec.IntValue spiritLesserWeight;
    private static ModConfigSpec.IntValue spiritMediumWeight;
    private static ModConfigSpec.IntValue spiritGreaterWeight;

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
    public static java.util.List<? extends String> skillPotionBlacklist(String kind) {
        var v = skillPotionBlacklists.get(kind);
        return v == null ? java.util.List.of() : v.get();
    }

    static final ModConfigSpec SPEC = BUILDER.build();
}
