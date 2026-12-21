package com.example.tensuraagriculture;

import com.blakebr0.mysticalagriculture.api.crop.CropTier;
import com.blakebr0.mysticalagriculture.api.crop.ICropTierProvider;
import com.blakebr0.mysticalagriculture.api.farmland.FarmlandConverter;
import com.blakebr0.mysticalagriculture.api.farmland.IFarmlandConverter;
import com.blakebr0.mysticalagriculture.config.ModConfigs;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

/**
 * Magicium Essence. Besides being the tier material, right-clicking farmland
 * with it converts the block to Magicium Farmland (and converts between
 * essence-farmland tiers both ways), exactly like MA's tier essence items.
 * Respects MA's essenceFarmlandConversion config.
 */
public class MagiciumEssenceItem extends Item implements IFarmlandConverter, ICropTierProvider {
    public MagiciumEssenceItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!ModConfigs.ESSENCE_FARMLAND_CONVERSION.get()) {
            return InteractionResult.PASS;
        }
        return FarmlandConverter.convert(this, context);
    }

    @Override
    public Block getConvertedFarmland() {
        return ModBlocks.MAGICIUM_FARMLAND.get();
    }

    @Override
    public CropTier getTier() {
        return TensuraCrops.MAGICIUM;
    }
}
