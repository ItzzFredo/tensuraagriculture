package com.example.tensuraagriculture.skill;

import java.util.HashMap;
import java.util.Map;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

/**
 * Da Vinci, Lord of Polymathy — the ultimate skill, evolved from Prodigy.
 * Obtained by maxing Prodigy mastery, being a True Demon Lord or True
 * Hero, and optionally paying a magicule cost (config-gated, off by default). Prodigy is NOT consumed.
 *
 * Toggle-on passive kit (all values configurable under [da_vinci]):
 * - Grand Learning: huge ABILITY_MASTERY_GAIN / ABILITY_LEARNING_GAIN.
 * - Efficient Genius: reduced magic cost + faster chant speed.
 * - Polymath's Fortune: EP/aura gain and regeneration boosts.
 * - Omniscience: boosted analysis level/distance.
 * - Polymath's Blessing: +EP gain per mastered skill (collector bonus).
 * Eureka (mastery echo) and Adaptive Intellect (instant resistance
 * lessons) live in DaVinciEvents.
 */
public class DaVinciSkill extends Skill {
    public static final ResourceLocation DA_VINCI_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "da_vinci");

    private static final Map<String, ResourceLocation> MOD_IDS = new HashMap<>();
    static {
        String[] names = {"mastery_gain", "learning_gain", "magic_cost",
                "chant_speed", "magicule_gain", "aura_gain",
                "magicule_regen", "aura_regen", "analysis_level",
                "analysis_distance", "melee_dodge", "projectile_dodge"};
        for (String n : names) {
            MOD_IDS.put(n, ResourceLocation.fromNamespaceAndPath(
                    TensuraAgriculture.MODID, "da_vinci_" + n));
        }
    }

    public DaVinciSkill() {
        super(SkillType.ULTIMATE);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(
                TensuraAgriculture.MODID, "textures/skill/ultimate/da_vinci.png");
    }

    /**
     * Da Vinci is the evolution of the Prodigy path — it only functions
     * while BOTH feature flags are enabled. Disabling Prodigy disables
     * Da Vinci everywhere (acquisition, mastery, passives, procs).
     */
    public static boolean enabled() {
        return Config.daVinciEnabled() && Config.prodigyEnabled();
    }

    // --- Acquisition ---

    @Override
    public boolean checkAcquiringRequirement(Player player, double magicule) {
        if (!enabled()) {
            return false;
        }
        // Prodigy must be learned and at max mastery.
        boolean prodigyMaxed = SkillAPI.getSkillsFrom(player)
                .getSkill(ProdigySkill.PRODIGY_ID)
                .map(inst -> inst.isMastered(player))
                .orElse(false);
        if (!prodigyMaxed) {
            return false;
        }
        // True Demon Lord or True Hero (Haki awakening flags).
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        return existence.isTrueDemonLord() || existence.isTrueHero();
    }

    @Override
    public boolean canLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        return enabled() && super.canLearnSkill(instance, entity);
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return Config.daVinciRequireEpCost() ? Config.daVinciAcquireEpCost() : 0.0;
    }

    @Override
    public double getLearningPointRequirement(ManasSkillInstance instance,
            LivingEntity entity, int mode) {
        return 0.0;
    }

    // --- Mode (no tree — single passive stance) ---

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 1;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return 0;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return "polymath";
    }

    @Override
    public net.minecraft.network.chat.Component getModeName(ManasSkillInstance instance, int mode) {
        return net.minecraft.network.chat.Component.translatable(
                "tensuraagriculture.skill.da_vinci.mode.polymath");
    }

    // --- Toggle lifecycle ---

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return true;
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isToggled();
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        applyPassives(instance, entity);
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        removePassives(entity);
    }

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        if (instance.isToggled()) {
            applyPassives(instance, entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        removePassives(entity);
        super.onForgetSkill(instance, entity);
    }

    @Override
    public void onRespawn(ManasSkillInstance instance, net.minecraft.server.level.ServerPlayer player,
            boolean alive) {
        super.onRespawn(instance, player, alive);
        if (instance.isToggled()) {
            applyPassives(instance, player);
        }
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        // Mastery accrues while toggled on, on Tensura's standard cadence
        // (same as Undertow/Ore Sense and Tensura's own passive skills).
        var tag = instance.getOrCreateTag();
        int ticks = tag.getInt("da_vinci_mastery_ticks") + 1;
        tag.putInt("da_vinci_mastery_ticks", ticks);
        if (instance.isToggled() && enabled()
                && ticks % BASE_CONFIG.Mastery.masteryActivateTime == 0) {
            instance.addMasteryPoint(player);
        }
        // Refresh passives ~once per second (Polymath's Blessing count
        // and config changes are picked up here).
        long now = player.level().getGameTime();
        if (now - tag.getLong("da_vinci_tick") < 20) {
            return;
        }
        tag.putLong("da_vinci_tick", now);
        instance.markDirty();
        // Always refresh: applyPassives removes the modifiers itself when
        // the skill is toggled off or the feature flags got disabled, so
        // bonuses can't linger after da_vinci/prodigy is turned off.
        applyPassives(instance, player);
    }

    // --- Passive attribute management ---

    /** Re-applies toggle passives (e.g. after Da Vinci's own mastery grows). */
    public static void refreshPassives(Player player) {
        SkillAPI.getSkillsFrom(player).getSkill(DA_VINCI_ID).ifPresent(inst -> {
            if (inst.isToggled() && enabled()) {
                applyPassives(inst, player);
            }
        });
    }

    private static void applyPassives(ManasSkillInstance instance, LivingEntity entity) {
        if (!instance.isToggled() || !enabled()) {
            removePassives(entity);
            return;
        }
        // Grand Learning — both gains scale with Da Vinci's own mastery.
        double masteryScale = daVinciMasteryFraction(
                entity instanceof Player p ? p : null);
        setModifier(entity, TensuraAttributes.ABILITY_MASTERY_GAIN,
                mod("mastery_gain"),
                Config.daVinciMasteryGainBonus()
                        + Config.daVinciMasteryGainMasteryBonus() * masteryScale);
        setModifier(entity, TensuraAttributes.ABILITY_LEARNING_GAIN,
                mod("learning_gain"),
                Config.daVinciLearningGainBonus() + learningSpeedBonus(entity));
        // Efficient Genius
        setModifier(entity, TensuraAttributes.MAGIC_COST_MULTIPLIER,
                mod("magic_cost"), -Config.daVinciMagicCostReduction());
        setModifier(entity, TensuraAttributes.CHANT_SPEED,
                mod("chant_speed"), Config.daVinciChantSpeedBonus());
        // Polymath's Fortune (+ Polymath's Blessing on EP gain)
        double blessing = 0.0;
        if (entity instanceof Player p) {
            int mastered = 0;
            for (ManasSkillInstance s : SkillAPI.getSkillsFrom(p).getLearnedSkills()) {
                if (s.isMastered(p)) {
                    mastered++;
                }
            }
            blessing = Math.min(Config.daVinciBlessingCapPercent(),
                    mastered * Config.daVinciBlessingPerSkill());
        }
        setModifier(entity, TensuraAttributes.MAGICULE_GAIN,
                mod("magicule_gain"),
                Config.daVinciMagiculeGainPercent() + blessing);
        setModifier(entity, TensuraAttributes.AURA_GAIN,
                mod("aura_gain"), Config.daVinciAuraGainPercent());
        setModifier(entity, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER,
                mod("magicule_regen"), Config.daVinciMagiculeRegenBonus());
        setModifier(entity, TensuraAttributes.AURA_REGENERATION_MULTIPLIER,
                mod("aura_regen"), Config.daVinciAuraRegenBonus());
        // Omniscience
        setModifier(entity, TensuraAttributes.ANALYSIS_LEVEL,
                mod("analysis_level"), Config.daVinciAnalysisLevelBonus());
        setModifier(entity, TensuraAttributes.ANALYSIS_DISTANCE,
                mod("analysis_distance"), Config.daVinciAnalysisDistanceBonus());
        // Auto-dodge
        setModifier(entity, TensuraAttributes.AUTO_MELEE_DODGE_CHANCE,
                mod("melee_dodge"), Config.daVinciDodgeChanceBonus());
        setModifier(entity, TensuraAttributes.AUTO_PROJECTILE_DODGE_CHANCE,
                mod("projectile_dodge"), Config.daVinciDodgeChanceBonus());
    }

    /**
     * Learning speed scales with Da Vinci's own mastery: the configured
     * base plus up to {@code learning_speed_mastery_bonus} more at max
     * mastery (+5 -> +10 by default).
     */
    private static double learningSpeedBonus(LivingEntity entity) {
        double bonus = Config.daVinciLearningSpeedBonus();
        if (!(entity instanceof Player p)) {
            return bonus;
        }
        return bonus + Config.daVinciLearningSpeedMasteryBonus()
                * daVinciMasteryFraction(p);
    }

    private static double daVinciMasteryFraction(Player player) {
        if (player == null) {
            return 0.0;
        }
        return SkillAPI.getSkillsFrom(player).getSkill(DA_VINCI_ID)
                .map(inst -> {
                    int max = inst.getMaxMastery();
                    if (max <= 0) {
                        return inst.getMastery() >= 0 ? 1.0 : 0.0;
                    }
                    return Math.min(1.0, Math.max(0.0, inst.getMastery() / max));
                })
                .orElse(0.0);
    }

    /**
     * Grand Learning must not accelerate Da Vinci's own mastery — same
     * self-exclusion Prodigy uses for Quick Study.
     */
    @Override
    protected double getDefaultMasteryIncrement(ManasSkillInstance instance,
            LivingEntity entity, int mode) {
        double increment = super.getDefaultMasteryIncrement(instance, entity, mode);
        if (DA_VINCI_ID.equals(instance.getSkillId())) {
            AttributeInstance attr = entity.getAttribute(TensuraAttributes.ABILITY_MASTERY_GAIN);
            if (attr != null) {
                AttributeModifier mod = attr.getModifier(mod("mastery_gain"));
                if (mod != null) {
                    increment = Math.max(0.0, increment - mod.amount());
                }
            }
        }
        return increment;
    }

    private static void removePassives(LivingEntity entity) {
        for (ResourceLocation id : MOD_IDS.values()) {
            removeEverywhere(entity, id);
        }
    }

    /** Removes our modifier id from every attribute we may have touched. */
    private static void removeEverywhere(LivingEntity entity, ResourceLocation id) {
        removeModifier(entity, TensuraAttributes.ABILITY_MASTERY_GAIN, id);
        removeModifier(entity, TensuraAttributes.ABILITY_LEARNING_GAIN, id);
        removeModifier(entity, TensuraAttributes.MAGIC_COST_MULTIPLIER, id);
        removeModifier(entity, TensuraAttributes.CHANT_SPEED, id);
        removeModifier(entity, TensuraAttributes.MAGICULE_GAIN, id);
        removeModifier(entity, TensuraAttributes.AURA_GAIN, id);
        removeModifier(entity, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER, id);
        removeModifier(entity, TensuraAttributes.AURA_REGENERATION_MULTIPLIER, id);
        removeModifier(entity, TensuraAttributes.ANALYSIS_LEVEL, id);
        removeModifier(entity, TensuraAttributes.ANALYSIS_DISTANCE, id);
        removeModifier(entity, TensuraAttributes.AUTO_MELEE_DODGE_CHANCE, id);
        removeModifier(entity, TensuraAttributes.AUTO_PROJECTILE_DODGE_CHANCE, id);
    }

    private static ResourceLocation mod(String name) {
        return MOD_IDS.get(name);
    }

    private static void setModifier(LivingEntity entity, Holder<Attribute> attribute,
            ResourceLocation id, double amount) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (Math.abs(amount) <= 0.0001) {
            inst.removeModifier(id);
            return;
        }
        inst.addOrReplacePermanentModifier(new AttributeModifier(id, amount,
                AttributeModifier.Operation.ADD_VALUE));
    }

    private static void removeModifier(LivingEntity entity, Holder<Attribute> attribute,
            ResourceLocation id) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst != null) {
            inst.removeModifier(id);
        }
    }

    @Override
    public String toString() {
        return "DaVinciSkill";
    }
}
