package com.example.tensuraagriculture.skill;

import java.util.Set;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.ore.OreSenseData;
import com.example.tensuraagriculture.race.PlantSkills;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.tensura.event.TensuraSkillEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Copy/steal protection for every skill this mod registers.
 *
 * Tensura's plunder skills (Drain, Possession, Analyst, ChosenOne,
 * Degenerate, Gluttony, Gourmet, GreatSage, Pride, Seeker, Spearhead,
 * Starved, Unyielding, Usurper, Predator Mist, Summon Daemon) all funnel
 * through {@link TensuraSkillEvents#SKILL_PLUNDER} — cancelling it when
 * the skill being taken is ours blocks the steal regardless of who
 * holds it (player, clone or subordinate).
 *
 * Spellbinding/tomes need no guard: they only bind skills in Tensura's
 * {@code magic} tag, which none of ours are in, and our skills never
 * appear in tome loot tables.
 *
 * Config: {@code skill_protection.copy_steal_protection}.
 */
public final class SkillProtection {
    private SkillProtection() {}

    private static final Set<ResourceLocation> PROTECTED = Set.of(
            OreSenseData.SKILL_ID,
            ProdigySkill.PRODIGY_ID,
            UndertowSkill.UNDERTOW_ID,
            DaVinciSkill.DA_VINCI_ID,
            PlantSkills.PHOTOSYNTHESIS_ID,
            PlantSkills.BARK_SKIN_ID,
            PlantSkills.DEEP_ROOTS_ID,
            PlantSkills.VERDANT_TOUCH_ID,
            PlantSkills.WORLD_TREE_LIGHT_ID,
            PlantSkills.WORLD_ROOT_ID,
            PlantSkills.ONE_AND_ONLY_ID,
            PlantSkills.PLANT_SIZE_ID);

    public static void register() {
        TensuraSkillEvents.SKILL_PLUNDER.register(SkillProtection::onPlunder);
    }

    private static EventResult onPlunder(Entity attacker, Entity target,
            boolean flag, Changeable<ManasSkill> changeable) {
        if (!Config.skillCopyProtectionEnabled() || !changeable.isPresent()) {
            return EventResult.pass();
        }
        ManasSkill skill = changeable.get();
        if (skill != null && PROTECTED.contains(skill.getRegistryName())) {
            TensuraAgriculture.LOGGER.debug(
                    "Blocked plunder of protected skill {}", skill.getRegistryName());
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }
}
