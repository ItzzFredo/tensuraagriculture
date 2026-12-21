package com.example.tensuraagriculture;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Tool tier for the Magicium Paxel. Tensura's own {@code TensuraToolTiers}
 * tops out at Hihi'Irokane, so Magicium gets a dedicated tier that beats it
 * on every stat. Mining-level gating uses the netherite tag, same as
 * Hihi'Irokane.
 */
public final class MagiciumToolTier implements Tier {
    public static final MagiciumToolTier INSTANCE = new MagiciumToolTier();

    private MagiciumToolTier() {
    }

    @Override
    public int getUses() {
        return 5000;
    }

    @Override
    public float getSpeed() {
        return 32.0F;
    }

    @Override
    public float getAttackDamageBonus() {
        return 90.0F;
    }

    @Override
    public net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() {
        return BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
    }

    @Override
    public int getEnchantmentValue() {
        return 60;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(ModItems.MAGICIUM_INGOT.get());
    }
}
