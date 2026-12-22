package com.example.tensuraagriculture.skill;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Passive skill for the plant race line's intrinsic abilities
 * (Photosynthesis, Bark Skin, Deep Roots, Verdant Touch, and the
 * Yggdrasilian kit). One class backs all of them — identity comes from
 * the registry id.
 *
 * Every plant skill is player-toggleable and auto-grants toggled ON.
 * The actual effects live in {@code PlantRaceEvents} keyed off race
 * stage + the instance's toggled state and mastery; this class only
 * handles toggle permission and mastery accrual while toggled on.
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
        // All plant passives are toggleable; auto-granted instances start
        // toggled ON. Respects the per-skill config toggle.
        String key = configKey();
        return key != null && Config.plantSkillEnabled(key);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        String key = configKey();
        return key != null && Config.plantRaceEnabled()
                && Config.plantSkillEnabled(key) && instance.isToggled();
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        // Mastery accrues while the passive stays toggled on, on Tensura's
        // standard cadence (same as Ore Sense / Undertow).
        var tag = instance.getOrCreateTag();
        int ticks = tag.getInt("plant_race_ticks") + 1;
        tag.putInt("plant_race_ticks", ticks);
        if (ticks % BASE_CONFIG.Mastery.masteryActivateTime == 0) {
            instance.addMasteryPoint(player);
        }
    }

    /** Registry path "plant_foo" -> config key "foo"; null for foreign ids. */
    private String configKey() {
        ResourceLocation name = getRegistryName();
        if (name == null || !TensuraAgriculture.MODID.equals(name.getNamespace())) {
            return null;
        }
        String path = name.getPath();
        return path.startsWith("plant_") ? path.substring("plant_".length()) : null;
    }

    /** Shared gate: the whole plant race feature must be enabled. */
    public static boolean enabled() {
        return Config.plantRaceEnabled();
    }
}
