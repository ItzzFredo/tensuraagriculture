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
                    && !type.equals("capstone_scholar")) {
                continue;
            }
            JsonObject p = n.params();
            double pct = masteryPercentFor(n);
            if (pct == 0) {
                continue;
            }
            String scope = p.has("scope") ? p.get("scope").getAsString() : "all";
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

        // Melee damage % — damage_percent nodes are scoped; only "melee"
        // applies to the vanilla attack attribute (magic scope is applied
        // in the damage event where the damage type is known).
        double meleePct = 0;
        for (ProdigyNode n : nodesOfType(player, "damage_percent")) {
            String scope = n.params().has("scope") ? n.params().get("scope").getAsString() : "melee";
            if (scope.equals("melee")) {
                meleePct += n.params().get("percent").getAsDouble();
            }
        }
        applyPercent(player, Attributes.ATTACK_DAMAGE, "melee_damage", meleePct);

        // Attack speed (warrior_duelist). Crit chance is applied in combat events.
        applyPercent(player, Attributes.ATTACK_SPEED, "attack_speed",
                sumParam(player, "attack_speed_crit", "speed"));

        // Magic resistance (warrior_arcane_armor) + all-resistance nodes map to
        // TensuraAttributes.MAGIC_RESISTANCE where applicable.
        applyPercent(player, TensuraAttributes.MAGIC_RESISTANCE, "magic_resistance",
                sumParam(player, "magic_resistance", "percent"));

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
    }

    private static int countMasteredResistances(Player player) {
        SkillsProbe probe = new SkillsProbe();
        return probe.count(player);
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
        if (percent <= 0.0001) {
            inst.removeModifier(id);
            return;
        }
        inst.addOrReplacePermanentModifier(new AttributeModifier(id, percent / 100.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void clearAttributes(Player player) {
        for (String tag : new String[]{"max_hp", "melee_damage", "attack_speed", "crit",
                "magic_resistance", "max_aura", "aura_gain", "aura_regen", "magicule_regen"}) {
            removeTag(player, Attributes.MAX_HEALTH, tag);
        }
        removeTag(player, Attributes.ATTACK_DAMAGE, "melee_damage");
        removeTag(player, Attributes.ATTACK_DAMAGE, "crit");
        removeTag(player, Attributes.ATTACK_SPEED, "attack_speed");
        removeTag(player, TensuraAttributes.MAGIC_RESISTANCE, "magic_resistance");
        removeTag(player, TensuraAttributes.MAX_AURA, "max_aura");
        removeTag(player, TensuraAttributes.AURA_GAIN, "aura_gain");
        removeTag(player, TensuraAttributes.AURA_REGENERATION_MULTIPLIER, "aura_regen");
        removeTag(player, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER, "magicule_regen");
    }

    private static void removeTag(LivingEntity entity, Holder<Attribute> attribute, String tag) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst != null) {
            inst.removeModifier(ResourceLocation.fromNamespaceAndPath(
                    TensuraAgriculture.MODID, "prodigy_node_" + tag));
        }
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
