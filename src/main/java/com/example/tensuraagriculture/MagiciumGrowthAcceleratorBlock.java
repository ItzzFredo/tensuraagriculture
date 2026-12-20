package com.example.tensuraagriculture;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Magicium-tier growth accelerator. Works like the MA growth accelerators:
 * every ~tick_seconds (randomized +/-10% each cycle) it applies
 * growth_multiplier randomTicks to the first bonemeatable block within range
 * above, draining magicule_per_tick per tick from an internal buffer. The
 * buffer is refilled by right-clicking with Tensura magic crystals. Unlike
 * the MA accelerators there is no free lunch: every growth tick costs
 * magicule. When crops_only is set, only Mystical Agriculture crops are
 * affected.
 */
public class MagiciumGrowthAcceleratorBlock extends Block implements EntityBlock {
    public MagiciumGrowthAcceleratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MagiciumGrowthAcceleratorBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        level.scheduleTick(pos, this, nextDelayTicks(level.random));
    }

    /** MA-style randomized cycle: seconds * (0.9..1.1), floored, in ticks. */
    private static int nextDelayTicks(RandomSource random) {
        double factor = 0.9 + random.nextDouble() * 0.2;
        return Math.max(20, (int) (Config.growthAcceleratorTickSeconds() * factor) * 20);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.getBlockEntity(pos, ModBlockEntities.MAGICIUM_GROWTH_ACCELERATOR.get())
                .ifPresent(core -> {
                    double cost = Config.growthAcceleratorMagiculePerTick();
                    int wanted = Config.growthAcceleratorGrowthMultiplier();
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
        level.scheduleTick(pos, this, nextDelayTicks(random));
    }

    /** First growable block in the column above, or null. */
    private static BlockPos findBonemealable(ServerLevel level, BlockPos pos) {
        int range = Config.growthAcceleratorRange();
        boolean cropsOnly = Config.growthAcceleratorCropsOnly();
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
        Double fuel = Config.growthAcceleratorFuelFor(stack.getItem());
        if (fuel == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        var be = level.getBlockEntity(pos, ModBlockEntities.MAGICIUM_GROWTH_ACCELERATOR.get());
        if (be.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        MagiciumGrowthAcceleratorBlockEntity core = be.get();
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
        return level.getBlockEntity(pos, ModBlockEntities.MAGICIUM_GROWTH_ACCELERATOR.get())
                .map(core -> (int) Math.min(15, core.getBuffer() / Math.max(1.0, Config.growthAcceleratorBufferSize()) * 15))
                .orElse(0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tensuraagriculture.tooltip.growth_accelerator.grows"));
        tooltip.add(Component.translatable("tensuraagriculture.tooltip.growth_accelerator.range",
                Component.literal(String.valueOf(Config.growthAcceleratorRange()))
                        .withStyle(ChatFormatting.GOLD)));
        double perCycle = Config.growthAcceleratorMagiculePerTick() * Config.growthAcceleratorGrowthMultiplier();
        tooltip.add(Component.translatable("tensuraagriculture.tooltip.growth_accelerator.fuel",
                String.format("%.1f", perCycle)));
        tooltip.add(Component.translatable("tensuraagriculture.tooltip.growth_accelerator.mod")
                .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
    }
}
