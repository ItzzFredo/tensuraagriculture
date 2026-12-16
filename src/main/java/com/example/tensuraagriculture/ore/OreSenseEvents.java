package com.example.tensuraagriculture.ore;

import com.example.tensuraagriculture.network.OreSenseNetwork;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class OreSenseEvents {
    private OreSenseEvents() {}

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!com.example.tensuraagriculture.Config.paxelsEnabled()
                && event.getPlayer().getMainHandItem()
                        .getItem() instanceof com.example.tensuraagriculture.TensuraPaxelItem) {
            event.setCanceled(true);
            return;
        }
        if (!com.example.tensuraagriculture.Config.oreSenseEnabled()) {
            return;
        }
        if (event.getPlayer() instanceof ServerPlayer player) {
            OreSenseData.onOreMined(player, event.getState());
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        syncState(event.getEntity());
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        syncState(event.getEntity());
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        syncState(event.getEntity());
    }

    private static void syncState(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            ManasSkillInstance instance = SkillAPI.getSkillsFrom(serverPlayer)
                    .getSkill(OreSenseData.SKILL_ID).orElse(null);
            if (instance != null && instance.isToggled()) {
                OreSenseNetwork.sendState(serverPlayer, OreSenseNetwork.MODE_PERSISTENT, -1);
            } else {
                OreSenseNetwork.sendState(serverPlayer, OreSenseNetwork.MODE_OFF, 0);
            }
        }
    }
}
