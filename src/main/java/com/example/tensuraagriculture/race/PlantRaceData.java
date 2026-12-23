package com.example.tensuraagriculture.race;

import com.example.tensuraagriculture.PersistedData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;

/**
 * Per-player plant-race persistence.
 *
 * The solo-trial flag is mirrored into a custom stat because the
 * evolution menu computes requirement progress on the CLIENT, where
 * persistent data is empty — stats are the synced equivalent (same
 * approach Tensura uses for its BOSS_DEFEATED stat). Persistent data
 * is kept as a server-side fallback.
 */
public final class PlantRaceData {
    private static final String DATA_KEY = "tensuraagriculture:plant_race";
    private static final String SOLO_TRIAL = "solo_trial";
    private static final String REVIVAL_READY_AT = "revival_ready_at";
    /**
     * Canonical custom-stat id. Must be the SAME instance registered in
     * CUSTOM_STAT and passed to Stats.CUSTOM.get() — registry value
     * lookups are identity-based (IdentityHashMap), so a second
     * ResourceLocation with equal text would NPE in Stat.buildName.
     */
    public static final ResourceLocation SOLO_TRIAL_STAT =
            ResourceLocation.fromNamespaceAndPath("tensuraagriculture", "solo_trial");

    private PlantRaceData() {}

    private static CompoundTag data(Player player) {
        return PersistedData.get(player, DATA_KEY);
    }

    private static void save(Player player, CompoundTag data) {
        PersistedData.put(player, DATA_KEY, data);
    }

    private static Stat<ResourceLocation> soloTrialStat() {
        return Stats.CUSTOM.get(SOLO_TRIAL_STAT);
    }

    // --- Solo trial flag (set by PlantRaceEvents on the final blow) ---

    public static boolean hasSoloTrial(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.getStats().getValue(soloTrialStat()) > 0
                    || data(player).getBoolean(SOLO_TRIAL);
        }
        // Client side (the evolution menu runs there): the synced custom
        // stat is readable; persistent data is not. ClientStatAccess is
        // only reached for the local player, so it never loads on servers.
        if (player.isLocalPlayer()
                && com.example.tensuraagriculture.client.ClientStatAccess
                        .soloTrialValue(player) > 0) {
            return true;
        }
        return data(player).getBoolean(SOLO_TRIAL);
    }

    public static void setSoloTrial(Player player, boolean value) {
        CompoundTag data = data(player);
        data.putBoolean(SOLO_TRIAL, value);
        save(player, data);
        if (player instanceof ServerPlayer serverPlayer) {
            if (value) {
                serverPlayer.awardStat(soloTrialStat());
            } else {
                serverPlayer.getStats().setValue(serverPlayer, soloTrialStat(), 0);
            }
        }
    }

    public static void clearSoloTrial(Player player) {
        setSoloTrial(player, false);
    }

    /**
     * One-time migration: flags earned before the custom stat existed
     * live only in persistent data, which the client can't read. Award
     * the stat so the evolution menu sees them. Called on login.
     */
    public static void syncSoloTrialStat(ServerPlayer player) {
        if (data(player).getBoolean(SOLO_TRIAL)
                && player.getStats().getValue(soloTrialStat()) == 0) {
            player.awardStat(soloTrialStat());
        }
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
