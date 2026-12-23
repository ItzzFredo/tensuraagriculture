package com.example.tensuraagriculture.mixin.craft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.tensuraagriculture.BulkCraftRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The crafter auto-crafter shrinks every grid stack by exactly one item
 * after a successful craft — same vanilla assumption as ResultSlot. For
 * bulk recipes every matched stack must be consumed whole instead.
 */
@Mixin(CrafterBlock.class)
public abstract class BulkCraftCrafterMixin {
    @Unique private static final ThreadLocal<Boolean> tensuraagriculture$consumeWhole =
            ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "dispenseFrom", at = @At("HEAD"))
    private void tensuraagriculture$flagRecipe(BlockState state, ServerLevel level,
            BlockPos pos, CallbackInfo ci) {
        tensuraagriculture$consumeWhole.set(Boolean.FALSE);
        if (level.getBlockEntity(pos) instanceof CrafterBlockEntity crafter) {
            CrafterBlock.getPotentialResults(level, crafter.asCraftInput())
                    .ifPresent((RecipeHolder<CraftingRecipe> holder) ->
                            tensuraagriculture$consumeWhole.set(
                                    BulkCraftRecipes.isBulk(holder.value())));
        }
    }

    @Inject(method = "dispenseFrom", at = @At("TAIL"))
    private void tensuraagriculture$clearFlag(BlockState state, ServerLevel level,
            BlockPos pos, CallbackInfo ci) {
        tensuraagriculture$consumeWhole.remove();
    }

    @Redirect(method = "lambda$dispenseFrom$0",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private static void tensuraagriculture$shrinkWhole(ItemStack stack, int amount) {
        if (tensuraagriculture$consumeWhole.get()) {
            amount = stack.getCount();
        }
        stack.shrink(amount);
    }
}
