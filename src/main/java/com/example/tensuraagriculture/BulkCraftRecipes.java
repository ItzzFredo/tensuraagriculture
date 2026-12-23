package com.example.tensuraagriculture;

import net.minecraft.world.item.crafting.Recipe;

/**
 * Recipes whose matches() requires exact stack counts and whose inputs
 * must be consumed WHOLE — vanilla crafting always shrinks each input
 * slot by exactly one item, so these types are handled by mixins in
 * ResultSlot.onTake and CrafterBlock.dispenseFrom.
 */
public final class BulkCraftRecipes {
    private BulkCraftRecipes() {}

    public static boolean isBulk(Recipe<?> recipe) {
        return recipe instanceof EssenceCraftRecipe
                || recipe instanceof SkillPotionRecipe;
    }
}
