package com.example.tensuraagriculture;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, TensuraAgriculture.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, SkillPotionRecipe.Serializer> SKILL_POTION_SERIALIZER =
            RECIPE_SERIALIZERS.register("skill_potion", SkillPotionRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, EssenceCraftRecipe.Serializer> ESSENCE_CRAFT_SERIALIZER =
            RECIPE_SERIALIZERS.register("essence_craft", EssenceCraftRecipe.Serializer::new);

    public static void register(net.neoforged.bus.api.IEventBus modEventBus) {
        RECIPE_SERIALIZERS.register(modEventBus);
    }
}
