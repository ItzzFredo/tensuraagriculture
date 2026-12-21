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

    /** Storage blocks for the Magicium gear line (coal, ingot, gemstone). */
    public static final DeferredBlock<Block> MAGICIUM_COAL_BLOCK = BLOCKS.register(
            "magicium_coal_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .strength(5.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> MAGICIUM_INGOT_BLOCK = BLOCKS.register(
            "magicium_ingot_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .strength(5.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL)
                    .requiresCorrectToolForDrops()));
    public static final DeferredBlock<Block> MAGICIUM_GEMSTONE_BLOCK = BLOCKS.register(
            "magicium_gemstone_block",
            () -> new Block(BlockBehaviour.Properties.of()
                    .strength(5.0F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.GLASS)
                    .requiresCorrectToolForDrops()));

    /** Magicium-tier growth accelerator powered by an internal magicule buffer. */
    public static final DeferredBlock<MagiciumGrowthAcceleratorBlock> MAGICIUM_GROWTH_ACCELERATOR = BLOCKS.register(
            "magicium_growth_accelerator",
            () -> new MagiciumGrowthAcceleratorBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 8.0F)
                    .sound(net.minecraft.world.level.block.SoundType.STONE)
                    .requiresCorrectToolForDrops()));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
