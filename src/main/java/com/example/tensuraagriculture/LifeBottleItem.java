package com.example.tensuraagriculture;

import java.util.List;

import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Drinkable bottles brewed from Life Essence and Hihi'Irokane Ingots. Each
 * type permanently boosts one of the player's stats when consumed.
 */
public class LifeBottleItem extends Item {
    public enum Type {
        EP("tensuraagriculture.life_bottle.ep"),
        MAGICULE("tensuraagriculture.life_bottle.magicule"),
        AURA("tensuraagriculture.life_bottle.aura");

        private final String messageKey;

        Type(String messageKey) {
            this.messageKey = messageKey;
        }
    }

    private final Type type;

    public LifeBottleItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!Config.lifeBottleEnabled(type)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        int max = Config.lifeBottleMaxPerType();
        if (max > 0 && !player.isCreative()
                && LifeBottleData.drinks(player, type) >= max) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.life_bottle.max_reached", max), true);
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player
                && Config.lifeBottleEnabled(type)) {
            double boost = apply(player);
            player.displayClientMessage(Component.translatable(type.messageKey,
                    String.format(java.util.Locale.ROOT, "%.0f%%",
                            (boost - 1.0) * 100.0)), true);
        }
        if (!entity.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        return stack;
    }

    /** Boost for the next drink: full configured boost, or halved per prior drink. */
    private double effectiveBoost(Player player) {
        double boost = Config.lifeBottleBoost();
        if (!Config.lifeBottleDiminishingReturns() || player.isCreative()) {
            return boost;
        }
        return 1.0 + (boost - 1.0) * Math.pow(Config.lifeBottleDiminishingFactor(), LifeBottleData.drinks(player, type));
    }

    /** Applies the boost and records the drink; returns the boost used. */
    private double apply(Player player) {
        double boost = effectiveBoost(player);
        if (!player.isCreative()) {
            LifeBottleData.recordDrink(player, type);
        }
        applyBoost(player, type, boost);
        return boost;
    }

    /** Applies a stat boost for the given bottle type. */
    public static void applyBoost(Player player, Type type) {
        applyBoost(player, type, Config.lifeBottleBoost());
    }

    /** Applies the given stat multiplier for the bottle type. */
    public static void applyBoost(Player player, Type type, double boost) {
        switch (type) {
            case EP -> EnergyHelper.multiplyMaxEP(player, boost);
            case MAGICULE -> EnergyHelper.setMaxMagicule(player,
                    EnergyHelper.getBaseMaxMagicule(player) * boost);
            case AURA -> EnergyHelper.setMaxAura(player,
                    EnergyHelper.getBaseMaxAura(player) * boost);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        double percent = (Config.lifeBottleBoost() - 1.0) * 100.0;
        tooltip.add(Component.translatable(
                "tensuraagriculture.life_bottle." + type.name().toLowerCase(java.util.Locale.ROOT) + ".tooltip",
                String.format(java.util.Locale.ROOT, "%.0f%%", percent))
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
