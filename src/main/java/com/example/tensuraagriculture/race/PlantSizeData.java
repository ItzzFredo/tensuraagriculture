package com.example.tensuraagriculture.race;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.network.PlantSizeNetwork;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

/**
 * Server-side state for the Plant Size skill: the player's chosen size
 * multiplier (persisted in {@code getPersistentData()}, so it survives
 * relogging but is reset on death), the SCALE / JUMP_STRENGTH attribute
 * modifiers derived from it, and the hold-to-adjust session.
 */
public final class PlantSizeData {
    private PlantSizeData() {}

    private static final String NBT_SCALE = "plant_size_scale";
    private static final String NBT_MASTERY_READY = "plant_size_mastery_ready";
    private static final ResourceLocation SCALE_MOD =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "plant_size_scale");
    private static final ResourceLocation JUMP_MOD =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "yggdrasilian_jump");

    /** Players currently holding the skill key in adjust mode -> last activity (game time). */
    private static final Map<UUID, Long> ADJUSTING = new ConcurrentHashMap<>();

    /** Ticks without a scroll packet before an adjust session is considered stale. */
    private static final long ADJUST_TIMEOUT_TICKS = 600; // 30s

    public static double getScaleMultiplier(Player player) {
        CompoundTag tag = player.getPersistentData();
        return tag.contains(NBT_SCALE) ? tag.getDouble(NBT_SCALE) : 1.0;
    }

    public static void setScaleMultiplier(ServerPlayer player, double scale) {
        double clamped = clamp(scale);
        player.getPersistentData().putDouble(NBT_SCALE, clamped);
        refresh(player);
        PlantSizeNetwork.sendState(player, isAdjusting(player), clamped);
    }

    public static void adjustScale(ServerPlayer player, double scrollDelta) {
        if (scrollDelta == 0.0 || !Config.plantSkillEnabled("plant_size")) {
            return;
        }
        ADJUSTING.put(player.getUUID(), player.level().getGameTime());
        double step = Config.plantSizeAdjustStep();
        setScaleMultiplier(player, getScaleMultiplier(player) + scrollDelta * step);
        // Size readout first: the mastery grant's actionbar message
        // ("closer to mastering") must be the last thing displayed.
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "tensuraagriculture.plant_race.size_value",
                String.format(java.util.Locale.ROOT, "%.2f", getScaleMultiplier(player))), true);
        grantMastery(player);
    }

    /**
     * Mastery is earned by actually resizing: a bundle of mastery
     * points per plant_size.mastery_cooldown_seconds of adjust
     * activity. The ready-time is stored in persistent NBT so
     * relogging doesn't reset the cooldown.
     */
    private static void grantMastery(ServerPlayer player) {
        long now = player.level().getGameTime();
        CompoundTag tag = player.getPersistentData();
        if (now < tag.getLong(NBT_MASTERY_READY)) {
            return;
        }
        tag.putLong(NBT_MASTERY_READY,
                now + Config.plantSizeMasteryCooldownTicks());
        double points = Config.plantSizeMasteryPoints();
        io.github.manasmods.manascore.skill.api.SkillAPI.getSkillsFrom(player)
                .getSkill(com.example.tensuraagriculture.race.PlantSkills.PLANT_SIZE_ID)
                .ifPresent(instance -> {
                    instance.addMasteryPoint(player, points);
                    TensuraAgriculture.LOGGER.info(
                            "Plant Size mastery grant for {}: +{} -> {}",
                            player.getGameProfile().getName(), points,
                            instance.getMastery());
                });
    }

    public static double clamp(double scale) {
        return Math.max(Config.plantSizeMinScale(),
                Math.min(Config.plantSizeMaxScale(), scale));
    }

    // --- adjust session ---

    public static void beginAdjust(ServerPlayer player) {
        ADJUSTING.put(player.getUUID(), player.level().getGameTime());
        PlantSizeNetwork.sendState(player, true, getScaleMultiplier(player));
    }

    public static void endAdjust(ServerPlayer player) {
        if (ADJUSTING.remove(player.getUUID()) != null) {
            PlantSizeNetwork.sendState(player, false, getScaleMultiplier(player));
        }
    }

    /** Logout cleanup — no packet to a disconnecting player. */
    public static void endAdjustQuietly(UUID uuid) {
        ADJUSTING.remove(uuid);
    }

    public static boolean isAdjusting(Player player) {
        return ADJUSTING.containsKey(player.getUUID());
    }

    /** Called every player tick: drops stale adjust sessions. */
    public static void tick(ServerPlayer player) {
        Long last = ADJUSTING.get(player.getUUID());
        if (last != null
                && player.level().getGameTime() - last > ADJUST_TIMEOUT_TICKS) {
            endAdjust(player);
        }
    }

    // --- attribute application ---

    /**
     * Recomputes the SCALE multiplier and the Yggdrasilian jump bonus.
     * SCALE uses ADD_MULTIPLIED_TOTAL so the chosen multiplier stacks
     * multiplicatively on top of the race's own size bonus. The jump
     * bonus only applies at Yggdrasilian while the size is not shrunk
     * below x1.0, and grows with the size multiplier.
     */
    public static void refresh(ServerPlayer player) {
        if (!Config.plantRaceEnabled()) {
            clearModifiers(player);
            return;
        }
        PlantStage stage = PlantRaces.stageOf(player);
        double scale = getScaleMultiplier(player);

        AttributeInstance scaleAttr = player.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (scaleAttr != null) {
            boolean active = stage != null
                    && stage.index() >= PlantStage.ELDER_TREANT.index()
                    && Math.abs(scale - 1.0) > 1.0E-4;
            if (active) {
                scaleAttr.addOrReplacePermanentModifier(new AttributeModifier(
                        SCALE_MOD, scale - 1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            } else {
                scaleAttr.removeModifier(SCALE_MOD);
            }
        }

        AttributeInstance jumpAttr = player.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            // Epsilon: scroll steps are 0.1, so 1.0 can be stored as
            // 0.9999999999999999 after shrink/grow cycles.
            boolean jumping = stage == PlantStage.YGGDRASILIAN
                    && scale >= 1.0 - 1.0E-6
                    && Config.plantJumpStrengthBonus() > 0.0;
            if (jumping) {
                jumpAttr.addOrReplacePermanentModifier(new AttributeModifier(
                        JUMP_MOD, Config.plantJumpStrengthBonus() * scale,
                        AttributeModifier.Operation.ADD_VALUE));
            } else {
                jumpAttr.removeModifier(JUMP_MOD);
            }
        }
    }

    private static void clearModifiers(ServerPlayer player) {
        AttributeInstance scaleAttr = player.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(SCALE_MOD);
        }
        AttributeInstance jumpAttr = player.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            jumpAttr.removeModifier(JUMP_MOD);
        }
    }

    /** Death resets the size to x1.0 (relog keeps it). */
    public static void resetOnDeath(ServerPlayer player) {
        ADJUSTING.remove(player.getUUID());
        player.getPersistentData().putDouble(NBT_SCALE, 1.0);
        refresh(player);
    }

    /** Skill forgotten: drop the multiplier entirely. */
    public static void onSkillForgotten(ServerPlayer player) {
        ADJUSTING.remove(player.getUUID());
        player.getPersistentData().remove(NBT_SCALE);
        refresh(player);
    }
}
