package com.example.tensuraagriculture.davinci;

import java.util.ArrayList;
import java.util.List;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.skill.DaVinciSkill;
import com.example.tensuraagriculture.skill.ProdigySkill;

import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Server-side Da Vinci hooks.
 *
 * Adaptive Intellect: the first time the player takes a kind of damage
 * that maps to an unlearned resistance skill, that resistance is taught
 * instantly — Prodigy's Hard Lessons without the repetition.
 *
 * Eureka: whenever any skill gains mastery, a chance (scaling with
 * Da Vinci's own mastery) echoes the same mastery gain into a random
 * other learned, unmastered skill — the polymath learns everything
 * at once.
 */
public final class DaVinciEvents {
    private DaVinciEvents() {}

    public static boolean hasDaVinci(ServerPlayer player) {
        if (!Config.daVinciEnabled()) {
            return false;
        }
        return SkillAPI.getSkillsFrom(player).getSkill(DaVinciSkill.DA_VINCI_ID)
                .map(ManasSkillInstance::isToggled)
                .orElse(false);
    }

    /** Adaptive Intellect — instant resistance lesson on new damage. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !hasDaVinci(player)
                || event.getAmount() <= 0) {
            return;
        }
        DamageSource source = event.getSource();
        if (source == null || player.isInvulnerableTo(source)) {
            return;
        }
        com.example.tensuraagriculture.prodigy.ProdigyEvents
                .learnResistanceForDamage(player, source);
    }

    /** Eureka — echo mastery gains into a random other skill. */
    public static dev.architectury.event.EventResult onSkillMastery(
            ManasSkillInstance instance, LivingEntity entity,
            Changeable<Double> changeable) {
        if (!(entity instanceof ServerPlayer player) || !hasDaVinci(player)) {
            return dev.architectury.event.EventResult.pass();
        }
        // Da Vinci's own mastery doesn't echo (avoids self-referential
        // loops and keeps its cadence clean) — but it does refresh the
        // mastery-scaled passives (Grand Learning bonuses).
        if (DaVinciSkill.DA_VINCI_ID.equals(instance.getSkillId())) {
            DaVinciSkill.refreshPassives(player);
            return dev.architectury.event.EventResult.pass();
        }
        if (instance.getMastery() < 0 || changeable.get() == null) {
            return dev.architectury.event.EventResult.pass();
        }
        double delta = changeable.get() - instance.getMastery();
        if (delta <= 0) {
            return dev.architectury.event.EventResult.pass();
        }

        double chance = Config.daVinciEurekaBaseChance()
                + masteryFraction(player) * Config.daVinciEurekaMasteryChance();
        if (player.getRandom().nextDouble() >= chance / 100.0) {
            return dev.architectury.event.EventResult.pass();
        }

        Skills storage = SkillAPI.getSkillsFrom(player);
        List<ManasSkillInstance> candidates = new ArrayList<>();
        for (ManasSkillInstance s : storage.getLearnedSkills()) {
            if (DaVinciSkill.DA_VINCI_ID.equals(s.getSkillId())
                    || s == instance || s.isMastered(player)) {
                continue;
            }
            candidates.add(s);
        }
        if (candidates.isEmpty()) {
            return dev.architectury.event.EventResult.pass();
        }
        ManasSkillInstance echo = candidates.get(
                player.getRandom().nextInt(candidates.size()));
        echo.addMasteryPoint(player, delta * Config.daVinciEurekaEchoMult());
        player.displayClientMessage(Component.translatable(
                "tensuraagriculture.da_vinci.eureka", echo.getSkill().getName()), true);
        return dev.architectury.event.EventResult.pass();
    }

    private static double masteryFraction(Player player) {
        return SkillAPI.getSkillsFrom(player).getSkill(DaVinciSkill.DA_VINCI_ID)
                .map(inst -> {
                    int max = inst.getMaxMastery();
                    if (max <= 0) {
                        return inst.getMastery() >= 0 ? 1.0 : 0.0;
                    }
                    return Math.min(1.0, Math.max(0.0, inst.getMastery() / max));
                })
                .orElse(0.0);
    }
}
