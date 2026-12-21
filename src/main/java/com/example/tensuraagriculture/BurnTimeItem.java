package com.example.tensuraagriculture;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/** Fuel item with a fixed burn time (like Agradditions' essence coals). */
public class BurnTimeItem extends Item {
    private final int burnTime;

    public BurnTimeItem(int burnTime, Item.Properties properties) {
        super(properties);
        this.burnTime = burnTime;
    }

    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return burnTime;
    }
}
