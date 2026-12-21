package com.example.tensuraagriculture;

import java.util.List;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Top-tier food: 24 food with 8 buffs for 20 minutes. The buff list is shown
 * on shift-hover, matching Agradditions' essence apples.
 */
public class MagiciumAppleItem extends Item {
    private static final int DURATION = 24000; // 20:00

    private static final List<MobEffectInstance> EFFECTS = List.of(
            new MobEffectInstance(MobEffects.ABSORPTION, DURATION),
            new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DURATION),
            new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, DURATION),
            new MobEffectInstance(MobEffects.REGENERATION, DURATION),
            new MobEffectInstance(MobEffects.DAMAGE_BOOST, DURATION),
            new MobEffectInstance(MobEffects.DIG_SPEED, DURATION),
            new MobEffectInstance(MobEffects.NIGHT_VISION, DURATION),
            new MobEffectInstance(MobEffects.FIRE_RESISTANCE, DURATION));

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
