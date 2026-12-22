package com.example.tensuraagriculture.skill;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.prodigy.ProdigyEffects;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

/**
 * Prodigy — a fast learner usable from the start. Mostly passive, and
 * opt-in: the player toggles the skill on to enable the effects:
 *
 * - Quick Study (free): ABILITY_MASTERY_GAIN scales 4x at low mastery to
 *   8x at full Prodigy mastery, multiplied by unlocked talent-node
 *   bonuses and clamped to config max_mastery_multiplier.
 * - Head Start (free): flat ABILITY_LEARNING_GAIN bonus so skills in
 *   progress need less grinding to unlock.
 * - Hard Lessons (free): taking the same kind of damage repeatedly
 *   teaches the matching resistance (see ProdigyEvents).
 *
 * The talent tree GUI opens from the skill's single mode; tree state,
 * XP and node effects are phases 4-5.
 */
public class ProdigySkill extends Skill {
    public static final ResourceLocation PRODIGY_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "prodigy");
    private static final ResourceLocation MASTERY_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "prodigy_mastery_gain");
    private static final ResourceLocation LEARNING_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "prodigy_learning_gain");
    private static final String LAST_MASTERY_MOD = "prodigy_last_mastery_mod";
    private static final String LAST_LEARNING_MOD = "prodigy_last_learning_mod";

    public ProdigySkill() {
        super(SkillType.UNIQUE);
    }

    /**
     * Skill.getSkillIcon() hardcodes the "tensura" namespace, which would
     * look for the icon inside Tensura's jar. Point it at our own texture.
     */
    @Override
    public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(
                TensuraAgriculture.MODID, "textures/skill/unique/prodigy.png");
    }

    // --- Acquisition ---

    @Override
    public boolean checkAcquiringRequirement(Player player, double magicule) {
        // Tensura's AttributeHandler calls this on every EP gain and
        // auto-learns any skill whose requirement passes. Prodigy must
        // never be granted that way — it is only offered in the starting
        // skill pool at character creation (ProdigyStarterPool) or via
        // admin commands, like a normal unique skill.
        return false;
    }

    @Override
    public boolean canLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        return Config.prodigyEnabled() && super.canLearnSkill(instance, entity);
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return Config.prodigyAcquireMagiculeCost();
    }

    @Override
    public double getLearningPointRequirement(ManasSkillInstance instance,
            LivingEntity entity, int mode) {
        return Config.prodigyLearnPointRequirement();
    }

    @Override
    public float getLearningCostMultiplier(int mode) {
        return 0.1f;
    }

    // --- Tree mode (GUI wired in phase 4) ---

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
        return "tree";
    }

    @Override
    public net.minecraft.network.chat.Component getModeName(ManasSkillInstance instance, int mode) {
        return net.minecraft.network.chat.Component.translatable(
                "tensuraagriculture.skill.prodigy.mode.tree");
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        // Always toggleable once learned; learning itself is gated by
        // Config.prodigyEnabled() in canLearnSkill.
        return true;
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.isToggled();
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        applyPassives(instance, entity, true);
        if (entity instanceof Player p) {
            ProdigyEffects.refreshAttributes(p);
        }
        if (entity instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(sp, false);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        removePassives(entity);
        // Talent-node attribute modifiers are owned by ProdigyEffects, not
        // removePassives — refresh clears them while the skill is off.
        if (entity instanceof Player p) {
            ProdigyEffects.refreshAttributes(p);
        }
        if (entity instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(sp, false);
        }
        var tag = instance.getOrCreateTag();
        tag.putDouble(LAST_MASTERY_MOD, 0.0);
        tag.putDouble(LAST_LEARNING_MOD, 0.0);
        instance.markDirty();
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        // Open the talent tree screen (server sends the node snapshot).
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            com.example.tensuraagriculture.network.ProdigyNetwork.sendOpenTree(player);
        }
    }

    // --- Passive attribute management ---

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        applyPassives(instance, entity, true);
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        removePassives(entity);
        if (entity instanceof Player p) {
            ProdigyEffects.refreshAttributes(p);
        }
        super.onForgetSkill(instance, entity);
    }

    @Override
    public void onRespawn(ManasSkillInstance instance, net.minecraft.server.level.ServerPlayer player,
            boolean alive) {
        super.onRespawn(instance, player, alive);
        applyPassives(instance, player, true);
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        // Recompute the mastery-scaled modifier ~once per second.
        var tag = instance.getOrCreateTag();
        long now = player.level().getGameTime();
        if (now - tag.getLong("prodigy_tick") < 20) {
            return;
        }
        tag.putLong("prodigy_tick", now);
        instance.markDirty();
        applyPassives(instance, player, false);
        // Talent-tree trickle XP + keep attribute-driven node effects fresh.
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            double trickle = Config.prodigyXpTrickle();
            if (trickle > 0) {
                com.example.tensuraagriculture.prodigy.ProdigyXp.addXp(sp,
                        com.example.tensuraagriculture.prodigy.ProdigyXp.Source.TRICKLE, trickle);
            }
            // Artisan auras (crop growth, furnace fuel) tick ~once per second.
            ProdigyEffects.tickArtisanAuras(sp);
            // Mentor auras grant buffs to nearby allies ~once per second.
            com.example.tensuraagriculture.prodigy.MentorAuras.tickMentor(sp);
        }
        ProdigyEffects.refreshAttributes(player);
    }

    /**
     * Recomputes and applies both passive modifiers. Only writes when the
     * desired amount changed since last application.
     */
    private void applyPassives(ManasSkillInstance instance, LivingEntity entity, boolean force) {
        var tag = instance.getOrCreateTag();
        if (!instance.isToggled() || !Config.prodigyEnabled()) {
            // Config flipped off after learning: strip the permanent
            // modifiers and reset the cached amounts so a re-enable
            // reapplies them cleanly.
            if (tag.getDouble(LAST_MASTERY_MOD) != 0.0
                    || tag.getDouble(LAST_LEARNING_MOD) != 0.0) {
                removePassives(entity);
                tag.putDouble(LAST_MASTERY_MOD, 0.0);
                tag.putDouble(LAST_LEARNING_MOD, 0.0);
                instance.markDirty();
            }
            return;
        }

        // Head Start: flat learn-point bonus.
        double learning = Config.prodigyHeadStartBonus()
                + ProdigyEffects.nodeLearningBonus(entity);
        double lastLearning = tag.getDouble(LAST_LEARNING_MOD);
        if (force || Math.abs(learning - lastLearning) > 0.0001) {
            setModifier(entity, TensuraAttributes.ABILITY_LEARNING_GAIN, LEARNING_MOD_ID, learning);
            tag.putDouble(LAST_LEARNING_MOD, learning);
            instance.markDirty();
        }

        // Quick Study: mastery gain 4x -> 8x with Prodigy mastery, node
        // bonuses on top, clamped to the configured overall cap.
        double frac = masteryFraction(instance);
        double core = 3.0 + 4.0 * frac; // attribute add: total 4x -> 8x
        double boosted = core * ProdigyEffects.nodeMasteryMultiplier(entity);
        double cap = Math.max(0.0, Config.prodigyMaxMasteryMultiplier() - 1.0);
        double mastery = Math.min(boosted, cap);
        double lastMastery = tag.getDouble(LAST_MASTERY_MOD);
        if (force || Math.abs(mastery - lastMastery) > 0.0001) {
            setModifier(entity, TensuraAttributes.ABILITY_MASTERY_GAIN, MASTERY_MOD_ID, mastery);
            tag.putDouble(LAST_MASTERY_MOD, mastery);
            instance.markDirty();
        }
    }

    /**
     * Quick Study must not accelerate Prodigy's own mastery: this method
     * only runs when the Prodigy instance itself gains mastery, so
     * subtracting our modifier here excludes Prodigy without touching
     * the bonus every other skill receives.
     */
    @Override
    protected double getDefaultMasteryIncrement(ManasSkillInstance instance,
            LivingEntity entity, int mode) {
        double increment = super.getDefaultMasteryIncrement(instance, entity, mode);
        AttributeInstance attr = entity.getAttribute(TensuraAttributes.ABILITY_MASTERY_GAIN);
        if (attr != null) {
            AttributeModifier mod = attr.getModifier(MASTERY_MOD_ID);
            if (mod != null) {
                increment = Math.max(0.0, increment - mod.amount());
            }
        }
        return increment;
    }

    private static double masteryFraction(ManasSkillInstance instance) {
        int max = instance.getMaxMastery();
        if (max <= 0) {
            return instance.getMastery() >= 0 ? 1.0 : 0.0;
        }
        return Math.min(1.0, Math.max(0.0, instance.getMastery() / max));
    }

    private void removePassives(LivingEntity entity) {
        removeModifier(entity, TensuraAttributes.ABILITY_LEARNING_GAIN, LEARNING_MOD_ID);
        removeModifier(entity, TensuraAttributes.ABILITY_MASTERY_GAIN, MASTERY_MOD_ID);
    }

    private static void setModifier(LivingEntity entity, Holder<Attribute> attribute,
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
        return "ProdigySkill";
    }
}
