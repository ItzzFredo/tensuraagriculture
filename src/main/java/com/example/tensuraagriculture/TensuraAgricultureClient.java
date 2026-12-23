package com.example.tensuraagriculture;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = TensuraAgriculture.MODID, dist = Dist.CLIENT)
public class TensuraAgricultureClient {
    public TensuraAgricultureClient(ModContainer container) {
        // Ore Sense x-ray highlighting and client state.
        com.example.tensuraagriculture.client.OreSenseClient.init();

        // Plant Size: scroll-wheel capture while the skill key is held.
        com.example.tensuraagriculture.client.PlantSizeClient.init();

        // Leaving a world must drop the synced Strong Arm multiplier —
        // otherwise a stale value keeps speeding up (or slowing) breaks.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
                        .LoggingOut.class,
                e -> com.example.tensuraagriculture.client.ProdigyClientState.clear());

        // The reincarnation screen reads Tensura's starting-skill pool
        // client-side, so keep Prodigy in it here too.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
                        com.example.tensuraagriculture.prodigy.ProdigyStarterPool.clientTick();
                        com.example.tensuraagriculture.client.FoxWikiCompat.clientTick();
                });

        // Mystical Agriculture tags its crop items with an "Added By: <mod>"
        // tooltip line. Hide it only when it credits this mod.
        String ourDisplayName = net.neoforged.fml.ModList.get()
                .getModContainerById(TensuraAgriculture.MODID)
                .map(c -> c.getModInfo().getDisplayName())
                .orElse(TensuraAgriculture.MODID);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) -> {
                    event.getToolTip().removeIf(line -> {
                        if (line.getContents()
                                instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                                && tc.getKey().equals("tooltip.mysticalagriculture.added_by")) {
                            for (Object arg : tc.getArgs()) {
                                if (ourDisplayName.equals(String.valueOf(arg))) {
                                    return true;
                                }
                            }
                        }
                        return false;
                    });
                });

        // Transient golden Prodigy XP bar above the vanilla XP bar.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) ->
                        com.example.tensuraagriculture.client.ProdigyHud.render(event));

        // Shift-tooltips for buff-granting apples (Tensura silver apples,
        // vanilla golden apples), mirroring the Magicium apple.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.example.tensuraagriculture.client.AppleTooltips::append);

        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
