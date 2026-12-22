package com.example.tensuraagriculture.race;

import java.util.List;
import java.util.Map;

import com.example.tensuraagriculture.Config;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.tensura.config.race.RaceConfig;
import io.github.manasmods.tensura.race.template.DefaultRace;
import io.github.manasmods.tensura.race.template.EvolutionRequirement;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * One parameterized race class for the whole plant line; the
 * {@link PlantStage} distinguishes registry id, difficulty, stats and
 * evolution requirements. Fully passive — no race ability.
 */
public class PlantRace extends DefaultRace {
    private final PlantStage stage;
    private final PlantRaceStats stats;
    private boolean statsApplied;

    public PlantRace(PlantStage stage) {
        super(stage.difficulty());
        this.stage = stage;
        this.stats = new PlantRaceStats(stage);
        // NOTE: applyDefaultAttributeModifiers() is deferred to
        // addAttributeModifiers() — race objects are constructed during
        // RegisterEvent, before COMMON configs are loaded, and reading
        // config values there crashes (Tensura's own configs load earlier
        // through ManasCore's system).
    }

    private void ensureStatsApplied() {
        if (!statsApplied) {
            statsApplied = true;
            applyDefaultAttributeModifiers();
        }
    }

    @Override
    public void addAttributeModifiers(ManasRaceInstance instance, LivingEntity entity) {
        ensureStatsApplied();
        super.addAttributeModifiers(instance, entity);
    }

    @Override
    public java.util.Map<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, AttributeTemplate> getAttributeModifiers() {
        ensureStatsApplied();
        return super.getAttributeModifiers();
    }

    public PlantStage stage() {
        return stage;
    }

    /**
     * Intrinsic passives granted by this stage (cumulative up the line).
     * They are auto-learned by Tensura's race pipeline; the actual
     * effects live in {@link PlantRaceEvents}.
     */
    @Override
    public List<io.github.manasmods.manascore.skill.api.ManasSkill> getIntrinsicSkills(
            ManasRaceInstance instance, LivingEntity entity) {
        return Config.plantRaceEnabled()
                ? PlantSkills.intrinsicSkillsFor(stage)
                : List.of();
    }

    @Override
    public RaceConfig.Default getDefaultConfig() {
        return stats;
    }

    // --- Evolution tree: a single straight line ---

    @Override
    public List<ManasRace> getNextEvolutions(ManasRaceInstance instance, LivingEntity entity) {
        PlantStage next = stage.next();
        ManasRace race = next == null ? null : PlantRaces.race(next);
        return race == null ? List.of() : List.of(race);
    }

    @Override
    public List<ManasRace> getPreviousEvolutions(ManasRaceInstance instance, LivingEntity entity) {
        PlantStage prev = stage.previous();
        ManasRace race = prev == null ? null : PlantRaces.race(prev);
        return race == null ? List.of() : List.of(race);
    }

    @Override
    public ManasRace getDefaultEvolution(ManasRaceInstance instance, LivingEntity entity) {
        PlantStage next = stage.next();
        return next == null ? null : PlantRaces.race(next);
    }

    /**
     * Requirements to evolve INTO this stage. Sproutling (the start of the
     * line) has none; later stages need EP + consume-items, and
     * Yggdrasilian adds the solo boss trial.
     */
    @Override
    public Map<EvolutionRequirement, Float> getEvolutionRequirements(
            ManasRaceInstance instance, LivingEntity entity) {
        if (!Config.plantRaceEnabled() || stage.previous() == null) {
            return Map.of();
        }
        java.util.List<EvolutionRequirement> reqs = new java.util.ArrayList<>();
        double ep = PlantRequirements.epRequirement(stage);
        if (ep > 0) {
            reqs.add(new EvolutionRequirement.EPRequirement(ep));
        }
        PlantRequirements.ConsumeItemRequirement item = PlantRequirements.itemRequirement(stage);
        if (item != null) {
            reqs.add(item);
        }
        if (stage == PlantStage.YGGDRASILIAN) {
            reqs.add(new PlantRequirements.SoloTrialRequirement());
        }
        java.util.Map<EvolutionRequirement, Float> map = new java.util.HashMap<>();
        float weight = 100.0f / Math.max(1, reqs.size());
        for (EvolutionRequirement req : reqs) {
            map.put(req, weight);
        }
        return map;
    }

    /**
     * Fires only on real evolution (not admin setRace). ManasCore calls
     * this on the OLD race instance and passes the NEW instance as the
     * third argument, so the stage to consume items for is resolved
     * from that instance — not from this race's own stage.
     */
    @Override
    public void onRaceEvolution(ManasRaceInstance instance, LivingEntity entity,
            ManasRaceInstance evolvedInstance) {
        super.onRaceEvolution(instance, entity, evolvedInstance);
        if (!(entity instanceof Player player) || !Config.plantRaceEnabled()
                || evolvedInstance == null) {
            return;
        }
        if (!(evolvedInstance.getRace() instanceof PlantRace evolved)
                || evolved.stage == stage) {
            return; // evolved outside the plant line, or same stage
        }
        PlantRequirements.consumeEvolutionItems(player, evolved.stage);
        if (evolved.stage == PlantStage.YGGDRASILIAN) {
            PlantRaceEvents.onBecameYggdrasilian(player);
        }
    }
}
