package com.example.tensuraagriculture.prodigy;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.skill.prodigy.ProdigyNode;
import com.example.tensuraagriculture.skill.prodigy.ProdigyTree;
import com.google.gson.JsonObject;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.battlewill.Battlewill;
import io.github.manasmods.tensura.ability.magic.Magic;
import io.github.manasmods.tensura.ability.skill.resist.ResistSkill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Aggregates effects granted by unlocked Prodigy talent-tree nodes.
 *
 * Node effects fall into three implementation styles:
 *  - attribute modifiers, recomputed by {@link #refreshAttributes}
 *  - event-time math (mastery/learning/damage), queried by ProdigyEvents
 *  - branch mechanics (vein miner, mentor auras, ...) handled per branch
 */
public final class ProdigyEffects {
    private static final String MOD_PREFIX = TensuraAgriculture.MODID + ":prodigy_node_";

    /**
     * Tensura resistance attributes. Their value is a damage-taken
     * multiplier subtracted as {@code damage -= damage * value}
     * (1.0 = immune, base 0), so bonuses must be flat ADD_VALUE
     * amounts, not percent multipliers.
     */
    public static final List<Holder<Attribute>> RESISTANCE_ATTRIBUTES = List.of(
            TensuraAttributes.MAGIC_RESISTANCE,
            TensuraAttributes.EARTH_RESISTANCE,
            TensuraAttributes.DARKNESS_RESISTANCE,
            TensuraAttributes.FLAME_RESISTANCE,
            TensuraAttributes.LIGHT_RESISTANCE,
            TensuraAttributes.SPACE_RESISTANCE,
            TensuraAttributes.WATER_RESISTANCE,
            TensuraAttributes.WIND_RESISTANCE);

    private ProdigyEffects() {}

    // ---------- node queries ----------

    public static boolean hasNode(LivingEntity entity, String nodeId) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        return ProdigyData.isNodeUnlocked(player, nodeId);
    }

    public static boolean hasNodeType(LivingEntity entity, String effectType) {
        for (ProdigyNode n : unlockedNodes(entity)) {
            if (n.effectType().equals(effectType)) {
                return true;
            }
        }
        return false;
    }

    /** Sum of a numeric param across all unlocked nodes of the given type. */
    public static double sumParam(LivingEntity entity, String effectType, String param) {
        double total = 0;
        for (ProdigyNode n : unlockedNodes(entity)) {
            if (!n.effectType().equals(effectType)) {
                continue;
            }
            JsonObject p = n.params();
            if (p.has(param)) {
                total += p.get(param).getAsDouble();
            }
        }
        return total;
    }

    /** All unlocked, enabled nodes for this entity (empty for non-players). */
    public static List<ProdigyNode> unlockedNodes(LivingEntity entity) {
        List<ProdigyNode> out = new ArrayList<>();
        if (!(entity instanceof Player player)) {
            return out;
        }
        for (String id : ProdigyData.unlockedNodes(player)) {
            ProdigyNode n = ProdigyTree.get(id);
            if (n != null && n.enabled()) {
                out.add(n);
            }
        }
        return out;
    }

    public static List<ProdigyNode> nodesOfType(LivingEntity entity, String effectType) {
        List<ProdigyNode> out = new ArrayList<>();
        for (ProdigyNode n : unlockedNodes(entity)) {
            if (n.effectType().equals(effectType)) {
                out.add(n);
            }
        }
        return out;
    }

    // ---------- Scholar: mastery & learning ----------

    /**
     * Scope-aware mastery bonus (percent) for a skill about to gain mastery.
     * Returns e.g. 10.0 for +10%. Scope matching: "all" always applies;
     * "magic"/"spiritual"/"battlewill"/"resistance" match the skill class;
     * "low_mastery" nodes are handled separately via {@link #lowMasteryBonus}.
     */
    public static double masteryBonusPercent(LivingEntity entity, ManasSkillInstance instance) {
        return masteryBonusPercent(entity, instance, true);
    }

    /**
     * @param includeAll when false, scope-"all" nodes are skipped — used by
     *        the SKILL_MASTERY event handler, where the global bonus already
     *        rides the ABILITY_MASTERY_GAIN attribute.
     */
    public static double masteryBonusPercent(LivingEntity entity, ManasSkillInstance instance,
            boolean includeAll) {
        if (!(entity instanceof Player)) {
            return 0;
        }
        ManasSkill skill = instance.getSkill();
        double total = 0;
        for (ProdigyNode n : unlockedNodes(entity)) {
            String type = n.effectType();
            if (!type.equals("mastery_gain") && !type.equals("mastery_and_learning")
                    && !type.equals("capstone_scholar")
                    && !type.equals("capstone_warrior")) {
                continue;
            }
            JsonObject p = n.params();
            double pct = masteryPercentFor(n);
            if (pct == 0) {
                continue;
            }
            // capstone_warrior's mastery bonus is battlewill-scoped.
            String scope = type.equals("capstone_warrior") ? "battlewill"
                    : p.has("scope") ? p.get("scope").getAsString() : "all";
            if ((!includeAll && scope.equals("all"))
                    || (!scope.equals("all") && !scopeMatches(scope, skill, instance))) {
                continue;
            }
            total += pct;
        }
        return total;
    }

    private static double masteryPercentFor(ProdigyNode n) {
        return switch (n.effectType()) {
            case "mastery_gain" -> n.params().has("percent") ? n.params().get("percent").getAsDouble() : 0;
            case "mastery_and_learning" -> n.params().has("mastery_percent")
                    ? n.params().get("mastery_percent").getAsDouble() : 0;
            case "capstone_scholar" -> n.params().has("mastery")
                    ? n.params().get("mastery").getAsDouble() : 0;
            case "capstone_warrior" -> n.params().has("mastery")
                    ? n.params().get("mastery").getAsDouble() : 0;
            default -> 0;
        };
    }

    private static boolean scopeMatches(String scope, ManasSkill skill, ManasSkillInstance instance) {
        if (skill == null) {
            return false;
        }
        return switch (scope) {
            case "magic" -> skill instanceof Magic;
            case "spiritual" -> skill instanceof Magic m
                    && m.getType() == Magic.MagicType.SPIRITUAL;
            case "battlewill" -> skill instanceof Battlewill;
            case "resistance" -> skill instanceof ResistSkill;
            default -> false;
        };
    }

    /** Extra mastery % for skills below 50% mastery (Deep Study). */
    public static double lowMasteryBonusPercent(LivingEntity entity, ManasSkillInstance instance) {
        double pct = sumParamFiltered(entity, "mastery_gain_low");
        int max = instance.getMaxMastery();
        if (max <= 0 || instance.getMastery() < 0) {
            return 0; // still learning — mastery bonus doesn't apply yet
        }
        return instance.getMastery() / max < 0.5 ? pct : 0;
    }

    private static double sumParamFiltered(LivingEntity entity, String type) {
        double total = 0;
        for (ProdigyNode n : nodesOfType(entity, type)) {
            if (n.params().has("percent")) {
                total += n.params().get("percent").getAsDouble();
            }
        }
        return total;
    }

    /** Learning-speed bonus percent (negative requirement = faster learning). */
    public static double learningBonusPercent(LivingEntity entity, ManasSkillInstance instance) {
        ManasSkill skill = instance.getSkill();
        double total = 0;
        for (ProdigyNode n : unlockedNodes(entity)) {
            String type = n.effectType();
            if (!type.equals("learning_reduction") && !type.equals("mastery_and_learning")
                    && !type.equals("capstone_scholar")) {
                continue;
            }
            double pct;
            JsonObject p = n.params();
            switch (type) {
                case "learning_reduction" -> pct = p.has("percent") ? p.get("percent").getAsDouble() : 0;
                case "mastery_and_learning" -> {
                    String scope = p.has("scope") ? p.get("scope").getAsString() : "all";
                    if (!scope.equals("all") && !scopeMatches(scope, skill, instance)) {
                        continue;
                    }
                    pct = p.has("learning_percent") ? Math.abs(p.get("learning_percent").getAsDouble()) : 0;
                }
                case "capstone_scholar" -> pct = p.has("learning") ? Math.abs(p.get("learning").getAsDouble()) : 0;
                default -> pct = 0;
            }
            // learning_percent is stored negative in JSON (e.g. -10); magnitude is the bonus.
            if (pct < 0) {
                pct = -pct;
            }
            total += pct;
        }
        return total;
    }

    /** Eureka: chance (percent) and burst size (percent) on mastery gain. */
    public static double eurekaChancePercent(LivingEntity entity) {
        double chance = 0;
        for (ProdigyNode n : nodesOfType(entity, "eureka")) {
            if (n.params().has("chance")) {
                chance += n.params().get("chance").getAsDouble();
            }
        }
        for (ProdigyNode n : nodesOfType(entity, "capstone_scholar")) {
            if (n.params().has("eureka")) {
                chance += n.params().get("eureka").getAsDouble();
            }
        }
        return chance;
    }

    public static double eurekaBurstPercent(LivingEntity entity) {
        double burst = 0;
        for (ProdigyNode n : nodesOfType(entity, "eureka")) {
            if (n.params().has("burst")) {
                burst += n.params().get("burst").getAsDouble();
            }
        }
        return burst;
    }

    // ---------- legacy stubs used by ProdigySkill passives ----------

    /**
     * Global (scope-"all") mastery multiplier from nodes, on top of
     * Quick Study's core 4x-8x curve. 1.0 = no bonus.
     */
    public static double nodeMasteryMultiplier(LivingEntity entity) {
        if (!(entity instanceof Player)) {
            return 1.0;
        }
        double pct = 0;
        for (ProdigyNode n : unlockedNodes(entity)) {
            if (!n.effectType().equals("mastery_gain") && !n.effectType().equals("capstone_scholar")) {
                continue;
            }
            JsonObject p = n.params();
            String scope = p.has("scope") ? p.get("scope").getAsString() : "all";
            if (!scope.equals("all")) {
                continue;
            }
            pct += masteryPercentFor(n);
        }
        return 1.0 + pct / 100.0;
    }

    /** Flat learn-point bonus added on top of Head Start (currently unused by nodes). */
    public static double nodeLearningBonus(LivingEntity entity) {
        return 0.0;
    }

    // ---------- attribute-mapped node effects ----------

    /** Recomputes every attribute-driven node effect. Call on unlock/respec/login. */
    public static void refreshAttributes(Player player) {
        boolean active = Config.prodigyEnabled()
                && SkillAPI.getSkillsFrom(player).getSkill(
                        com.example.tensuraagriculture.skill.ProdigySkill.PRODIGY_ID)
                        .map(ManasSkillInstance::isToggled).orElse(false);
        if (!active) {
            clearAttributes(player);
            return;
        }
        List<ProdigyNode> nodes = unlockedNodes(player);

        // Max HP: survivor_hardy + survivor_scar_tissue (per mastered resistance).
        // NOTE: also includes a base "hp_per_resistance" count only — the
        // resistance count itself comes from mastered ResistSkills.
        double hpPct = sumParam(player, "max_hp", "percent")
                + countMasteredResistances(player) * sumParam(player, "hp_per_resistance", "hp");
        applyPercent(player, Attributes.MAX_HEALTH, "max_hp", hpPct);

        // Melee damage % is applied in the damage event instead
        // (outgoingDamageMultiplier), where the damage type is known —
        // putting it on ATTACK_DAMAGE too would double-dip every hit.
        // The removeModifier call cleans up modifiers granted before
        // this change; meleePct is no longer applied as an attribute.
        AttributeInstance atk = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.removeModifier(ResourceLocation.fromNamespaceAndPath(
                    TensuraAgriculture.MODID, "prodigy_node_melee_damage"));
        }

        // Attack speed (warrior_duelist). Crit chance is applied in combat events.
        applyPercent(player, Attributes.ATTACK_SPEED, "attack_speed",
                sumParam(player, "attack_speed_crit", "speed"));

        // Resistance attributes are damage multipliers (base 0, value
        // 1.0 = immune), so all-resistance bonuses are flat additions:
        // Iron Will +8%, Unbreakable +25%, Scar Tissue +2% per mastered
        // resistance, arcane armor's magic_resistance node.
        int resistCount = countMasteredResistances(player);
        double allResist = (sumParam(player, "resistance_bonus", "percent")
                + sumParam(player, "capstone_survivor", "resistance")
                + resistCount * sumParam(player, "hp_per_resistance", "resistance")) / 100.0;
        double magicResist = sumParam(player, "magic_resistance", "percent") / 100.0 + allResist;
        for (Holder<Attribute> attr : RESISTANCE_ATTRIBUTES) {
            applyFlat(player, attr, "all_resist",
                    attr == TensuraAttributes.MAGIC_RESISTANCE ? magicResist : allResist);
        }

        // Bulwark: -% resistance degradation (the player's own
        // degradation stat, which bypasses enemy magic interference).
        applyPercent(player, TensuraAttributes.RESISTANCE_DEGRADATION,
                "resist_degradation", -sumParam(player, "resistance_degradation", "percent"));

        // Aura flow: max aura + aura gain.
        applyPercent(player, TensuraAttributes.MAX_AURA, "max_aura",
                sumParam(player, "aura_flow", "max"));
        applyPercent(player, TensuraAttributes.AURA_GAIN, "aura_gain",
                sumParam(player, "aura_flow", "gain"));

        // Endurance: aura + magicule regen.
        applyPercent(player, TensuraAttributes.AURA_REGENERATION_MULTIPLIER, "aura_regen",
                sumParam(player, "regen_percent", "aura"));
        applyPercent(player, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER, "magicule_regen",
                sumParam(player, "regen_percent", "magicule"));

        // Berserker: -aura cost while below the HP threshold. Recomputed
        // ~once per second by the skill tick, so it tracks HP with a
        // small delay. aura_cost is stored negative (e.g. -20).
        double auraCostPct = 0;
        for (ProdigyNode n : nodesOfType(player, "berserker")) {
            JsonObject p = n.params();
            double threshold = p.has("threshold") ? p.get("threshold").getAsDouble() : 30;
            if (player.getHealth() / player.getMaxHealth() * 100.0 < threshold
                    && p.has("aura_cost")) {
                auraCostPct += p.get("aura_cost").getAsDouble();
            }
        }
        ResourceLocation auraCostId = ResourceLocation.fromNamespaceAndPath(
                TensuraAgriculture.MODID, "prodigy_node_aura_cost");
        AttributeInstance costInst = player.getAttribute(TensuraAttributes.MAGIC_COST_MULTIPLIER);
        if (costInst != null) {
            if (Math.abs(auraCostPct) < 0.0001) {
                costInst.removeModifier(auraCostId);
            } else {
                costInst.addOrReplacePermanentModifier(new AttributeModifier(auraCostId,
                        auraCostPct / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    private static int countMasteredResistances(Player player) {
        SkillsProbe probe = new SkillsProbe();
        return probe.count(player);
    }

    // ---------- Survivor: resistance effectiveness / nullification ----------

    /** Thick Skin etc.: bonus % effectiveness of the player's resistances. */
    public static double resistanceEffectivenessPercent(Player player) {
        return sumParam(player, "resistance_effectiveness", "percent");
    }

    /** Second Nature: % chance a resisted hit is fully nullified. */
    public static double nullificationChancePercent(Player player) {
        return sumParam(player, "nullification_chance", "percent");
    }

    /**
     * True when a MASTERED ResistSkill covers this damage source —
     * i.e. the hit is the kind the player's resistances reduce.
     */
    public static boolean isResistedByMastered(Player player, DamageSource source) {
        var storage = SkillAPI.getSkillsFrom(player);
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
            if (!(skill instanceof ResistSkill resist)
                    || resist.getResistType() != ResistSkill.ResistType.RESISTANCE) {
                continue;
            }
            var inst = storage.getSkill(skill.getRegistryName());
            if (inst.isEmpty() || !inst.get().isMastered(player)) {
                continue;
            }
            try {
                if (resist.isDamageResisted(player, source, inst.get())) {
                    return true;
                }
            } catch (RuntimeException ignored) {
                // Same guard as findMatchingResistance.
            }
        }
        return false;
    }

    /** Tiny helper kept separate so the skill-API calls stay in one place. */
    private static final class SkillsProbe {
        int count(Player player) {
            int n = 0;
            var storage = SkillAPI.getSkillsFrom(player);
            for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
                if (skill instanceof ResistSkill) {
                    var inst = storage.getSkill(skill.getRegistryName());
                    if (inst.isPresent() && inst.get().isMastered(player)) {
                        n++;
                    }
                }
            }
            return n;
        }
    }

    private static void applyPercent(LivingEntity entity, Holder<Attribute> attribute,
            String tag, double percent) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                TensuraAgriculture.MODID, "prodigy_node_" + tag);
        // abs() so legitimately negative percents (e.g. Bulwark's
        // resistance_degradation) apply instead of being treated as "clear".
        if (Math.abs(percent) <= 0.0001) {
            inst.removeModifier(id);
            return;
        }
        inst.addOrReplacePermanentModifier(new AttributeModifier(id, percent / 100.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void applyFlat(LivingEntity entity, Holder<Attribute> attribute,
            String tag, double value) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                TensuraAgriculture.MODID, "prodigy_node_" + tag);
        if (value <= 0.0001) {
            inst.removeModifier(id);
            return;
        }
        inst.addOrReplacePermanentModifier(new AttributeModifier(id, value,
                AttributeModifier.Operation.ADD_VALUE));
    }

    private static void clearAttributes(Player player) {
        for (String tag : new String[]{"max_hp", "melee_damage", "attack_speed", "crit",
                "max_aura", "aura_gain", "aura_regen", "magicule_regen"}) {
            removeTag(player, Attributes.MAX_HEALTH, tag);
        }
        removeTag(player, Attributes.ATTACK_DAMAGE, "melee_damage");
        removeTag(player, Attributes.ATTACK_DAMAGE, "crit");
        removeTag(player, Attributes.ATTACK_SPEED, "attack_speed");
        for (Holder<Attribute> attr : RESISTANCE_ATTRIBUTES) {
            removeTag(player, attr, "all_resist");
        }
        removeTag(player, TensuraAttributes.RESISTANCE_DEGRADATION, "resist_degradation");
        removeTag(player, TensuraAttributes.MAX_AURA, "max_aura");
        removeTag(player, TensuraAttributes.AURA_GAIN, "aura_gain");
        removeTag(player, TensuraAttributes.AURA_REGENERATION_MULTIPLIER, "aura_regen");
        removeTag(player, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER, "magicule_regen");
        removeTag(player, TensuraAttributes.MAGIC_COST_MULTIPLIER, "aura_cost");
    }

    private static void removeTag(LivingEntity entity, Holder<Attribute> attribute, String tag) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst != null) {
            inst.removeModifier(ResourceLocation.fromNamespaceAndPath(
                    TensuraAgriculture.MODID, "prodigy_node_" + tag));
        }
    }

    // ---------- Artisan ----------

    /**
     * Muscle Memory: records an artisan action ("mine"/"harvest") and
     * returns the stack count after the update. Returns 0 when the
     * player has no action_stacks node.
     */
    public static int recordArtisanAction(Player player, String action) {
        if (sumParam(player, "action_stacks", "percent") <= 0) {
            return 0;
        }
        int cap = (int) sumParam(player, "action_stacks", "cap");
        int capOverride = (int) sumParam(player, "capstone_artisan", "stack_cap");
        if (capOverride > 0) {
            cap = capOverride;
        }
        int window = (int) sumParam(player, "action_stacks", "window");
        return ProdigyData.recordArtisanAction(player, action,
                window > 0 ? window : 200, cap > 0 ? cap : 4);
    }

    /**
     * Multiplier from Muscle Memory stacks applied to artisan effect
     * magnitudes: 1 + stacks * percent / 100 (e.g. 4 stacks of +5% = 1.20).
     */
    public static double artisanStackMult(Player player) {
        double pct = sumParam(player, "action_stacks", "percent");
        if (pct <= 0) {
            return 1.0;
        }
        int cap = (int) sumParam(player, "action_stacks", "cap");
        int capOverride = (int) sumParam(player, "capstone_artisan", "stack_cap");
        if (capOverride > 0) {
            cap = capOverride;
        }
        int window = (int) sumParam(player, "action_stacks", "window");
        int stacks = ProdigyData.artisanStacks(player, window > 0 ? window : 200);
        if (cap > 0) {
            stacks = Math.min(stacks, cap);
        }
        return 1.0 + stacks * pct / 100.0;
    }

    /**
     * Strong Arm total mining-speed multiplier: 1 + percent/100 scaled by
     * Muscle Memory stacks. Computed server-side and synced to the client,
     * which drives break progress.
     */
    public static double miningSpeedMult(Player player) {
        double pct = sumParam(player, "mining_speed", "percent");
        if (pct <= 0) {
            return 1.0;
        }
        return 1.0 + pct / 100.0 * artisanStackMult(player);
    }

    /** Harvester node: +% Prodigy XP from the artisan (farming/mining) source. */
    public static double artisanXpBonusPercent(Player player) {
        double pct = 0;
        for (ProdigyNode n : nodesOfType(player, "xp_bonus")) {
            String src = n.params().has("source")
                    ? n.params().get("source").getAsString() : "artisan";
            if (src.equals("artisan") && n.params().has("percent")) {
                pct += n.params().get("percent").getAsDouble();
            }
        }
        return pct;
    }

    /** Effective fortune levels: Fortune's Touch + Master Hand bonus. */
    public static int fortuneLevels(Player player) {
        return (int) sumParam(player, "fortune", "amount")
                + (int) sumParam(player, "capstone_artisan", "fortune");
    }

    /** All ore block ids (normalized), for the Prospector reveal pulse. */
    public static List<String> allOreIds() {
        if (oreIds == null) {
            java.util.Set<String> ids = new java.util.LinkedHashSet<>();
            for (var holder : net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .holders().toList()) {
                if (com.example.tensuraagriculture.ore.OreSenseData
                        .isOreBlock(holder.value().defaultBlockState())) {
                    ids.add(com.example.tensuraagriculture.ore.OreSenseData.normalizeOreId(
                            holder.key().location().toString()));
                }
            }
            oreIds = List.copyOf(ids);
        }
        return oreIds;
    }

    private static List<String> oreIds;

    /**
     * ~1/second artisan aura ticks: Green Thumb crop growth and
     * Artificer's furnace fuel efficiency. Called from ProdigySkill.onTick.
     */
    public static void tickArtisanAuras(net.minecraft.server.level.ServerPlayer player) {
        var level = player.serverLevel();

        double growthPct = sumParam(player, "crop_growth_speed", "percent");
        if (growthPct > 0) {
            int radius = (int) sumParam(player, "crop_growth_speed", "radius");
            tickCropGrowth(level, player.blockPosition(), radius, growthPct);
        }

        double fuelPct = sumParam(player, "fuel_efficiency", "percent");
        if (fuelPct > 0) {
            int radius = (int) sumParam(player, "fuel_efficiency", "radius");
            tickFurnaceFuel(level, player.blockPosition(), radius, fuelPct);
        }
    }

    /**
     * Green Thumb: each crop in radius gets extra growth ticks at
     * +pct% of the vanilla random-tick rate (randomTickSpeed blocks per
     * section per tick -> ~rts*20/4096 ticks per crop per second).
     */
    private static void tickCropGrowth(net.minecraft.server.level.ServerLevel level,
            net.minecraft.core.BlockPos center, int radius, double pct) {
        if (radius <= 0) {
            return;
        }
        int rts = Math.max(0, level.getGameRules()
                .getInt(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING));
        double chance = pct / 100.0 * (rts * 20.0 / 4096.0);
        if (chance <= 0) {
            return;
        }
        var random = level.getRandom();
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
                if (random.nextDouble() < chance) {
                    state.randomTick(level, pos.immutable(), random);
                }
            }
        }
    }

    /**
     * Artificer: furnaces in radius get extra burn ticks once per second.
     * Adding {@code 20*pct/(100+pct)} ticks/sec slows consumption by pct%.
     */
    private static void tickFurnaceFuel(net.minecraft.server.level.ServerLevel level,
            net.minecraft.core.BlockPos center, int radius, double pct) {
        int add = (int) Math.round(20.0 * pct / (100.0 + pct));
        if (add <= 0 || radius <= 0) {
            return;
        }
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (level.getBlockEntity(pos)
                    instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity f) {
                var acc = (com.example.tensuraagriculture.mixin.prodigy
                        .AbstractFurnaceBlockEntityAccessor) f;
                int lit = acc.prodigy$getLitTime();
                int dur = acc.prodigy$getLitDuration();
                if (lit > 0 && dur > 0) {
                    acc.prodigy$setLitTime(Math.min(dur, lit + add));
                }
            }
        }
    }

    // ---------- Warrior ----------

    /**
     * Battle Momentum: records a melee hit and returns the stack count.
     * Window is fixed at 100 ticks (5s) between consecutive hits.
     */
    public static int recordCombatHit(Player player) {
        if (sumParam(player, "hit_stacks", "percent") <= 0) {
            return 0;
        }
        int cap = (int) sumParam(player, "hit_stacks", "cap");
        int capOverride = (int) sumParam(player, "capstone_warrior", "momentum_cap");
        if (capOverride > 0) {
            cap = capOverride;
        }
        return ProdigyData.recordCombatHit(player, player.level().getGameTime(),
                100, cap > 0 ? cap : 10);
    }

    /** Momentum damage bonus percent = stacks * percent. */
    public static double momentumDamagePercent(Player player) {
        int stacks = ProdigyData.combatStacks(player);
        return stacks * sumParam(player, "hit_stacks", "percent");
    }

    /** Bloodlust: +% damage scaling with missing HP, full bonus at cap% missing. */
    public static double missingHpDamagePercent(Player player) {
        double pct = sumParam(player, "missing_hp_damage", "percent");
        double cap = sumParam(player, "missing_hp_damage", "cap");
        if (pct <= 0 || cap <= 0) {
            return 0;
        }
        double missing = 1.0 - player.getHealth() / player.getMaxHealth();
        return pct * Math.min(1.0, missing / (cap / 100.0));
    }

    /** Berserker: +% damage while below the HP threshold. */
    public static double berserkerDamagePercent(Player player) {
        double pct = 0;
        for (ProdigyNode n : nodesOfType(player, "berserker")) {
            JsonObject p = n.params();
            double threshold = p.has("threshold") ? p.get("threshold").getAsDouble() : 30;
            if (player.getHealth() / player.getMaxHealth() * 100.0 < threshold
                    && p.has("damage")) {
                pct += p.get("damage").getAsDouble();
            }
        }
        return pct;
    }

    /** Executioner: +% damage against targets below the HP threshold. */
    public static double executePercent(Player player, LivingEntity target) {
        double pct = 0;
        for (ProdigyNode n : nodesOfType(player, "execute")) {
            JsonObject p = n.params();
            double threshold = p.has("threshold") ? p.get("threshold").getAsDouble() : 25;
            if (target.getHealth() / target.getMaxHealth() * 100.0 < threshold
                    && p.has("damage")) {
                pct += p.get("damage").getAsDouble();
            }
        }
        return pct;
    }

    /** Duelist: +% crit chance (rolled as bonus damage in combat). */
    public static double critChancePercent(Player player) {
        return sumParam(player, "attack_speed_crit", "crit");
    }

    /**
     * Spell Weave: called when the player deals Tensura magic damage.
     * Grants charges (1, or capstone weave_chains) for the next attack.
     */
    public static void triggerWeave(Player player) {
        if (sumParam(player, "next_attack_bonus", "percent") <= 0) {
            return;
        }
        long duration = (long) sumParam(player, "next_attack_bonus", "duration");
        int chains = (int) sumParam(player, "capstone_warrior", "weave_chains");
        ProdigyData.setWeave(player, player.level().getGameTime() + Math.max(20, duration),
                Math.max(1, chains));
    }

    /**
     * Spell Weave: consumes a charge if active and returns the damage
     * bonus percent (0 when unavailable).
     */
    public static double weaveDamagePercent(Player player) {
        if (sumParam(player, "next_attack_bonus", "percent") <= 0) {
            return 0;
        }
        if (!ProdigyData.consumeWeave(player, player.level().getGameTime())) {
            return 0;
        }
        return sumParam(player, "next_attack_bonus", "percent");
    }

    // ---------- lifecycle ----------

    /** Called when a node is purchased or respec happens. */
    public static void onNodeChanged(Player player) {
        refreshAttributes(player);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.example.tensuraagriculture.network.ProdigyNetwork.sendTreeState(sp);
        }
    }

    /** Called on login/respawn/toggle so attribute effects stay in sync. */
    public static void onPlayerTick(Player player) {
        refreshAttributes(player);
    }

    // ---------- combat math helpers (used by damage events) ----------

    /**
     * Bonus damage multiplier from Warrior/Mentor damage nodes for an
     * outgoing attack. {@code target} may be null.
     */
    public static double outgoingDamageMultiplier(Player attacker, LivingEntity target,
            boolean magicDamage) {
        double mult = 1.0;
        // Warrior: melee/magic scope damage_percent.
        for (ProdigyNode n : nodesOfType(attacker, "damage_percent")) {
            String scope = n.params().has("scope") ? n.params().get("scope").getAsString() : "melee";
            if ((scope.equals("melee") && !magicDamage) || (scope.equals("magic") && magicDamage)) {
                mult += n.params().get("percent").getAsDouble() / 100.0;
            }
        }
        // Mentor: pack tactics — +% per nearby ally.
        double perAlly = sumParam(attacker, "damage_per_ally", "percent");
        if (perAlly > 0) {
            int allies = countNearbyAllies(attacker, 12);
            int cap = (int) sumParam(attacker, "damage_per_ally", "cap");
            mult += perAlly / 100.0 * Math.min(allies, cap > 0 ? cap : allies);
        }
        return mult;
    }

    private static int countNearbyAllies(Player player, double radius) {
        int count = 0;
        double r2 = radius * radius;
        for (var e : player.level().getEntities(player,
                player.getBoundingBox().inflate(radius))) {
            if (e instanceof LivingEntity le && le != player
                    && (io.github.manasmods.tensura.util.SubordinateHelper.isAlly(player, le)
                            || io.github.manasmods.tensura.util.SubordinateHelper.isSubordinate(player, le)
                            || e instanceof Player)) {
                count++;
            }
        }
        return count;
    }

    /** Damage reduction multiplier for incoming hits (Survivor/Warrior nodes). */
    public static double incomingDamageMultiplier(Player player) {
        double mult = 1.0;
        double hpFrac = player.getHealth() / player.getMaxHealth();
        // Tenacious: +% reduction below threshold.
        for (ProdigyNode n : nodesOfType(player, "damage_reduction_low_hp")) {
            double threshold = n.params().has("threshold") ? n.params().get("threshold").getAsDouble() : 0.5;
            if (hpFrac < threshold) {
                mult -= n.params().get("percent").getAsDouble() / 100.0;
            }
        }
        // Berserker is outgoing-only; Unbreakable reflect handled separately.
        return Math.max(0.0, mult);
    }
}
