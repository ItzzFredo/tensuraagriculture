package com.example.tensuraagriculture.prodigy;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.skill.ProdigySkill;

import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.skill.resist.ResistSkill;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Server-side Prodigy hooks. Hard Lessons: repeated hits of the same
 * damage type teach the matching Tensura resistance skill directly,
 * bypassing its normal acquisition requirements. Learn from Defeat data
 * (last killer) is recorded here for the Survivor node.
 */
public final class ProdigyEvents {
    private ProdigyEvents() {}

    public static boolean hasProdigy(ServerPlayer player) {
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

        // --- Survivor node defenses (before Hard Lessons counting) ---
        // Avoidance: flat dodge chance.
        double dodge = ProdigyEffects.sumParam(player, "dodge", "percent");
        if (dodge > 0 && player.getRandom().nextDouble() < dodge / 100.0) {
            event.setCanceled(true);
            return;
        }
        // Tenacious / low-HP damage reduction.
        double takenMult = ProdigyEffects.incomingDamageMultiplier(player);
        // Learn from Defeat: less damage from the recorded killer type.
        String killerType = ProdigyData.lastKillerType(player);
        if (!killerType.isEmpty()
                && killerType.equals(ProdigyData.damageKey(source))
                && player.level().getGameTime() - ProdigyData.lastKillerTime(player) < 12000) {
            double lfd = ProdigyEffects.sumParam(player, "learn_from_defeat", "damage_reduction");
            double lfdMult = ProdigyEffects.sumParam(player, "capstone_survivor", "lfd_mult");
            if (lfdMult > 0) {
                lfd *= lfdMult;
            }
            if (lfd > 0) {
                takenMult *= 1.0 - Math.min(0.9, lfd / 100.0);
            }
        }
        if (takenMult < 1.0) {
            event.setAmount((float) (event.getAmount() * takenMult));
        }
        // Second Wind: survive a would-be fatal hit at 1 HP.
        if (Config.prodigySecondWindEnabled()
                && ProdigyEffects.hasNode(player, "survivor_second_wind")
                && player.getHealth() - event.getAmount() <= 1.0f
                && player.level().getGameTime() >= ProdigyData.secondWindReadyAt(player)) {
            event.setAmount(Math.max(0f, player.getHealth() - 1.0f));
            ProdigyData.markSecondWindUsed(player,
                    player.level().getGameTime() + Config.prodigySecondWindCooldownTicks());
            player.sendSystemMessage(Component.translatable(
                    "tensuraagriculture.prodigy_tree.second_wind"));
        }
        // Survivor XP: damage taken.
        if (event.getAmount() > 0) {
            ProdigyXp.addXp(player, ProdigyXp.Source.SURVIVOR, ProdigyXp.DAMAGE_TAKEN);
            // Near-death bonus.
            if (player.getHealth() / player.getMaxHealth() < 0.1) {
                ProdigyXp.addXp(player, ProdigyXp.Source.SURVIVOR, ProdigyXp.NEAR_DEATH);
            }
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
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer player && hasProdigy(player)) {
            DamageSource source = event.getSource();
            if (source != null) {
                ProdigyData.recordKiller(player, ProdigyData.damageKey(source));
            }
        }
        // Warrior XP: player kill credit. Any non-player living victim counts
        // (Tensura mobs are all Mob subclasses, but bosses/parts may differ).
        if (!(victim instanceof Player)) {
            ServerPlayer killer = resolveKiller(event.getSource());
            if (killer != null) {
                // Temporary diagnostic: confirms the death event fires and
                // identifies the killer for Warrior XP debugging.
                TensuraAgriculture.LOGGER.info("[prodigy] player kill: victim={} by={} prodigy={}",
                        victim.getType(), killer.getGameProfile().getName(), hasProdigy(killer));
            }
            if (killer != null && hasProdigy(killer)) {
                String mobId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(victim.getType()).toString();
                boolean first = !ProdigyData.isMobSeen(killer, mobId);
                ProdigyData.markMobSeen(killer, mobId);
                ProdigyXp.addXp(killer, ProdigyXp.Source.WARRIOR,
                        first ? ProdigyXp.FIRST_KILL : ProdigyXp.KILL);
            }
            // Mentor XP: a nearby ally/subordinate got the kill.
            LivingEntity actor = event.getSource().getEntity() instanceof LivingEntity le
                    ? le : event.getSource().getDirectEntity() instanceof LivingEntity le2 ? le2 : null;
            if (actor != null && actor != victim) {
                creditMentorNearby(actor, ProdigyXp.ALLY_EVENT);
            }
        }
    }

    /** Resolves the responsible player for a killing damage source. */
    private static ServerPlayer resolveKiller(DamageSource source) {
        if (source == null) {
            return null;
        }
        net.minecraft.world.entity.Entity e = source.getEntity();
        if (e == null) {
            e = source.getDirectEntity();
        }
        // Projectile/skill sources: walk to the owner.
        if (e instanceof net.minecraft.world.entity.projectile.Projectile proj
                && proj.getOwner() != null) {
            e = proj.getOwner();
        }
        return e instanceof ServerPlayer sp ? sp : null;
    }

    /** LivingDamageEvent.Post: reflect damage (Unbreakable) etc. */
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        // Unbreakable capstone: reflect 10% of damage taken.
        double reflect = ProdigyEffects.sumParam(player, "capstone_survivor", "reflect");
        if (reflect > 0 && event.getNewDamage() > 0) {
            LivingEntity attacker = victim.getLastHurtByMob();
            if (attacker != null && attacker.isAlive()) {
                attacker.hurt(player.damageSources().generic(),
                        (float) (event.getNewDamage() * reflect / 100.0));
            }
        }
    }

    /** Artisan XP on block breaks; crops pay the harvest rate. */
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        boolean crop = event.getState().getBlock() instanceof CropBlock;
        ProdigyXp.addXp(player, ProdigyXp.Source.ARTISAN,
                crop ? ProdigyXp.CROP_HARVEST : ProdigyXp.BLOCK_BREAK);
    }

    /** Login: refresh attribute effects and push tree state to the client. */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ProdigyEffects.refreshAttributes(player);
            com.example.tensuraagriculture.network.ProdigyNetwork.sendTreeState(player);
        }
    }

    // ---------- Scholar: mastery / learning / unlock hooks ----------

    /**
     * SKILL_MASTERY: the Changeable holds the new mastery value. Scale the
     * delta by scoped node bonuses + Eureka, then award Scholar XP and
     * Mentor shared-mastery bonuses.
     */
    public static dev.architectury.event.EventResult onSkillMastery(
            ManasSkillInstance instance, LivingEntity entity,
            Changeable<Double> changeable) {
        if (!(entity instanceof ServerPlayer player) || !hasProdigy(player)) {
            return dev.architectury.event.EventResult.pass();
        }
        if (instance.getMastery() < 0 || changeable.get() == null) {
            return dev.architectury.event.EventResult.pass();
        }
        double old = instance.getMastery();
        double target = changeable.get();
        double delta = target - old;
        if (delta <= 0) {
            return dev.architectury.event.EventResult.pass();
        }

        // Scoped mastery bonuses (global "all" scope already rides the
        // ABILITY_MASTERY_GAIN attribute) + Deep Study low-mastery bonus.
        double pct = ProdigyEffects.masteryBonusPercent(player, instance, false)
                + ProdigyEffects.lowMasteryBonusPercent(player, instance);
        double mult = 1.0 + pct / 100.0;

        // Eureka: chance of a burst multiplier on this gain.
        double eurekaChance = ProdigyEffects.eurekaChancePercent(player);
        if (eurekaChance > 0 && player.getRandom().nextDouble() < eurekaChance / 100.0) {
            mult *= 1.0 + ProdigyEffects.eurekaBurstPercent(player) / 100.0;
        }
        if (mult != 1.0) {
            double boosted = old + delta * mult;
            int max = instance.getMaxMastery();
            changeable.set(max > 0 ? Math.min(boosted, max) : boosted);
            delta = changeable.get() - old;
        }

        // Scholar XP for mastery gains.
        ProdigyXp.addXp(player, ProdigyXp.Source.SCHOLAR, ProdigyXp.MASTERY_GAIN);

        // Shared Lessons: allies who know this skill get a cut of the gain.
        double share = ProdigyEffects.sumParam(player, "shared_mastery", "percent");
        if (share > 0) {
            shareAlliesMastery(player, instance, delta * share / 100.0);
        }
        return dev.architectury.event.EventResult.pass();
    }

    /** SKILL_LEARNING: scale learn-point progress by learning-reduction nodes. */
    public static dev.architectury.event.EventResult onSkillLearning(
            ManasSkillInstance instance, LivingEntity entity, int mode,
            double baseIncrement, Changeable<Double> changeable) {
        if (!(entity instanceof ServerPlayer player) || !hasProdigy(player)) {
            return dev.architectury.event.EventResult.pass();
        }
        if (changeable.get() == null || instance.getMastery() >= 0) {
            return dev.architectury.event.EventResult.pass();
        }
        double old = instance.getMastery();
        double target = changeable.get();
        double delta = target - old; // negative while learning
        if (delta >= 0) {
            return dev.architectury.event.EventResult.pass();
        }
        double pct = ProdigyEffects.learningBonusPercent(player, instance);
        // Learn from Defeat: 2x resistance learning speed.
        if (instance.getSkill() instanceof ResistSkill
                && ProdigyEffects.hasNode(player, "survivor_learn_defeat")) {
            pct += 100.0; // doubles the learning rate
        }
        if (pct > 0) {
            // Cap effective speed at ~3x to avoid degenerate values.
            double speedMult = Math.min(3.0, 1.0 + pct / 100.0);
            changeable.set(old + delta * speedMult);
        }
        // Small Scholar XP for learning progress (rate-limited by the cap).
        ProdigyXp.addXp(player, ProdigyXp.Source.SCHOLAR, 1.0);
        return dev.architectury.event.EventResult.pass();
    }

    /** UNLOCK_SKILL: a skill finished learning — Scholar XP + Mentor events. */
    public static dev.architectury.event.EventResult onSkillUnlock(
            ManasSkillInstance instance, LivingEntity entity,
            Changeable<MutableComponent> changeable) {
        if (entity instanceof ServerPlayer player && hasProdigy(player)) {
            ProdigyXp.addXp(player, ProdigyXp.Source.SCHOLAR, ProdigyXp.SKILL_LEARNED);
        }
        // Mentor: an ally/subordinate nearby just learned a skill.
        creditMentorNearby(entity, ProdigyXp.ALLY_EVENT);
        return dev.architectury.event.EventResult.pass();
    }

    /** Grants Mentor XP to prodigy users near {@code actor} for whom actor is an ally/subordinate. */
    private static void creditMentorNearby(LivingEntity actor, double amount) {
        if (actor.level().isClientSide()) {
            return;
        }
        for (var e : actor.level().getEntities(actor,
                actor.getBoundingBox().inflate(16))) {
            if (e instanceof ServerPlayer player && player != actor && hasProdigy(player)) {
                if (SubordinateHelper.isAlly(player, actor)
                        || SubordinateHelper.isSubordinate(player, actor)
                        || actor instanceof Player) {
                    ProdigyXp.addXp(player, ProdigyXp.Source.MENTOR, amount);
                }
            }
        }
    }

    /** Shared Lessons: give allies a fraction of the master's mastery gain. */
    private static void shareAlliesMastery(ServerPlayer master, ManasSkillInstance instance,
            double bonus) {
        if (bonus <= 0) {
            return;
        }
        var skillId = instance.getSkillId();
        for (var e : master.level().getEntities(master,
                master.getBoundingBox().inflate(16))) {
            LivingEntity target = null;
            if (e instanceof ServerPlayer p
                    && (SubordinateHelper.isAlly(master, p) || SubordinateHelper.isSubordinate(master, p))) {
                target = p;
            } else if (e instanceof LivingEntity le
                    && SubordinateHelper.isSubordinate(master, le)) {
                target = le;
            }
            if (target == null) {
                continue;
            }
            var theirInst = SkillAPI.getSkillsFrom(target).getSkill(skillId).orElse(null);
            if (theirInst == null || !theirInst.isMastered(target)) {
                continue; // must already know the skill
            }
            if (theirInst.getSkill() instanceof TensuraSkill ts) {
                ts.addMasteryPoint(theirInst, target, bonus);
            }
        }
    }
}
