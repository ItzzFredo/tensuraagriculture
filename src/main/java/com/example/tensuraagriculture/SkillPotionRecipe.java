package com.example.tensuraagriculture;

import java.util.Optional;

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
 * Shapeless recipe: one skill essence + one catalyst (the catalyst item id is
 * read from the config at match time, so pack makers can rebalance without
 * touching recipe files). One recipe JSON per potion kind selects the output.
 */
public class SkillPotionRecipe implements CraftingRecipe {
    private final SkillPotionItem.Kind kind;

    public SkillPotionRecipe(SkillPotionItem.Kind kind) {
        this.kind = kind;
    }

    public SkillPotionItem.Kind getKind() { return kind; }

    private static Item essenceItem() {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("mysticalagriculture:skill_essence"))
                .orElse(Items.AIR);
    }

    private static Item catalystItem(String configName) {
        ResourceLocation rl = ResourceLocation.tryParse(Config.skillPotionCatalyst(configName));
        if (rl == null) {
            return Items.AIR;
        }
        return BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
    }

    private static boolean isEssence(ItemStack stack) {
        Item essence = essenceItem();
        return essence != Items.AIR && stack.is(essence);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (!Config.potionEnabled(kind)) {
            return false;
        }
        Item catalyst = catalystItem(kind.configName());
        if (catalyst == Items.AIR) {
            return false;
        }
        int essence = 0;
        int cat = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isEssence(stack)) {
                essence += stack.getCount();
            } else if (stack.is(catalyst)) {
                cat += stack.getCount();
            } else {
                return false;
            }
        }
        return essence == Config.skillPotionEssenceCount(kind.configName()) && cat == 1;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    /**
     * matches() requires the exact essence count plus one catalyst, so
     * every matched stack is consumed whole — the vanilla default would
     * only shrink each slot by one item (a stack of essence would craft
     * a potion for a single essence).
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
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        var item = ModItems.SKILL_POTIONS.get(kind);
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        Item essence = essenceItem();
        Item catalyst = catalystItem(kind.configName());
        if (essence != Items.AIR) {
            list.add(Ingredient.of(essence));
        }
        if (catalyst != Items.AIR) {
            list.add(Ingredient.of(catalyst));
        }
        return list;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SKILL_POTION_SERIALIZER.get();
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }

    private static SkillPotionRecipe fromName(String name) {
        SkillPotionItem.Kind kind = SkillPotionItem.Kind.byName(name);
        return new SkillPotionRecipe(kind == null ? SkillPotionItem.Kind.COMMON : kind);
    }

    /** JSON shape: {"type":"tensuraagriculture:skill_potion","potion":"common"} */
    public static class Serializer implements RecipeSerializer<SkillPotionRecipe> {
        public static final MapCodec<SkillPotionRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        com.mojang.serialization.Codec.STRING.fieldOf("potion")
                                .forGetter(r -> r.kind.configName()))
                .apply(inst, SkillPotionRecipe::fromName));

        public static final StreamCodec<RegistryFriendlyByteBuf, SkillPotionRecipe> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, r -> r.kind.configName(),
                        SkillPotionRecipe::fromName);

        @Override
        public MapCodec<SkillPotionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SkillPotionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
