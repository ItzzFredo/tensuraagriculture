package com.example.tensuraagriculture;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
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
 * Shapeless multi-ingredient recipe with exact stack counts — vanilla
 * ingredients cannot carry counts in 1.21.1, so bulk essence
 * conversions (e.g. boss essence + material essences -> weapon) need
 * this type.
 *
 * The crafting grid must contain EXACTLY the listed items and counts —
 * no more, no less (whole matched stacks are consumed, so players
 * arrange exact amounts; e.g. 128 essence = two 64-stacks).
 *
 * JSON shape:
 * {"type":"tensuraagriculture:essence_craft",
 *  "ingredients":[{"item":"mysticalagriculture:carrion_essence","count":64}, ...],
 *  "result_item":"tensura_neb:white_tiger_azure_dragon_halberd","result_count":1}
 */
public class EssenceCraftRecipe implements CraftingRecipe {
    public record Entry(String item, int count) {}

    private final List<Entry> ingredients;
    private final ResourceLocation result;
    private final int resultCount;

    public EssenceCraftRecipe(List<Entry> ingredients, ResourceLocation result,
            int resultCount) {
        this.ingredients = List.copyOf(ingredients);
        this.result = result;
        this.resultCount = resultCount;
    }

    private Item resultItem() {
        return BuiltInRegistries.ITEM.getOptional(result).orElse(Items.AIR);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (resultItem() == Items.AIR || ingredients.isEmpty()) {
            return false;
        }
        int[] needed = new int[ingredients.size()];
        int[] have = new int[ingredients.size()];
        for (int i = 0; i < ingredients.size(); i++) {
            Item item = BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse(ingredients.get(i).item())).orElse(Items.AIR);
            if (item == Items.AIR) {
                return false;
            }
            needed[i] = ingredients.get(i).count();
        }
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int idx = -1;
            for (int j = 0; j < ingredients.size(); j++) {
                Item want = BuiltInRegistries.ITEM.getOptional(
                        ResourceLocation.parse(ingredients.get(j).item())).orElse(Items.AIR);
                if (stack.is(want)) {
                    idx = j;
                    break;
                }
            }
            if (idx < 0) {
                return false;
            }
            have[idx] += stack.getCount();
        }
        for (int i = 0; i < needed.length; i++) {
            if (have[i] != needed[i]) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Item result = resultItem();
        return result == Items.AIR ? ItemStack.EMPTY
                : new ItemStack(result, resultCount);
    }

    /**
     * matches() requires the grid to contain EXACTLY the listed stacks,
     * so every non-empty slot is consumed whole — the vanilla default
     * would only shrink each slot by one item.
     */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> list = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty()) {
                list.set(i, stack.getCraftingRemainingItem());
            }
        }
        return list;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        Item result = resultItem();
        return result == Items.AIR ? ItemStack.EMPTY
                : new ItemStack(result, resultCount);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (Entry e : ingredients) {
            Item item = BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse(e.item())).orElse(Items.AIR);
            if (item != Items.AIR) {
                list.add(Ingredient.of(item));
            }
        }
        return list;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ESSENCE_CRAFT_SERIALIZER.get();
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.EQUIPMENT;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }

    private static EssenceCraftRecipe fromNetwork(List<Entry> ingredients,
            String result, int resultCount) {
        return new EssenceCraftRecipe(ingredients, ResourceLocation.parse(result),
                resultCount);
    }

    /** JSON shape: {"type":"tensuraagriculture:essence_craft",...} */
    public static class Serializer implements RecipeSerializer<EssenceCraftRecipe> {
        private static final Codec<Entry> ENTRY_CODEC = RecordCodecBuilder.<Entry>mapCodec(inst ->
                inst.group(
                        Codec.STRING.fieldOf("item").forGetter(e -> e.item()),
                        Codec.INT.optionalFieldOf("count", 1).forGetter(e -> e.count()))
                .apply(inst, (item, count) -> new Entry(item, count))).codec();

        private static final Codec<List<Entry>> ENTRY_LIST_CODEC =
                Codec.list(ENTRY_CODEC).validate(list ->
                        list.isEmpty()
                                ? DataResult.error(() -> "essence_craft needs ingredients")
                                : DataResult.success(list));

        private static final Codec<ResourceLocation> RESULT_CODEC =
                Codec.STRING.comapFlatMap(s -> {
                    ResourceLocation rl = ResourceLocation.tryParse(s);
                    return rl == null
                            ? DataResult.error(() -> "Invalid result id: " + s)
                            : DataResult.success(rl);
                }, ResourceLocation::toString);

        public static final MapCodec<EssenceCraftRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        ENTRY_LIST_CODEC.fieldOf("ingredients").forGetter(r -> r.ingredients),
                        RESULT_CODEC.fieldOf("result_item").forGetter(r -> r.result),
                        Codec.INT.optionalFieldOf("result_count", 1).forGetter(r -> r.resultCount))
                .apply(inst, EssenceCraftRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY_STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.STRING_UTF8, Entry::item,
                        ByteBufCodecs.VAR_INT, Entry::count,
                        (item, count) -> new Entry(item, count));

        public static final StreamCodec<RegistryFriendlyByteBuf, EssenceCraftRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.collection(ArrayList::new, ENTRY_STREAM_CODEC),
                        r -> r.ingredients,
                        ByteBufCodecs.STRING_UTF8, r -> r.result.toString(),
                        ByteBufCodecs.VAR_INT, r -> r.resultCount,
                        EssenceCraftRecipe::fromNetwork);

        @Override
        public MapCodec<EssenceCraftRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EssenceCraftRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
