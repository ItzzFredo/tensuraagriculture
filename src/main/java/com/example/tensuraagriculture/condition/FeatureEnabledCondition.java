package com.example.tensuraagriculture.condition;

import java.util.Map;

import com.example.tensuraagriculture.Config;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Recipe datapack condition backed by our COMMON config, e.g.
 * {"type":"tensuraagriculture:feature_enabled","feature":"potion:resistance"}.
 * Lets pack makers and players hide recipes for disabled features; the same
 * keys drive the in-code use/creative checks via Config.isFeatureEnabled.
 */
public record FeatureEnabledCondition(String feature) implements ICondition {
    public static final MapCodec<FeatureEnabledCondition> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    com.mojang.serialization.Codec.STRING.fieldOf("feature")
                            .forGetter(FeatureEnabledCondition::feature))
                    .apply(i, FeatureEnabledCondition::new));

    @Override
    public boolean test(IContext context) {
        return Config.isFeatureEnabled(feature);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
