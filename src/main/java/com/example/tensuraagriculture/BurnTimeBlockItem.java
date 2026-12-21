package com.example.tensuraagriculture;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** BlockItem that also burns as furnace fuel (like Agradditions' coal blocks). */
public class BurnTimeBlockItem extends BlockItem {
    private final int burnTime;

    public BurnTimeBlockItem(Block block, int burnTime, Item.Properties properties) {
        super(block, properties);
        this.burnTime = burnTime;
    }

    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return burnTime;
    }
}
