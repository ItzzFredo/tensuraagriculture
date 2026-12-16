package com.example.tensuraagriculture.prodigy;

import net.minecraft.world.entity.LivingEntity;

/**
 * Aggregates effects granted by unlocked Prodigy talent-tree nodes.
 * Phase 4/5 fills this in; until the tree exists the node lookups return
 * neutral values so core passives still work.
 */
public final class ProdigyEffects {
    private ProdigyEffects() {}

    /** Multiplicative bonus to Prodigy's own mastery gain from nodes (1.0 = none). */
    public static double nodeMasteryMultiplier(LivingEntity entity) {
        return 1.0;
    }

    /** Flat extra learn-point bonus from nodes (added to Head Start). */
    public static double nodeLearningBonus(LivingEntity entity) {
        return 0.0;
    }
}
