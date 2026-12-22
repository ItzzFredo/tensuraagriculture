package com.example.tensuraagriculture.race;

import java.util.List;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.tensura.config.ReincarnationConfig;

/**
 * Injects Sproutling into Tensura's starting race selection
 * (config/tensura/reincarnation_config.toml lists). The lists are read
 * live every time the race menu builds its pool, so appending in memory
 * on server start is enough — the file itself is never modified.
 *
 * Only the world-start pools (startingRaces + randomRaces) are touched;
 * the Reincarnation-magic pools stay vanilla.
 */
public final class PlantRaceSelection {
    private static final String SPROUTLING_ID = "tensuraagriculture:sproutling";
    // Insert after the five classic starters (human..beastfolk) so Sproutling
    // shows early in the one-at-a-time carousel without becoming the
    // default pre-selected race at index 0.
    private static final int INSERT_INDEX = 5;

    private PlantRaceSelection() {}

    /** Call on ServerStarted — configs are loaded by then. Idempotent. */
    public static void inject() {
        try {
            ReincarnationConfig.Races races =
                    ((ReincarnationConfig) ConfigRegistry.getConfig(ReincarnationConfig.class))
                            .Races;
            if (races == null) {
                TensuraAgriculture.LOGGER.warn("Plant race selection: ReincarnationConfig.Races is null");
                return;
            }
            boolean resolves = io.github.manasmods.manascore.race.api.RaceAPI.getRaceRegistry()
                    .get(net.minecraft.resources.ResourceLocation.parse(SPROUTLING_ID)) != null;
            TensuraAgriculture.LOGGER.info(
                    "Plant race selection: sproutling resolves={} starting={} random={}",
                    resolves,
                    races.startingRaces == null ? "null" : races.startingRaces.size(),
                    races.randomRaces == null ? "null" : races.randomRaces.size());
            update(races.startingRaces);
            update(races.randomRaces);
            TensuraAgriculture.LOGGER.info(
                    "Plant race selection: after inject starting={} random={}",
                    races.startingRaces == null ? "null" : races.startingRaces,
                    races.randomRaces == null ? "null" : races.randomRaces);
        } catch (Throwable t) {
            TensuraAgriculture.LOGGER.warn("Plant race selection injection failed", t);
        }
    }

    private static void update(List<String> list) {
        if (list == null) {
            return;
        }
        if (Config.plantRaceEnabled()) {
            if (!list.contains(SPROUTLING_ID)) {
                list.add(Math.min(INSERT_INDEX, list.size()), SPROUTLING_ID);
            }
        } else {
            list.removeIf(SPROUTLING_ID::equals);
        }
    }
}
