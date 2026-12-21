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
 * Shift-tooltips for Tensura's silver apples. Their effects live in Tensura's
 * FoodProperties (TensuraFoodProperties.SILVER_APPLE / ENCHANTED_SILVER_APPLE),
 * so the values below mirror that data; update them if Tensura changes it.
 */
public final class TensuraAppleTooltips {
    private TensuraAppleTooltips() {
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
        if (id == null || !"tensura".equals(id.getNamespace())) {
            return;
        }

        List<Buff> buffs = switch (id.getPath()) {
            case "silver_apple" -> List.of(
                    new Buff(magiculeRegeneration(), 1200, 1),
                    new Buff(MobEffects.DIG_SPEED, 2400, 0));
            case "enchanted_silver_apple" -> List.of(
                    new Buff(magiculeRegeneration(), 1200, 3),
                    new Buff(MobEffects.DAMAGE_RESISTANCE, 6000, 0),
                    new Buff(MobEffects.DIG_SPEED, 2400, 1));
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
