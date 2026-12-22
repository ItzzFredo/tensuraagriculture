package com.example.tensuraagriculture.race;

import java.util.List;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.tensura.config.ReincarnationConfig;

/**
 * Injects Sproutling into Tensura's starting race selection
 * (config/tensura/reincarnation_config.toml lists).
 *
 * ManasCore re-loads ReincarnationConfig from disk on every config sync
 * (player join) and on every getConfigSyncData() call, which rebuilds the
 * list fields from the file — wiping any in-memory-only mutation. The
 * injection therefore has to be persisted: when the field lists change we
 * call {@link ReincarnationConfig#save()} so the toml itself gains (or
 * loses) the entry, and every later load()/sync keeps it.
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
            ReincarnationConfig cfg =
                    (ReincarnationConfig) ConfigRegistry.getConfig(ReincarnationConfig.class);
            ReincarnationConfig.Races races = cfg.Races;
            if (races == null) {
                TensuraAgriculture.LOGGER.warn("Plant race selection: ReincarnationConfig.Races is null");
                return;
            }
            boolean changed = update(races.startingRaces);
            changed |= update(races.randomRaces);
            if (changed) {
                // Persist so ManasCore's load()/config-sync can't wipe it.
                cfg.save();
                TensuraAgriculture.LOGGER.info(
                        "Plant race selection: saved sproutling={} into reincarnation_config.toml",
                        Config.plantRaceEnabled());
            }
        } catch (Throwable t) {
            TensuraAgriculture.LOGGER.warn("Plant race selection injection failed", t);
        }
    }

    /** @return true if the list was modified */
    private static boolean update(List<String> list) {
        if (list == null) {
            return false;
        }
        if (Config.plantRaceEnabled()) {
            if (!list.contains(SPROUTLING_ID)) {
                list.add(Math.min(INSERT_INDEX, list.size()), SPROUTLING_ID);
                return true;
            }
        } else {
            return list.removeIf(SPROUTLING_ID::equals);
        }
        return false;
    }
}
