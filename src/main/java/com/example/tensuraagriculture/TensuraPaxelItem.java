package com.example.tensuraagriculture;

import java.util.List;
import java.util.Optional;

import io.github.manasmods.tensura.item.TensuraToolTiers;
import net.minecraft.world.item.Tiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * A 3-in-1 tool combining pickaxe, axe and shovel functionality.
 * Stats come from the Tensura material's {@link Tier}.
 */
public class TensuraPaxelItem extends TieredItem {
    public TensuraPaxelItem(Tier tier, Item.Properties properties) {
        super(tier, properties
                .attributes(DiggerItem.createAttributes(tier, axeDamage(tier), axeSpeed(tier)))
                .component(DataComponents.TOOL, createTool(tier)));
    }

    // Matches the attack damage/speed modifiers Tensura gives each material's axe,
    // and vanilla's own axe modifiers for vanilla tiers.
    private static float axeDamage(Tier tier) {
        if (tier == TensuraToolTiers.SILVER) return 6.0F;
        if (tier == MagiciumToolTier.INSTANCE) return 5.0F;
        if (tier instanceof TensuraToolTiers) return 5.0F;
        if (tier instanceof Tiers v) {
            return switch (v) {
                case STONE -> 7.0F;
                case DIAMOND, NETHERITE -> 5.0F;
                default -> 6.0F;
            };
        }
        return 1.0F;
    }

    private static float axeSpeed(Tier tier) {
        if (tier instanceof TensuraToolTiers t) {
            return switch (t) {
                case SILVER -> -3.1F;
                case LOW_MAGISTEEL -> -3.0F;
                case HIGH_MAGISTEEL, MITHRIL, ORICHALCUM -> -2.9F;
                case PURE_MAGISTEEL, ADAMANTITE -> -2.8F;
                case HIHIIROKANE -> -2.7F;
            };
        }
        if (tier == MagiciumToolTier.INSTANCE) return -2.6F;
        if (tier instanceof Tiers v) {
            return switch (v) {
                case WOOD, STONE -> -3.2F;
                case IRON -> -3.1F;
                default -> -3.0F;
            };
        }
        return -2.8F;
    }

    private static Tool createTool(Tier tier) {
        return new Tool(List.of(
                Tool.Rule.deniesDrops(tier.getIncorrectBlocksForDrops()),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, tier.getSpeed()),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, tier.getSpeed()),
                Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_SHOVEL, tier.getSpeed())
        ), 1.0F, 1);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility itemAbility) {
        return Config.paxelsEnabled()
                && (ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(itemAbility)
                || ItemAbilities.DEFAULT_AXE_ACTIONS.contains(itemAbility)
                || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(itemAbility));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return Config.paxelsEnabled();
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!Config.paxelsEnabled()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState state = level.getBlockState(pos);

        // Axe actions: strip, scrape, wax off
        BlockState modified = state.getToolModifiedState(context, ItemAbilities.AXE_STRIP, false);
        SoundEvent sound = SoundEvents.AXE_STRIP;
        int levelEvent = -1;
        if (modified == null) {
            modified = state.getToolModifiedState(context, ItemAbilities.AXE_SCRAPE, false);
            sound = SoundEvents.AXE_SCRAPE;
            levelEvent = 3005;
        }
        if (modified == null) {
            modified = state.getToolModifiedState(context, ItemAbilities.AXE_WAX_OFF, false);
            sound = SoundEvents.AXE_WAX_OFF;
            levelEvent = 3004;
        }
        if (modified != null) {
            level.playSound(player, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (levelEvent != -1) {
                level.levelEvent(player, levelEvent, pos, 0);
            }
            return applyModified(level, pos, player, context, modified);
        }

        // Shovel actions: flatten, douse
        if (context.getClickedFace() != Direction.DOWN) {
            BlockState flattened = state.getToolModifiedState(context, ItemAbilities.SHOVEL_FLATTEN, false);
            if (flattened != null && level.getBlockState(pos.above()).isAir()) {
                level.playSound(player, pos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 1.0F, 1.0F);
                return applyModified(level, pos, player, context, flattened);
            }
            BlockState doused = state.getToolModifiedState(context, ItemAbilities.SHOVEL_DOUSE, false);
            if (doused != null) {
                if (!level.isClientSide()) {
                    level.levelEvent(null, 1009, pos, 0);
                }
                return applyModified(level, pos, player, context, doused);
            }
        }

        return InteractionResult.PASS;
    }

    private InteractionResult applyModified(Level level, BlockPos pos, Player player, UseOnContext context, BlockState newState) {
        level.setBlock(pos, newState, 11);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
        if (player != null) {
            context.getItemInHand().hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
