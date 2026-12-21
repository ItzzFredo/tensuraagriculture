package com.example.tensuraagriculture;

import java.util.List;

import com.blakebr0.mysticalagriculture.api.machine.IMachineUpgrade;
import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;
import com.blakebr0.mysticalagriculture.api.machine.MachineUpgradeTier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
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
public class MagiciumUpgradeItem extends Item implements IMachineUpgrade {
    public MagiciumUpgradeItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public MachineUpgradeTier getTier() {
        return MachineUpgradeTier.AWAKENED_SUPREMIUM;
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

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
            List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.line1")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.line2")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.tensuraagriculture.magicium_upgrade.line3")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
