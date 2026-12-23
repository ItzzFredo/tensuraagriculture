package com.example.tensuraagriculture.client;

import com.example.tensuraagriculture.network.PlantSizeNetwork;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client side of Plant Size: while the server says adjust mode is
 * active, mouse-wheel scroll sends adjust packets. Scroll is only
 * captured in-world (no GUI screen open) so it never fights with
 * screen scrolling.
 */
public final class PlantSizeClient {
    private PlantSizeClient() {}

    public static void init() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                InputEvent.MouseScrollingEvent.class, PlantSizeClient::onScroll);
        // Leaving a world must release scroll capture — otherwise the
        // stale "adjusting" flag keeps eating the mouse wheel.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
                        .LoggingOut.class,
                e -> PlantSizeClientState.clear());
    }

    private static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!PlantSizeClientState.isAdjusting()
                || mc.player == null || mc.screen != null) {
            return;
        }
        double delta = event.getScrollDeltaY();
        if (delta == 0.0) {
            return;
        }
        PacketDistributor.sendToServer(new PlantSizeNetwork.AdjustPayload((float) delta));
        event.setCanceled(true);
    }
}
