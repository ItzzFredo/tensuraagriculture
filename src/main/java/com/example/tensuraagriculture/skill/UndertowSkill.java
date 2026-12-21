package com.example.tensuraagriculture.skill;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Undertow — an EXTRA skill gated behind a large EP pool. Once the
 * player holds {@code undertow_unlock_ep} magicule it appears in the
 * Extra Skills list and can be learned for {@code undertow_learn_cost}
 * EP on top.
 *
 * Toggling it on grants a constant magicule + aura regeneration bonus
 * that scales with the skill's own mastery: +250% at zero mastery up
 * to +400% at max. Mastery accrues while toggled on, like Ore Sense.
 * The buff only applies while the skill is toggled on.
 */
public class UndertowSkill extends Skill {
    public static final ResourceLocation UNDERTOW_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "undertow");
    private static final ResourceLocation MAGICULE_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "undertow_magicule_regen");
    private static final ResourceLocation AURA_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "undertow_aura_regen");
    private static final String LAST_MOD = "undertow_last_mod";

    /** ADD_MULTIPLIED_TOTAL amount at zero / max mastery (+250% -> +400%). */
    private static final double BONUS_MIN = 2.5;
    private static final double BONUS_MAX = 4.0;

    public UndertowSkill() {
        super(SkillType.EXTRA);
    }

    // --- Acquisition ---

    @Override
    public boolean checkAcquiringRequirement(net.minecraft.world.entity.player.Player player,
            double magicule) {
        // Visible in the Extra Skills list once the player holds the
        // unlock EP; learning still costs undertow_learn_cost on top.
        return Config.undertowEnabled() && magicule >= Config.undertowUnlockEp();
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return Config.undertowLearnCost();
    }

    // --- Mode (single passive mode; the toggle is the interaction) ---

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 1;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode,
            boolean reverse) {
        return 0;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return "flow";
    }

    @Override
    public net.minecraft.network.chat.Component getModeName(ManasSkillInstance instance,
            int mode) {
        return net.minecraft.network.chat.Component.translatable(
                "tensuraagriculture.skill.undertow.mode.flow");
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return Config.undertowEnabled();
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isToggled();
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        applyPassives(instance, entity, true);
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        removePassives(entity);
        var tag = instance.getOrCreateTag();
        tag.putDouble(LAST_MOD, 0.0);
        instance.markDirty();
    }

    // --- Lifecycle ---

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        applyPassives(instance, entity, true);
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        removePassives(entity);
        super.onForgetSkill(instance, entity);
    }

    @Override
    public void onRespawn(ManasSkillInstance instance,
            net.minecraft.server.level.ServerPlayer player, boolean alive) {
        super.onRespawn(instance, player, alive);
        applyPassives(instance, player, true);
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity instanceof net.minecraft.server.level.ServerPlayer player)
                || player.level().isClientSide()) {
            return;
        }
        var tag = instance.getOrCreateTag();
        int ticks = tag.getInt("undertow_ticks") + 1;
        tag.putInt("undertow_ticks", ticks);

        // Mastery accrues while toggled on, on Tensura's standard cadence.
        if (Config.undertowEnabled()
                && ticks % BASE_CONFIG.Mastery.masteryActivateTime == 0) {
            instance.addMasteryPoint(player);
        }

        // Recompute the mastery-scaled modifier ~once per second; also
        // strips the buff if the feature was disabled while toggled on.
        if (ticks % 20 == 0) {
            applyPassives(instance, player, false);
        }
    }

    // --- Mastery-scaled attribute passives ---

    private void applyPassives(ManasSkillInstance instance, LivingEntity entity,
            boolean force) {
        var tag = instance.getOrCreateTag();
        if (!instance.isToggled() || !Config.undertowEnabled()) {
            if (tag.getDouble(LAST_MOD) != 0.0) {
                removePassives(entity);
                tag.putDouble(LAST_MOD, 0.0);
                instance.markDirty();
            }
            return;
        }

        double frac = masteryFraction(instance);
        double amount = BONUS_MIN + (BONUS_MAX - BONUS_MIN) * frac;
        double last = tag.getDouble(LAST_MOD);
        if (force || Math.abs(amount - last) > 0.0001) {
            setMultiplier(entity, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER,
                    MAGICULE_MOD_ID, amount);
            setMultiplier(entity, TensuraAttributes.AURA_REGENERATION_MULTIPLIER,
                    AURA_MOD_ID, amount);
            tag.putDouble(LAST_MOD, amount);
            instance.markDirty();
        }
    }

    private static double masteryFraction(ManasSkillInstance instance) {
        int max = instance.getMaxMastery();
        if (max <= 0) {
            return instance.getMastery() >= 0 ? 1.0 : 0.0;
        }
        return Math.min(1.0, Math.max(0.0, instance.getMastery() / max));
    }

    private void removePassives(LivingEntity entity) {
        removeModifier(entity, TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER,
                MAGICULE_MOD_ID);
        removeModifier(entity, TensuraAttributes.AURA_REGENERATION_MULTIPLIER,
                AURA_MOD_ID);
    }

    private static void setMultiplier(LivingEntity entity, Holder<Attribute> attribute,
            ResourceLocation id, double amount) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (amount <= 0.0001) {
            inst.removeModifier(id);
            return;
        }
        inst.addOrReplacePermanentModifier(new AttributeModifier(id, amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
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
        return "UndertowSkill";
    }
}
