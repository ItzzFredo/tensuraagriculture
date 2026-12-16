package com.example.tensuraagriculture;

import java.util.List;

import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Hihi'Irokane Bottle: right-clicking the empty bottle permanently removes
 * EP from the player's max EP (configured cost) and turns it into the
 * filled variant, which is the Life Seed crop's Infusion Altar material.
 * The filled variant is inert.
 */
public class HihiirokaneBottleItem extends Item {
    private final boolean filled;

    public HihiirokaneBottleItem(Properties properties, boolean filled) {
        super(properties);
        this.filled = filled;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (filled || level.isClientSide || !Config.hihiirokaneBottleAvailable()) {
            return InteractionResultHolder.pass(stack);
        }

        double cost = Config.lifeBottleEpCost();
        boolean free = player.hasInfiniteMaterials();
        if (!free && EnergyHelper.getMaxEP(player) < cost) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.hihiirokane_bottle.no_ep",
                    String.format(java.util.Locale.ROOT, "%,.0f", EnergyHelper.getMaxEP(player)),
                    String.format(java.util.Locale.ROOT, "%,.0f", cost)), true);
            return InteractionResultHolder.fail(stack);
        }

        if (!free) {
            EnergyHelper.setBaseMaxEP(player,
                    Math.max(0.0, EnergyHelper.getBaseMaxEP(player) - cost));
            IExistence existence = TensuraStorages.getExistenceFrom(player);
            double maxEp = EnergyHelper.getMaxEP(player);
            if (existence.getEP() > maxEp) {
                existence.setEP(maxEp);
                existence.markDirty();
            }
        }

        ItemStack filledStack = new ItemStack(ModItems.HIHIIROKANE_BOTTLE_FILLED.get());
        if (stack.getCount() == 1) {
            player.setItemInHand(hand, filledStack);
        } else {
            stack.shrink(1);
            if (!player.getInventory().add(filledStack)) {
                player.drop(filledStack, false);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        if (filled) {
            tooltip.add(Component.translatable("tensuraagriculture.hihiirokane_bottle_filled.tooltip")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tensuraagriculture.hihiirokane_bottle.tooltip",
                    String.format(java.util.Locale.ROOT, "%,.0f", Config.lifeBottleEpCost()))
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
