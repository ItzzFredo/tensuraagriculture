package com.example.tensuraagriculture.mixin.prodigy;

import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.example.tensuraagriculture.TensuraPaxelItem;
import com.example.tensuraagriculture.prodigy.ProdigyEffects;
import com.example.tensuraagriculture.prodigy.ProdigyEvents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Tinkerer node: Tensura paxels lose less durability per use. The
 * discount is probabilistic so amount=1 hits still benefit (e.g. 15%
 * durability -> 15% chance the point of damage is skipped).
 */
@Mixin(ItemStack.class)
public abstract class ItemStackDurabilityMixin {

    @Redirect(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/entity/LivingEntity;"
                    + "Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/Item;damageItem("
                            + "Lnet/minecraft/world/item/ItemStack;I"
                            + "Lnet/minecraft/world/entity/LivingEntity;"
                            + "Ljava/util/function/Consumer;)I"))
    private int tensuraagriculture$durabilityDiscount(Item item, ItemStack stack,
            int amount, LivingEntity entity, Consumer<Item> consumer) {
        return item.damageItem(stack, discount(stack, amount, entity), entity, consumer);
    }

    private static int discount(ItemStack stack, int amount, LivingEntity entity) {
        if (amount <= 0 || !(entity instanceof ServerPlayer player)
                || !(stack.getItem() instanceof TensuraPaxelItem)
                || !ProdigyEvents.hasProdigy(player)) {
            return amount;
        }
        double pct = ProdigyEffects.sumParam(player, "tool_durability", "durability");
        if (pct <= 0) {
            return amount;
        }
        double expected = amount * Math.min(95.0, pct) / 100.0;
        int whole = (int) expected;
        int reduction = whole + (player.getRandom().nextDouble() < expected - whole ? 1 : 0);
        return Math.max(0, amount - reduction);
    }
}
