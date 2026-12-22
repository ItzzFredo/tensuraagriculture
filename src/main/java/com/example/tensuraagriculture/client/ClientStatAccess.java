package com.example.tensuraagriculture.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;

/**
 * Client-only stat reads. Referenced exclusively from code paths that
 * run on the physical client (the evolution menu computes requirement
 * progress there), so this class is never loaded on a dedicated server.
 */
public final class ClientStatAccess {
    private ClientStatAccess() {}

    private static final ResourceLocation SOLO_TRIAL_STAT =
            ResourceLocation.fromNamespaceAndPath("tensuraagriculture", "solo_trial");

    /** Value of the solo-trial custom stat for the local player; 0 otherwise. */
    public static int soloTrialValue(Player player) {
        if (player instanceof LocalPlayer local) {
            Stat<ResourceLocation> stat = Stats.CUSTOM.get(SOLO_TRIAL_STAT);
            return local.getStats().getValue(stat);
        }
        return 0;
    }
}
