package com.example.tensuraagriculture.race;

import com.example.tensuraagriculture.Config;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Server-side plant race hooks. Phase 1 only handles the Yggdrasilian
 * evolution message; passives, the subordinate sweeper and the solo
 * trial kill detection land in later phases.
 */
public final class PlantRaceEvents {
    private PlantRaceEvents() {}

    /** Called from PlantRace.onRaceEvolution when a player becomes Yggdrasilian. */
    public static void onBecameYggdrasilian(Player player) {
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.plant_race.yggdrasilian_evolved"));
    }

    /** Gate shared by every plant race feature. */
    public static boolean enabled() {
        return Config.plantRaceEnabled();
    }
}
