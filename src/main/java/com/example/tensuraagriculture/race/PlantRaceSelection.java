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

    private PlantRaceSelection() {}

    /** Call on ServerStarted — configs are loaded by then. Idempotent. */
    public static void inject() {
        try {
            ReincarnationConfig.Races races =
                    ((ReincarnationConfig) ConfigRegistry.getConfig(ReincarnationConfig.class))
                            .Races;
            if (races == null) {
                return;
            }
            update(races.startingRaces);
            update(races.randomRaces);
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
                list.add(SPROUTLING_ID);
            }
        } else {
            list.removeIf(SPROUTLING_ID::equals);
        }
    }
}
