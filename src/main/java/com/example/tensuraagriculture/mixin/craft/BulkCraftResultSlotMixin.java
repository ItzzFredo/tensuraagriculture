package com.example.tensuraagriculture.mixin.craft;

import java.util.Optional;

import com.example.tensuraagriculture.BulkCraftRecipes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Vanilla {@code ResultSlot.onTake} shrinks every input slot by exactly
 * one item — {@code getRemainingItems} only decides what goes back, not
 * how much is consumed. Bulk recipes (essence_craft, skill_potion)
 * require exact stack counts, so for those every matched stack must be
 * consumed whole. Covers the crafting table, the 2x2 inventory grid and
 * shift-click, since all of them funnel through onTake.
 */
@Mixin(ResultSlot.class)
public abstract class BulkCraftResultSlotMixin {
    @Shadow @Final private CraftingContainer craftSlots;

    @Unique private boolean tensuraagriculture$consumeWhole;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void tensuraagriculture$captureRecipe(Player player, ItemStack stack,
            CallbackInfo ci) {
        tensuraagriculture$consumeWhole = false;
        CraftingInput.Positioned positioned = craftSlots.asPositionedCraftInput();
        Optional<RecipeHolder<CraftingRecipe>> recipe = player.level().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, positioned.input(), player.level());
        tensuraagriculture$consumeWhole = recipe
                .map(holder -> BulkCraftRecipes.isBulk(holder.value()))
                .orElse(false);
    }

    @Redirect(method = "onTake",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/CraftingContainer;removeItem(II)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack tensuraagriculture$removeWhole(CraftingContainer container, int slot,
            int amount) {
        if (tensuraagriculture$consumeWhole) {
            ItemStack current = container.getItem(slot);
            amount = current.isEmpty() ? 0 : current.getCount();
        }
        return container.removeItem(slot, amount);
    }
}
