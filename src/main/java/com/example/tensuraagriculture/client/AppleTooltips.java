package com.example.tensuraagriculture.client;

import java.util.List;

import com.example.tensuraagriculture.AppleBuffTooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Shift-tooltips for food items whose buff lists aren't visible in-game:
 * Tensura's silver apples (values mirror TensuraFoodProperties) and the
 * vanilla golden/enchanted golden apples (values mirror Foods).
 */
public final class AppleTooltips {
    private AppleTooltips() {
    }

    private record Buff(Holder<MobEffect> effect, int durationTicks, int amplifier) {
    }

    private static final ResourceLocation MAGICULE_REGENERATION =
            ResourceLocation.fromNamespaceAndPath("tensura", "magicule_regeneration");

    private static Holder<MobEffect> magiculeRegeneration() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(MAGICULE_REGENERATION).orElse(null);
    }

    public static void append(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            return;
        }

        List<Buff> buffs = switch (id.getNamespace() + ":" + id.getPath()) {
            case "tensura:silver_apple" -> List.of(
                    new Buff(magiculeRegeneration(), 1200, 1),
                    new Buff(MobEffects.DIG_SPEED, 2400, 0));
            case "tensura:enchanted_silver_apple" -> List.of(
                    new Buff(magiculeRegeneration(), 1200, 3),
                    new Buff(MobEffects.DAMAGE_RESISTANCE, 6000, 0),
                    new Buff(MobEffects.DIG_SPEED, 2400, 1));
            // Foods.GOLDEN_APPLE / ENCHANTED_GOLDEN_APPLE
            case "minecraft:golden_apple" -> List.of(
                    new Buff(MobEffects.REGENERATION, 100, 1),
                    new Buff(MobEffects.ABSORPTION, 2400, 0));
            case "minecraft:enchanted_golden_apple" -> List.of(
                    new Buff(MobEffects.REGENERATION, 400, 1),
                    new Buff(MobEffects.DAMAGE_RESISTANCE, 6000, 0),
                    new Buff(MobEffects.FIRE_RESISTANCE, 6000, 0),
                    new Buff(MobEffects.ABSORPTION, 2400, 3));
            default -> null;
        };
        if (buffs == null) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        if (Screen.hasShiftDown()) {
            tooltip.add(AppleBuffTooltip.header());
            for (Buff buff : buffs) {
                if (buff.effect() != null) {
                    AppleBuffTooltip.addEffect(tooltip, buff.effect(), buff.durationTicks(), buff.amplifier());
                }
            }
        } else {
            tooltip.add(AppleBuffTooltip.holdShift());
        }
    }
}
