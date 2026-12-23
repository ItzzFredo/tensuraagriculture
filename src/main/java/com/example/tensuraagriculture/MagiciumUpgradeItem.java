package com.example.tensuraagriculture;

import java.util.List;

import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;
import com.blakebr0.mysticalagriculture.api.machine.MachineUpgradeTier;
import com.blakebr0.mysticalagriculture.item.MachineUpgradeItem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Top-tier machine upgrade, one step above Awakened Supremium. It reports
 * AWAKENED_SUPREMIUM through MA's upgrade API (the tier enum cannot be
 * extended); mixins into the five upgradeable tile entities substitute
 * Magicium's better stats while this item is installed.
 *
 * Compared to Awakened Supremium: same operation speed (already at the
 * one-tick floor), 2/3 fuel usage per tick, ~1.7x fuel buffer, and +4
 * harvest range on the Harvester.
 */
public class MagiciumUpgradeItem extends MachineUpgradeItem {
    public MagiciumUpgradeItem() {
        super(MachineUpgradeTier.AWAKENED_SUPREMIUM);
    }

    /** Keeps the previous stacksTo(16) — the parent ctor takes no Properties. */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 16;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        var pos = context.getClickedPos();
        if (level.getBlockEntity(pos) instanceof IUpgradeableMachine machine) {
            // Magicium is the top tier: it may replace any installed upgrade,
            // including an Awakened Supremium one (which reports the same
            // enum value and would fail MA's strict canApplyUpgrade check).
            MachineUpgradeTier current = machine.getMachineTier();
            if (current == null
                    || current.getValue() <= MachineUpgradeTier.AWAKENED_SUPREMIUM.getValue()) {
                ItemStack hand = context.getItemInHand();
                ItemStack old = machine.applyUpgrade(this);
                hand.shrink(1);
                if (!old.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, old.copy()));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.FAIL;
    }

    /**
     * Same shift-for-stats tooltip as MA's MachineUpgradeItem, showing
     * Magicium's effective values so they can be compared directly with
     * Awakened Supremium's (200x speed / 96x fuel / 7x capacity / +6 area).
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
            List<Component> tooltip, TooltipFlag flag) {
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.stat_speed",
                    Component.literal("200").withStyle(ChatFormatting.GOLD)));
            tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.stat_fuel_rate",
                    Component.literal("64").withStyle(ChatFormatting.GOLD)));
            tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.stat_fuel_capacity",
                    Component.literal("12").withStyle(ChatFormatting.GOLD)));
            tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.stat_area",
                    Component.literal("10").withStyle(ChatFormatting.GOLD)));
        } else {
            tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.hold_shift")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
