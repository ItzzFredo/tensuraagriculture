package com.example.tensuraagriculture.prodigy;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.skill.ProdigySkill;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.skill.resist.ResistSkill;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Server-side Prodigy hooks. Hard Lessons: repeated hits of the same
 * damage type teach the matching Tensura resistance skill directly,
 * bypassing its normal acquisition requirements. Learn from Defeat data
 * (last killer) is recorded here for the Survivor node.
 */
public final class ProdigyEvents {
    private ProdigyEvents() {}

    private static boolean hasProdigy(ServerPlayer player) {
        if (!Config.prodigyEnabled()) {
            return false;
        }
        return SkillAPI.getSkillsFrom(player).getSkill(ProdigySkill.PRODIGY_ID)
                .map(ManasSkillInstance::isToggled)
                .orElse(false);
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source == null || player.isInvulnerableTo(source)) {
            return;
        }
        String key = ProdigyData.damageKey(source);
        // At most one counted hit per configured interval, across all
        // damage types, so burst damage can't fast-forward the lesson.
        long now = player.level().getGameTime();
        if (now - ProdigyData.lastHardLessonHit(player)
                < Config.prodigyHardLessonIntervalTicks()) {
            return;
        }
        ProdigyData.markHardLessonHit(player, now);
        int hits = ProdigyData.addHardLessonHit(player, key);
        if (hits < Config.prodigyHardLessonHits()) {
            return;
        }
        ManasSkill match = findMatchingResistance(player, source);
        if (match == null) {
            return;
        }
        String skillId = match.getRegistryName().toString();
        if (ProdigyData.isHardLessonLearned(player, skillId)) {
            return;
        }
        Skills storage = SkillAPI.getSkillsFrom(player);
        if (storage.getSkill(match.getRegistryName()).isPresent()
                || !storage.learnSkill(match)) {
            return;
        }
        ProdigyData.markHardLessonLearned(player, skillId);
        // Head start on the skill's learn progress so the lesson isn't
        // just a name in the menu.
        storage.getSkill(match.getRegistryName()).ifPresent(inst -> {
            if (match instanceof TensuraSkill tensura
                    && inst.getMastery() < 0) {
                double req = tensura.getLearningPointRequirement(inst, player, 0);
                if (req > 0) {
                    tensura.addLearnPoint(inst, player, 0, req * 0.25);
                }
            }
        });
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.prodigy.hard_lesson.learned", match.getName()));
    }

    /** First unmastered-or-unowned resistance skill that resists this damage. */
    private static ManasSkill findMatchingResistance(ServerPlayer player, DamageSource source) {
        Skills storage = SkillAPI.getSkillsFrom(player);
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
            if (!(skill instanceof ResistSkill resist)
                    || resist.getResistType() != ResistSkill.ResistType.RESISTANCE) {
                continue;
            }
            String id = skill.getRegistryName().toString();
            if (ProdigyData.isHardLessonLearned(player, id)) {
                continue;
            }
            ManasSkillInstance instance = storage.getSkill(skill.getRegistryName())
                    .orElseGet(skill::createDefaultInstance);
            try {
                if (resist.isDamageResisted(player, source, instance)) {
                    return skill;
                }
            } catch (RuntimeException ignored) {
                // Some resist skills may need a fully-owned instance; skip them.
            }
        }
        return null;
    }

    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && hasProdigy(player)) {
            DamageSource source = event.getSource();
            if (source != null) {
                ProdigyData.recordKiller(player, ProdigyData.damageKey(source));
            }
        }
    }
}
