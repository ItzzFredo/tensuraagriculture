package com.example.tensuraagriculture;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Per-player mod data stored under NeoForge's {@code PlayerPersisted}
 * subtag of {@link Player#getPersistentData()}. NeoForge only copies
 * that subtag to the respawned player and across dimensions, so keys
 * written at the top level of persistent data are lost on death and
 * when leaving the End.
 *
 * Data written by older versions sits at the top level; it is migrated
 * into the persisted subtag on first access.
 */
public final class PersistedData {
    private PersistedData() {}

    /** The compound NeoForge copies on death/dimension change. */
    private static CompoundTag root(Player player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(Player.PERSISTED_NBT_TAG)) {
            persistent.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return persistent.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Returns the live data compound for {@code key}, migrating legacy data. */
    public static CompoundTag get(Player player, String key) {
        CompoundTag root = root(player);
        CompoundTag data = root.getCompound(key);
        CompoundTag legacy = player.getPersistentData().getCompound(key);
        if (!legacy.isEmpty()) {
            if (data.isEmpty()) {
                data = legacy.copy();
                root.put(key, data);
            }
            player.getPersistentData().remove(key);
        }
        return data;
    }

    public static void put(Player player, String key, CompoundTag data) {
        root(player).put(key, data);
    }

    public static void remove(Player player, String key) {
        root(player).remove(key);
    }
}
