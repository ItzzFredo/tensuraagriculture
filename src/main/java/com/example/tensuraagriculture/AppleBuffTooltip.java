package com.example.tensuraagriculture;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Shared formatting for food-item buff tooltips, mirroring Agradditions'
 * EssenceAppleItem: a "Gives Buffs:" header followed by one gray
 * " - Name Amp (MM:SS)" line per effect, or "Hold SHIFT for info".
 */
public final class AppleBuffTooltip {
    private AppleBuffTooltip() {
    }

    public static Component header() {
        return Component.translatable("tensuraagriculture.tooltip.gives_buffs")
                .withStyle(ChatFormatting.GRAY);
    }

    public static Component holdShift() {
        return Component.translatable("tensuraagriculture.tooltip.hold_shift_for_info")
                .withStyle(ChatFormatting.GRAY);
    }

    public static void addEffect(List<Component> tooltip, Holder<MobEffect> effect,
            int durationTicks, int amplifier) {
        int seconds = durationTicks / 20;
        String duration = String.format("%d:%02d", seconds / 60, seconds % 60);
        String line = String.format(" - %s %s (%s)",
                effect.value().getDisplayName().getString(), roman(amplifier + 1), duration);
        tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
    }

    public static void addEffect(List<Component> tooltip, MobEffectInstance instance) {
        addEffect(tooltip, instance.getEffect(), instance.getDuration(), instance.getAmplifier());
    }

    private static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> String.valueOf(level);
        };
    }
}
