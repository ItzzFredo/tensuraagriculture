package com.example.tensuraagriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Magicium-tier growth accelerator. Place it under farmland like the MA
 * growth accelerators: every tick_seconds it applies growth_multiplier
 * randomTicks to the first bonemealable block within vertical_range above,
 * draining magicule_per_tick per tick from an internal buffer. The buffer is
 * refilled by right-clicking the core with Tensura magic crystals. Cores in
 * one contiguous vertical stack are capped by growth_core.max_stack.
 */
public class MagiculeGrowthCoreBlock extends Block implements EntityBlock {
    public MagiculeGrowthCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MagiculeGrowthCoreBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        level.scheduleTick(pos, this, Config.growthCoreTickTicks());
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Position within the contiguous vertical stack of cores; only the
        // bottom max_stack cores stay active.
        int stackIndex = 1;
        for (BlockPos below = pos.below(); level.getBlockState(below).is(this); below = below.below()) {
            stackIndex++;
        }
        if (stackIndex <= Config.growthCoreMaxStack()) {
            level.getBlockEntity(pos, ModBlockEntities.MAGICULE_GROWTH_CORE.get())
                    .ifPresent(core -> {
                        double cost = Config.growthCoreMagiculePerTick();
                        int wanted = Config.growthCoreGrowthMultiplier();
                        if (cost > 0.0 && core.getBuffer() > 0.0) {
                            BlockPos cropPos = findBonemealable(level, pos);
                            if (cropPos != null) {
                                BlockState cropState = level.getBlockState(cropPos);
                                for (int i = 0; i < wanted && core.getBuffer() >= cost; i++) {
                                    cropState.randomTick(level, cropPos, random);
                                    core.setBuffer(core.getBuffer() - cost);
                                }
                                core.setChanged();
                            }
                        }
                    });
        }
        level.scheduleTick(pos, this, Config.growthCoreTickTicks());
    }

    /** First growable block in the column above, or null. */
    private static BlockPos findBonemealable(ServerLevel level, BlockPos pos) {
        int range = Config.growthCoreVerticalRange();
        boolean cropsOnly = Config.growthCoreCropsOnly();
        for (int dy = 2; dy <= range + 2; dy++) {
            BlockPos p = pos.above(dy);
            Block block = level.getBlockState(p).getBlock();
            if (block instanceof BonemealableBlock
                    && (!cropsOnly || block instanceof com.blakebr0.mysticalagriculture.block.MysticalCropBlock)) {
                return p;
            }
        }
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        Double fuel = Config.growthCoreFuelFor(stack.getItem());
        if (fuel == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        var be = level.getBlockEntity(pos, ModBlockEntities.MAGICULE_GROWTH_CORE.get());
        if (be.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        MagiculeGrowthCoreBlockEntity core = be.get();
        core.setBuffer(core.getBuffer() + fuel);
        core.setChanged();
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos, ModBlockEntities.MAGICULE_GROWTH_CORE.get())
                .map(core -> (int) Math.min(15, core.getBuffer() / Math.max(1.0, Config.growthCoreBufferSize()) * 15))
                .orElse(0);
    }
}
