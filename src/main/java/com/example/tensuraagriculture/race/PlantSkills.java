package com.example.tensuraagriculture.race;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.skill.PlantRaceSkill;
import com.example.tensuraagriculture.skill.PlantSizeSkill;

import dev.architectury.registry.registries.RegistrySupplier;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.resources.ResourceLocation;

/**
 * Registration and stage mapping for the plant race's intrinsic passive
 * skills. All four Phase-2 passives share {@link PlantRaceSkill}; the
 * registry id carries the identity (name, description, icon).
 */
public final class PlantSkills {
    private PlantSkills() {}

    public static final ResourceLocation PHOTOSYNTHESIS_ID =
            id("plant_photosynthesis");
    public static final ResourceLocation BARK_SKIN_ID =
            id("plant_bark_skin");
    public static final ResourceLocation DEEP_ROOTS_ID =
            id("plant_deep_roots");
    public static final ResourceLocation VERDANT_TOUCH_ID =
            id("plant_verdant_touch");
    public static final ResourceLocation WORLD_TREE_LIGHT_ID =
            id("plant_world_tree_light");
    public static final ResourceLocation WORLD_ROOT_ID =
            id("plant_world_root");
    public static final ResourceLocation ONE_AND_ONLY_ID =
            id("plant_one_and_only");
    public static final ResourceLocation PLANT_SIZE_ID =
            id("plant_size");

    private static final Map<ResourceLocation, RegistrySupplier<ManasSkill>> SUPPLIERS =
            new HashMap<>();

    public static void register() {
        register(PHOTOSYNTHESIS_ID);
        register(BARK_SKIN_ID);
        register(DEEP_ROOTS_ID);
        register(VERDANT_TOUCH_ID);
        register(WORLD_TREE_LIGHT_ID);
        register(WORLD_ROOT_ID);
        register(ONE_AND_ONLY_ID);
        SUPPLIERS.put(PLANT_SIZE_ID, SkillAPI.getSkillRegistry()
                .register(PLANT_SIZE_ID, PlantSizeSkill::new));
    }

    private static void register(ResourceLocation id) {
        SUPPLIERS.put(id, SkillAPI.getSkillRegistry().register(id, PlantRaceSkill::new));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, path);
    }

    public static ManasSkill skill(ResourceLocation id) {
        RegistrySupplier<ManasSkill> supplier = SUPPLIERS.get(id);
        return supplier == null ? null : supplier.get();
    }

    /** Every plant-race skill id — used to exclude them from skill potions. */
    public static boolean isPlantSkill(ResourceLocation id) {
        return SUPPLIERS.containsKey(id);
    }

    /**
     * Intrinsic skills granted at each stage, cumulative up the line.
     * Photosynthesis is replaced by World Tree's Light at Yggdrasilian
     * (Phase 3), so it stops at Elder Treant.
     */
    public static List<ManasSkill> intrinsicSkillsFor(PlantStage stage) {
        List<ManasSkill> skills = new ArrayList<>();
        if (stage.index() <= PlantStage.ELDER_TREANT.index()) {
            add(skills, PHOTOSYNTHESIS_ID);
        }
        if (stage.index() >= PlantStage.SAPLINGKIN.index()) {
            add(skills, BARK_SKIN_ID);
        }
        if (stage.index() >= PlantStage.TREANT.index()) {
            add(skills, DEEP_ROOTS_ID);
        }
        if (stage.index() >= PlantStage.ELDER_TREANT.index()) {
            add(skills, VERDANT_TOUCH_ID);
            add(skills, PLANT_SIZE_ID);
        }
        if (stage == PlantStage.YGGDRASILIAN) {
            add(skills, WORLD_TREE_LIGHT_ID);
            add(skills, WORLD_ROOT_ID);
            add(skills, ONE_AND_ONLY_ID);
        }
        return skills;
    }

    private static void add(List<ManasSkill> skills, ResourceLocation id) {
        ManasSkill skill = skill(id);
        if (skill != null) {
            skills.add(skill);
        }
    }
}
