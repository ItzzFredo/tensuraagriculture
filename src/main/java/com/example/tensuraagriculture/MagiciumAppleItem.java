package com.example.tensuraagriculture;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Top-tier food: 24 food with 9 buffs — 3 minutes (same as Insanium's
 * apples) except Night Vision and Haste, which last 5 minutes. Every
 * effect sits one amplifier above the strongest other apple. The buff
 * list is shown on shift-hover, matching Agradditions' essence apples.
 */
public class MagiciumAppleItem extends Item {
    private static final int DURATION = 3600; // 3:00, same as Insanium's apples
    private static final int LONG_DURATION = 6000; // 5:00 for Night Vision and Haste

    private static final List<MobEffectInstance> EFFECTS = effects();

    /**
     * Every buff one amplifier above the strongest other apple: Insanium's
     * six at II -> III, Absorption IV -> V, Magicule Regeneration IV -> V,
     * Fire Resistance I -> II. Night Vision has no other apple source.
     */
    private static List<MobEffectInstance> effects() {
        List<MobEffectInstance> effects = new ArrayList<>(List.of(
                new MobEffectInstance(MobEffects.ABSORPTION, DURATION, 4),
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DURATION, 2),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, DURATION, 2),
                new MobEffectInstance(MobEffects.REGENERATION, DURATION, 2),
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, DURATION, 2),
                new MobEffectInstance(MobEffects.DIG_SPEED, LONG_DURATION, 2),
                new MobEffectInstance(MobEffects.NIGHT_VISION, LONG_DURATION, 1),
                new MobEffectInstance(MobEffects.FIRE_RESISTANCE, DURATION, 1)));
        BuiltInRegistries.MOB_EFFECT
                .getHolder(ResourceLocation.fromNamespaceAndPath("tensura", "magicule_regeneration"))
                .ifPresent(effect -> effects.add(new MobEffectInstance(effect, DURATION, 4)));
        return List.copyOf(effects);
    }

    private static final FoodProperties FOOD = food();

    private static FoodProperties food() {
        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(24)
                .saturationModifier(1.0F);
        for (MobEffectInstance effect : EFFECTS) {
            builder.effect(effect, 1.0F);
        }
        return builder.build();
    }

    public MagiciumAppleItem(Properties properties) {
        super(properties.food(FOOD));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
            List<Component> tooltip, TooltipFlag flag) {
        if (Screen.hasShiftDown()) {
            tooltip.add(AppleBuffTooltip.header());
            for (MobEffectInstance effect : EFFECTS) {
                AppleBuffTooltip.addEffect(tooltip, effect);
            }
        } else {
            tooltip.add(AppleBuffTooltip.holdShift());
        }
    }
}
