package com.example.tensuraagriculture.race;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Per-player plant-race persistence via Player#getPersistentData
 * (survives death, same pattern as ProdigyData).
 */
public final class PlantRaceData {
    private static final String DATA_KEY = "tensuraagriculture:plant_race";
    private static final String SOLO_TRIAL = "solo_trial";
    private static final String REVIVAL_READY_AT = "revival_ready_at";

    private PlantRaceData() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(DATA_KEY);
    }

    private static void save(Player player, CompoundTag data) {
        player.getPersistentData().put(DATA_KEY, data);
    }

    // --- Solo trial flag (set by PlantRaceEvents on the final blow) ---

    public static boolean hasSoloTrial(Player player) {
        return data(player).getBoolean(SOLO_TRIAL);
    }

    public static void setSoloTrial(Player player, boolean value) {
        CompoundTag data = data(player);
        data.putBoolean(SOLO_TRIAL, value);
        save(player, data);
    }

    public static void clearSoloTrial(Player player) {
        setSoloTrial(player, false);
    }

    // --- Seed revival cooldown (world time when revival is ready again) ---

    public static long revivalReadyAt(Player player) {
        return data(player).getLong(REVIVAL_READY_AT);
    }

    public static void setRevivalReadyAt(Player player, long gameTime) {
        CompoundTag data = data(player);
        data.putLong(REVIVAL_READY_AT, gameTime);
        save(player, data);
    }
}
