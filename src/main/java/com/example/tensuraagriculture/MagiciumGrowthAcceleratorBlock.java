package com.example.tensuraagriculture;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Magicium-tier growth accelerator. Works like the MA growth accelerators but
 * stronger: every ~tick_seconds (randomized +/-10% each cycle) it applies
 * growth_multiplier randomTicks to the first bonemeatable block within range
 * above, with no fuel cost — it always works. Range and throughput both beat
 * the Awakened Supremium accelerator (63 vs 54, 5 ticks vs 1 per cycle).
 * When crops_only is set, only Mystical Agriculture crops are affected.
 */
public class MagiciumGrowthAcceleratorBlock extends Block {
    public MagiciumGrowthAcceleratorBlock(Properties properties) {
        super(properties);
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
        // Keep the tick scheduled even while disabled so re-enabling the
        // feature revives already-placed accelerators.
        if (Config.growthAcceleratorEnabled()) {
            BlockPos cropPos = findBonemealable(level, pos);
            if (cropPos != null) {
                BlockState cropState = level.getBlockState(cropPos);
                for (int i = 0; i < Config.growthAcceleratorGrowthMultiplier(); i++) {
                    cropState.randomTick(level, cropPos, random);
                }
            }
        }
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
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tensuraagriculture.tooltip.growth_accelerator.grows")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tensuraagriculture.tooltip.growth_accelerator.range",
                Component.literal(String.valueOf(Config.growthAcceleratorRange()))
                        .withStyle(ChatFormatting.RED))
                .withStyle(ChatFormatting.GRAY));
        // No mod-name line: JEI already appends the mod's display name to
        // item tooltips, so adding our own would show it twice.
    }
}
