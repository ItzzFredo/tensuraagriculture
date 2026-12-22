package com.example.tensuraagriculture.race;

import java.util.HashMap;
import java.util.Map;

import com.example.tensuraagriculture.TensuraAgriculture;

import dev.architectury.registry.registries.RegistrySupplier;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Registration and lookup for the plant race line. All races share the
 * parameterized {@link PlantRace} class; the stage distinguishes them.
 */
public final class PlantRaces {
    private PlantRaces() {}

    private static final Map<PlantStage, RegistrySupplier<ManasRace>> SUPPLIERS = new HashMap<>();

    public static void register() {
        for (PlantStage stage : PlantStage.values()) {
            RegistrySupplier<ManasRace> supplier = RaceAPI.getRaceRegistry().register(
                    id(stage), () -> new PlantRace(stage));
            SUPPLIERS.put(stage, supplier);
        }
    }

    public static ResourceLocation id(PlantStage stage) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, stage.path());
    }

    public static ManasRace race(PlantStage stage) {
        RegistrySupplier<ManasRace> supplier = SUPPLIERS.get(stage);
        return supplier == null ? null : supplier.get();
    }

    /** The plant stage a living entity currently is, or null. */
    public static PlantStage stageOf(LivingEntity entity) {
        ManasRace race = RaceAPI.getRaceFrom(entity).getRace()
                .map(io.github.manasmods.manascore.race.api.ManasRaceInstance::getRace)
                .orElse(null);
        if (race instanceof PlantRace plant) {
            return plant.stage();
        }
        return null;
    }
}
