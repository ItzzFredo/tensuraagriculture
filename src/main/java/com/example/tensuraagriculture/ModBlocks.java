package com.example.tensuraagriculture;

import com.blakebr0.mysticalagriculture.block.InfusedFarmlandBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(TensuraAgriculture.MODID);

    /**
     * Magicium tier farmland. InfusedFarmlandBlock pulls its properties from
     * vanilla farmland and registers itself in MA's FARMLANDS list, so hoe
     * tilling converters and JEI pick it up automatically.
     */
    public static final DeferredBlock<Block> MAGICIUM_FARMLAND = BLOCKS.register(
            "magicium_farmland",
            () -> new InfusedFarmlandBlock(TensuraCrops.MAGICIUM));

    /** Magicium-tier growth accelerator powered by an internal magicule buffer. */
    public static final DeferredBlock<MagiculeGrowthCoreBlock> MAGICULE_GROWTH_CORE = BLOCKS.register(
            "magicule_growth_core",
            () -> new MagiculeGrowthCoreBlock(BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.STONE)
                    .requiresCorrectToolForDrops()));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
