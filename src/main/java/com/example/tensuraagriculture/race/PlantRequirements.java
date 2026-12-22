package com.example.tensuraagriculture.race;

import com.example.tensuraagriculture.Config;

import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.tensura.race.template.EvolutionRequirement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Custom evolution requirements for the plant race line.
 *
 * ConsumeItemRequirement: like Tensura's carrying requirement but labelled
 * "consume" — the items are actually removed from the inventory when the
 * evolution completes (see PlantRace.onRaceEvolution).
 *
 * SoloTrialRequirement: progress is a flag set by PlantRaceEvents when the
 * player lands the final blow on a trial boss with no subordinates near.
 * Its GUI text carries the subordinate-release warning.
 */
public final class PlantRequirements {
    private PlantRequirements() {}

    /** Requirement: hold N of an item; consumed on evolution. */
    public static final class ConsumeItemRequirement extends EvolutionRequirement {
        private final Item item;
        private final int count;

        public ConsumeItemRequirement(Item item, int count) {
            this.item = item;
            this.count = count;
        }

        public Item item() { return item; }
        public int count() { return count; }

        @Override
        public float getProgress(ManasRaceInstance instance, LivingEntity entity) {
            if (!(entity instanceof Player player) || count <= 0) {
                return count <= 0 ? 1.0f : 0.0f;
            }
            return Math.min(1.0f, player.getInventory().countItem(item) / (float) count);
        }

        @Override
        public Component getRequirementComponent(ManasRaceInstance instance, LivingEntity entity) {
            return Component.translatable("tensuraagriculture.evolution_menu.consume_requirement",
                    count, new ItemStack(item).getDisplayName());
        }
    }

    /** Requirement: solo boss trial flag stored in player persistent data. */
    public static final class SoloTrialRequirement extends EvolutionRequirement {
        @Override
        public float getProgress(ManasRaceInstance instance, LivingEntity entity) {
            // Runs client-side in EvolutionScreen — the stat read works
            // there because stats sync; persistent data does not.
            return entity instanceof Player player
                    && PlantRaceData.hasSoloTrial(player) ? 1.0f : 0.0f;
        }

        @Override
        public Component getRequirementComponent(ManasRaceInstance instance, LivingEntity entity) {
            return Component.translatable("tensuraagriculture.evolution_menu.solo_trial_requirement");
        }
    }

    /** Remove the configured evolution items from the player's inventory. */
    public static void consumeEvolutionItems(Player player, PlantStage stage) {
        Config.PlantEvolutionCost cost = Config.plantRaceEvolutionCost(stage.path());
        if (cost == null || cost.itemCount() <= 0) {
            return;
        }
        Item item = resolveItem(cost.itemId());
        if (item == null) {
            return;
        }
        Inventory inv = player.getInventory();
        int remaining = cost.itemCount();
        for (int slot = 0; slot < inv.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.is(item)) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
            if (stack.isEmpty()) {
                inv.setItem(slot, ItemStack.EMPTY);
            }
        }
        inv.setChanged();
        // Clear the trial flag once it has served its purpose.
        if (stage == PlantStage.YGGDRASILIAN) {
            PlantRaceData.clearSoloTrial(player);
        }
    }

    /** Resolve a configured item id; null when blank or unknown. */
    public static Item resolveItem(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        try {
            ResourceLocation rl = ResourceLocation.parse(id);
            return BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The item + count configured for evolving into the given stage. */
    public static ConsumeItemRequirement itemRequirement(PlantStage stage) {
        Config.PlantEvolutionCost cost = Config.plantRaceEvolutionCost(stage.path());
        if (cost == null || cost.itemCount() <= 0) {
            return null;
        }
        Item item = resolveItem(cost.itemId());
        if (item == null) {
            return null;
        }
        return new ConsumeItemRequirement(item, cost.itemCount());
    }

    /** EP requirement value for evolving into the given stage. */
    public static double epRequirement(PlantStage stage) {
        Config.PlantEvolutionCost cost = Config.plantRaceEvolutionCost(stage.path());
        return cost == null ? 0.0 : cost.epRequirement();
    }
}
