package com.example.tensuraagriculture.race;

import io.github.manasmods.manascore.race.api.ManasRace;

/**
 * The five stages of the plant race line, in evolution order.
 * Registry ids are tensuraagriculture:&lt;path&gt;.
 */
public enum PlantStage {
    SPROUTLING("sproutling", ManasRace.Difficulty.EASY),
    SAPLINGKIN("saplingkin", ManasRace.Difficulty.EASY),
    TREANT("treant", ManasRace.Difficulty.INTERMEDIATE),
    ELDER_TREANT("elder_treant", ManasRace.Difficulty.HARD),
    YGGDRASILIAN("yggdrasilian", ManasRace.Difficulty.EXTREME);

    private final String path;
    private final ManasRace.Difficulty difficulty;

    PlantStage(String path, ManasRace.Difficulty difficulty) {
        this.path = path;
        this.difficulty = difficulty;
    }

    public String path() {
        return path;
    }

    public ManasRace.Difficulty difficulty() {
        return difficulty;
    }

    public int index() {
        return ordinal();
    }

    /** Stage evolved into from this one, or null for the final stage. */
    public PlantStage next() {
        return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
    }

    /** Stage evolved from to reach this one, or null for the first stage. */
    public PlantStage previous() {
        return ordinal() > 0 ? values()[ordinal() - 1] : null;
    }

    public static PlantStage byPath(String path) {
        for (PlantStage stage : values()) {
            if (stage.path.equals(path)) {
                return stage;
            }
        }
        return null;
    }
}
