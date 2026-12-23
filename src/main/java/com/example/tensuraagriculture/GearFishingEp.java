package com.example.tensuraagriculture;

import io.github.manasmods.tensura.registry.item.misc.TensuraDataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

/**
 * Gear Evolution only awards EP from mining and kills; fishing rods chained
 * through addon_chains would never gain EP. This grants a small amount of EP
 * per catch, stored in the same Tensura data components Gear Evolution reads
 * (EP / MAX_EP on the rod stack).
 *
 * The award only applies when the stack already carries EP components, which
 * Gear Evolution writes when it recognizes the item as part of a chain. With
 * Gear Evolution absent the components are never set, so this is a no-op.
 */
public final class GearFishingEp {
    private GearFishingEp() {
    }

    public static void onItemFished(ItemFishedEvent event) {
        double amount = Config.fishingEpPerCatch();
        if (amount <= 0.0) {
            return;
        }
        // getUseItem() is empty by the time the catch lands (reeling already
        // stopped), so check it first, then main hand, then off hand.
        net.minecraft.world.entity.player.Player player = event.getEntity();
        ItemStack rod = firstRod(player.getUseItem(), player.getMainHandItem(),
                player.getOffhandItem());
        if (rod == null) {
            return;
        }
        DataComponentType<Double> epType = TensuraDataComponents.EP.get();
        DataComponentType<Double> maxType = TensuraDataComponents.MAX_EP.get();
        Double max = rod.get(maxType);
        if (max == null) {
            // Gear Evolution has not claimed this stack; nothing consumes EP.
            return;
        }
        double current = rod.getOrDefault(epType, 0.0);
        double updated = Math.min(max, current + amount);
        if (updated > current) {
            rod.set(epType, updated);
        }
    }

    private static ItemStack firstRod(ItemStack... candidates) {
        for (ItemStack stack : candidates) {
            if (stack != null && !stack.isEmpty()
                    && stack.getItem() instanceof net.minecraft.world.item.FishingRodItem) {
                return stack;
            }
        }
        return null;
    }
}
