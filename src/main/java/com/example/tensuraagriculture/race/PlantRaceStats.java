package com.example.tensuraagriculture.race;

import com.example.tensuraagriculture.Config;

import io.github.manasmods.tensura.config.race.RaceConfig;

/**
 * RaceConfig$Default backed by our own [plant_race.stats.<stage>] config
 * block, read live so config reloads take effect on the next race re-apply.
 */
public class PlantRaceStats extends RaceConfig.Default {
    private final PlantStage stage;

    public PlantRaceStats(PlantStage stage) {
        this.stage = stage;
    }

    private Config.PlantStageStats stats() {
        Config.PlantStageStats s = Config.plantRaceStats(stage.path());
        if (s == null) {
            throw new IllegalStateException("Missing plant race stats for " + stage.path());
        }
        return s;
    }

    @Override public double getMinAura() { return stats().minAura(); }
    @Override public double getMaxAura() { return stats().maxAura(); }
    @Override public double getMinMagicule() { return stats().minMagicule(); }
    @Override public double getMaxMagicule() { return stats().maxMagicule(); }
    @Override public double getSize() { return stats().size(); }
    @Override public double getMaxHealth() { return stats().maxHealth(); }
    @Override public double getMaxSpiritualHealth() { return stats().maxSpiritualHealth(); }
    @Override public double getAttack() { return stats().attack(); }
    @Override public double getAttackSpeed() { return stats().attackSpeed(); }
    @Override public double getKnockbackResistance() { return stats().knockbackResistance(); }
    @Override public double getMovementSpeed() { return stats().movementSpeed(); }
    @Override public double getSwimSpeed() { return stats().swimSpeed(); }
}
