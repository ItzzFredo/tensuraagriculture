package com.example.tensuraagriculture;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Shapeless bulk-conversion recipe: exactly {@code essence_cost} of a
 * crop's essence (default 64) crafts one arbitrary item — used for
 * boss spawn eggs, which vanilla recipes cannot express because
 * ingredients have no count field in 1.21.1.
 *
 * JSON shape:
 * {"type":"tensuraagriculture:spawn_egg","crop":"carrion",
 *  "result":"tensura_neb:carrion_spawn_egg","essence_cost":64}
 * The essence item is always mysticalagriculture:&lt;crop&gt;_essence.
 */
public class SpawnEggRecipe implements CraftingRecipe {
    private final String crop;
    private final ResourceLocation result;
    private final int essenceCost;

    public SpawnEggRecipe(String crop, ResourceLocation result, int essenceCost) {
        this.crop = crop;
        this.result = result;
        this.essenceCost = essenceCost;
    }

    private Item essenceItem() {
        return BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath("mysticalagriculture", crop + "_essence"))
                .orElse(Items.AIR);
    }

    private Item resultItem() {
        return BuiltInRegistries.ITEM.getOptional(result).orElse(Items.AIR);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        Item essence = essenceItem();
        if (essence == Items.AIR || resultItem() == Items.AIR) {
            return false;
        }
        int count = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(essence)) {
                return false;
            }
            count += stack.getCount();
        }
        return count == essenceCost;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Item result = resultItem();
        return result == Items.AIR ? ItemStack.EMPTY : new ItemStack(result);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        Item result = resultItem();
        return result == Items.AIR ? ItemStack.EMPTY : new ItemStack(result);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        Item essence = essenceItem();
        if (essence != Items.AIR) {
            list.add(Ingredient.of(essence));
        }
        return list;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SPAWN_EGG_SERIALIZER.get();
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }

    private static SpawnEggRecipe fromNetwork(String crop, String result, int cost) {
        return new SpawnEggRecipe(crop, ResourceLocation.parse(result), cost);
    }

    /** JSON shape: {"type":"tensuraagriculture:spawn_egg","crop":"...","result":"..."} */
    public static class Serializer implements RecipeSerializer<SpawnEggRecipe> {
        public static final MapCodec<SpawnEggRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        com.mojang.serialization.Codec.STRING.fieldOf("crop")
                                .forGetter(r -> r.crop),
                        com.mojang.serialization.Codec.STRING.fieldOf("result")
                                .forGetter(r -> r.result.toString()),
                        com.mojang.serialization.Codec.INT
                                .optionalFieldOf("essence_cost", 64)
                                .forGetter(r -> r.essenceCost))
                .apply(inst, (crop, result, cost) ->
                        new SpawnEggRecipe(crop, ResourceLocation.parse(result), cost)));

        public static final StreamCodec<RegistryFriendlyByteBuf, SpawnEggRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, r -> r.crop,
                        ByteBufCodecs.STRING_UTF8, r -> r.result.toString(),
                        ByteBufCodecs.VAR_INT, r -> r.essenceCost,
                        SpawnEggRecipe::fromNetwork);

        @Override
        public MapCodec<SpawnEggRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SpawnEggRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
