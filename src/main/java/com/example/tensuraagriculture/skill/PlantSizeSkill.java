package com.example.tensuraagriculture.skill;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.network.PlantSizeNetwork;
import com.example.tensuraagriculture.race.PlantSizeData;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Plant Size — the plant race's active utility skill, learned at Elder
 * Treant. Slotted in an ability slot, holding the skill key enters
 * adjust mode: the mouse wheel then scales the player between
 * plant_size.min_scale and plant_size.max_scale in real time. The
 * chosen multiplier persists across relogging, resets on death, and
 * is cleared if the skill is forgotten. Yggdrasilian jump bonus is
 * handled separately in {@code PlantSizeData.refresh}.
 */
public class PlantSizeSkill extends Skill {
    public PlantSizeSkill() {
        super(SkillType.EXTRA);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        ResourceLocation name = getRegistryName();
        if (name == null) {
            return super.getSkillIcon();
        }
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID,
                "textures/skill/intrinsic/" + name.getPath() + ".png");
    }

    @Override
    public boolean checkAcquiringRequirement(net.minecraft.world.entity.player.Player player,
            double magicule) {
        return false; // intrinsic — granted by race stage, never learned manually
    }

    @Override
    public boolean canLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        return false;
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        // Active skill — no toggle; mastery comes from resizing, not
        // from being toggled on.
        return false;
    }

    @Override
    public boolean canBeSlotted(ManasSkillInstance instance, LivingEntity entity, int slot) {
        return Config.plantRaceEnabled() && Config.plantSkillEnabled("plant_size");
    }

    // No canTick/onTick: mastery is granted per resize in
    // PlantSizeData.adjustScale (rate-limited by plant_size
    // mastery_cooldown_seconds), not by passive ticking.

    @Override
    public double getMagiculeCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return 0.0;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return 0.0;
    }

    /**
     * The mode label doubles as the size readout: while the adjust
     * session is active it shows the live multiplier ("x0.75") instead
     * of a static mode name.
     */
    @Override
    public net.minecraft.network.chat.Component getModeName(ManasSkillInstance instance, int mode) {
        var owner = instance.hasOwningStorage() ? instance.getOwningStorage().getOwner() : null;
        if (owner instanceof net.minecraft.world.entity.player.Player player) {
            boolean client = player.level().isClientSide();
            boolean adjusting = client
                    ? com.example.tensuraagriculture.client.PlantSizeClientState.isAdjusting()
                    : PlantSizeData.isAdjusting(player);
            if (adjusting) {
                double scale = client
                        ? com.example.tensuraagriculture.client.PlantSizeClientState.scale()
                        : PlantSizeData.getScaleMultiplier(player);
                return net.minecraft.network.chat.Component.literal(
                        String.format(java.util.Locale.ROOT, "x%.2f", scale));
            }
        }
        return net.minecraft.network.chat.Component.translatable(
                "tensuraagriculture.skill.plant_size.mode.default");
    }

    /** Press: enter adjust mode — scroll adjusts until the key is released. */
    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity,
            int keyNumber, int mode) {
        if (entity instanceof ServerPlayer player && Config.plantSkillEnabled("plant_size")) {
            PlantSizeData.beginAdjust(player);
        }
    }

    /** Release: leave adjust mode. */
    @Override
    public void onRelease(ManasSkillInstance instance, LivingEntity entity,
            int keyNumber, int mode, int heldTicks) {
        if (entity instanceof ServerPlayer player) {
            PlantSizeData.endAdjust(player);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        if (entity instanceof ServerPlayer player) {
            PlantSizeData.onSkillForgotten(player);
        }
    }
}
