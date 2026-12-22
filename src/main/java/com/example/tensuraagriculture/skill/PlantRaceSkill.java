package com.example.tensuraagriculture.skill;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Marker skill for the plant race line's intrinsic passives
 * (Photosynthesis, Bark Skin, Deep Roots, Verdant Touch, and the
 * Yggdrasilian kit). One class backs all of them — identity comes from
 * the registry id.
 *
 * These are display/collection skills only: every effect lives in
 * {@code PlantRaceEvents} keyed off the player's race stage, so the
 * passives are fully automatic with nothing to toggle, slot or manage.
 * They can never be learned manually (no menu learn, no skill potion).
 */
public class PlantRaceSkill extends Skill {
    public PlantRaceSkill() {
        super(SkillType.INTRINSIC);
    }

    /** Point the icon at our own texture pack path (like Prodigy/Da Vinci). */
    @Override
    public ResourceLocation getSkillIcon() {
        ResourceLocation name = getRegistryName();
        if (name == null) {
            return super.getSkillIcon();
        }
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID,
                "textures/skill/intrinsic/" + name.getPath() + ".png");
    }

    @Override
    public boolean checkAcquiringRequirement(net.minecraft.world.entity.player.Player player,
            double magicule) {
        return false;
    }

    @Override
    public boolean canLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        return false;
    }

    @Override
    public boolean canBeSlotted(ManasSkillInstance instance, LivingEntity entity, int slot) {
        return false;
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        // Only Photosynthesis is player-toggleable; the other passives
        // are always-on. Auto-granted instances start toggled ON.
        return com.example.tensuraagriculture.race.PlantSkills.PHOTOSYNTHESIS_ID
                .equals(getRegistryName());
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return false;
    }

    /** Shared gate: the whole plant race feature must be enabled. */
    public static boolean enabled() {
        return Config.plantRaceEnabled();
    }
}
