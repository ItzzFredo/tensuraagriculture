package com.example.tensuraagriculture.prodigy;

import java.util.ArrayList;
import java.util.List;

import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.skill.ProdigySkill;
import com.example.tensuraagriculture.skill.prodigy.ProdigyNode;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.battlewill.Battlewill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;

/**
 * Mentor branch ally auras.
 *
 * Grants flow mentor -> ally once per second from
 * {@link ProdigySkill#onTick}: attribute modifiers are keyed by the
 * mentor's UUID and recorded in the ally's persistent data with an
 * expiry (~3s). {@link #onEntityTick} removes expired grants, so buffs
 * vanish shortly after the mentor leaves range or logs off.
 *
 * Non-attribute effects are event-driven: Teacher learning bonus
 * (SKILL_LEARNING), Iron Legion damage reduction + revive
 * (LivingIncomingDamage/LivingDeath), War Chorus cooldowns
 * (SKILL_UPDATE_COOLDOWN).
 */
public final class MentorAuras {
    private static final String DATA_KEY = "ta_mentor_auras";
    private static final long EXPIRY_TICKS = 60;

    private MentorAuras() {}

    private record AuraMod(Holder<Attribute> attribute, double amount,
            AttributeModifier.Operation operation, String key) {}

    // ---------- mentor-side: grant auras to nearby allies ----------

    /** Called ~once per second per toggled Prodigy player. */
    public static void tickMentor(ServerPlayer mentor) {
        if (!ProdigyEvents.hasProdigy(mentor)) {
            return;
        }
        boolean inCombat = mentor.level().getGameTime()
                - ProdigyData.lastCombatTime(mentor) < 100;
        double maxRadius = maxAuraRadius(mentor);
        if (maxRadius <= 0) {
            return;
        }
        for (LivingEntity ally : alliesOf(mentor, maxRadius)) {
            grant(mentor, ally, inCombat);
        }
    }

    private static double maxAuraRadius(ServerPlayer mentor) {
        double max = 0;
        for (String type : new String[]{"ally_stats", "ally_regen", "ally_regen_aura",
                "ally_combat_damage", "ally_presence", "ally_defense"}) {
            for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, type)) {
                max = Math.max(max, param(n, "radius", 16));
            }
        }
        // Teacher uses its own (possibly legend-expanded) radius.
        for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_learning")) {
            max = Math.max(max, teacherRadius(mentor, n));
        }
        return max;
    }

    private static void grant(ServerPlayer mentor, LivingEntity ally, boolean mentorInCombat) {
        List<AuraMod> mods = new ArrayList<>();
        String uuid = mentor.getUUID().toString();

        // Natural Leader + Legend stats.
        double statsPct = ProdigyEffects.sumParam(mentor, "ally_stats", "percent")
                + ProdigyEffects.sumParam(mentor, "capstone_mentor", "stats");
        if (statsPct > 0) {
            mods.add(new AuraMod(Attributes.ATTACK_DAMAGE, statsPct / 100.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "stats_atk"));
            mods.add(new AuraMod(Attributes.MAX_HEALTH, statsPct / 100.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "stats_hp"));
        }

        // Command Aura: +damage (regen HP is applied directly below).
        for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_regen")) {
            if (param(n, "damage", 0) > 0) {
                mods.add(new AuraMod(Attributes.ATTACK_DAMAGE,
                        param(n, "damage", 0) / 100.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "cmd_atk"));
            }
        }

        // Rallying Cry: aura + magicule regen on allies.
        double rallyPct = ProdigyEffects.sumParam(mentor, "ally_regen_aura", "percent");
        if (rallyPct > 0) {
            mods.add(new AuraMod(TensuraAttributes.AURA_REGENERATION_MULTIPLIER,
                    rallyPct / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                    "rally_aura"));
            mods.add(new AuraMod(TensuraAttributes.MAGICULE_REGENERATION_MULTIPLIER,
                    rallyPct / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                    "rally_magicule"));
        }

        // Battlefield Tactician: +damage while the mentor is in combat.
        if (mentorInCombat) {
            double tactPct = ProdigyEffects.sumParam(mentor, "ally_combat_damage", "percent");
            if (tactPct > 0) {
                mods.add(new AuraMod(Attributes.ATTACK_DAMAGE, tactPct / 100.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "tact_atk"));
            }
        }

        // Inspiring Presence: +max HP and knockback resistance.
        for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_presence")) {
            if (param(n, "max_hp", 0) > 0) {
                mods.add(new AuraMod(Attributes.MAX_HEALTH, param(n, "max_hp", 0) / 100.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "pres_hp"));
            }
            if (param(n, "knockback_resist", 0) > 0) {
                mods.add(new AuraMod(Attributes.KNOCKBACK_RESISTANCE,
                        param(n, "knockback_resist", 0) / 100.0,
                        AttributeModifier.Operation.ADD_VALUE, "pres_kb"));
            }
        }

        // Legend: subordinates inherit the mentor's top resistance at %.
        double inherit = ProdigyEffects.sumParam(mentor, "capstone_mentor", "resist_inherit");
        if (inherit > 0) {
            Holder<Attribute> top = null;
            double topVal = 0;
            for (Holder<Attribute> attr : ProdigyEffects.RESISTANCE_ATTRIBUTES) {
                double v = mentor.getAttributeValue(attr);
                if (v > topVal) {
                    topVal = v;
                    top = attr;
                }
            }
            if (top != null) {
                mods.add(new AuraMod(top, topVal * inherit / 100.0,
                        AttributeModifier.Operation.ADD_VALUE, "resist_inherit"));
            }
        }

        // Command Aura regen: heal 1% max HP per second, applied directly.
        for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_regen")) {
            double hpPerSec = param(n, "hp_per_sec", 0);
            if (hpPerSec > 0 && ally.getHealth() < ally.getMaxHealth()) {
                ally.heal((float) (ally.getMaxHealth() * hpPerSec / 100.0));
            }
        }

        // Persist the grant so expired modifiers can be cleaned up.
        CompoundTag root = ally.getPersistentData().getCompound(DATA_KEY);
        CompoundTag mine = new CompoundTag();
        mine.putLong("expiry", ally.level().getGameTime() + EXPIRY_TICKS);
        ListTag modList = new ListTag();
        for (AuraMod m : mods) {
            AttributeInstance inst = ally.getAttribute(m.attribute());
            if (inst == null) {
                continue;
            }
            ResourceLocation modId = ResourceLocation.fromNamespaceAndPath(
                    TensuraAgriculture.MODID, "pm_" + uuid + "_" + m.key());
            inst.addOrReplacePermanentModifier(new AttributeModifier(modId,
                    m.amount(), m.operation()));
            ResourceLocation attrKey = BuiltInRegistries.ATTRIBUTE.getKey(m.attribute().value());
            if (attrKey != null) {
                modList.add(StringTag.valueOf(attrKey + "|" + modId));
            }
        }
        mine.put("mods", modList);
        root.put(uuid, mine);
        ally.getPersistentData().put(DATA_KEY, root);
    }

    /** Allies = entities the mentor owns or counts as allies, players included. */
    private static List<LivingEntity> alliesOf(ServerPlayer mentor, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : mentor.level().getEntities(mentor,
                mentor.getBoundingBox().inflate(radius),
                e -> e instanceof LivingEntity le && le.isAlive()
                        && (SubordinateHelper.isAlly(mentor, le)
                                || SubordinateHelper.isSubordinate(mentor, le)
                                || e instanceof net.minecraft.world.entity.player.Player))) {
            out.add((LivingEntity) e);
        }
        return out;
    }

    private static int allyCount(ServerPlayer mentor, double radius) {
        return alliesOf(mentor, radius).size();
    }

    // ---------- ally-side: expire stale grants ----------

    /** Cheap per-entity check; only does work when aura data exists. */
    public static void onEntityTick(Entity entity) {
        if (entity.level().isClientSide() || !(entity instanceof LivingEntity)) {
            return;
        }
        CompoundTag pd = entity.getPersistentData();
        if (!pd.contains(DATA_KEY)) {
            return;
        }
        CompoundTag root = pd.getCompound(DATA_KEY);
        long now = entity.level().getGameTime();
        boolean changed = false;
        for (String key : new ArrayList<>(root.getAllKeys())) {
            CompoundTag entry = root.getCompound(key);
            if (now <= entry.getLong("expiry")) {
                continue;
            }
            for (Tag t : entry.getList("mods", Tag.TAG_STRING)) {
                removeModifier(entity, t.getAsString());
            }
            root.remove(key);
            changed = true;
        }
        if (root.isEmpty()) {
            pd.remove(DATA_KEY);
        } else if (changed) {
            pd.put(DATA_KEY, root);
        }
    }

    private static void removeModifier(Entity entity, String encoded) {
        String[] parts = encoded.split("\\|", 2);
        if (parts.length != 2) {
            return;
        }
        ResourceLocation attrRl = ResourceLocation.tryParse(parts[0]);
        ResourceLocation modRl = ResourceLocation.tryParse(parts[1]);
        if (attrRl == null || modRl == null) {
            return;
        }
        var holder = BuiltInRegistries.ATTRIBUTE.getHolder(attrRl).orElse(null);
        if (holder == null || !(entity instanceof LivingEntity living)) {
            return;
        }
        AttributeInstance inst = living.getAttribute(holder);
        if (inst != null) {
            inst.removeModifier(modRl);
        }
    }

    // ---------- event-driven effects ----------

    /**
     * Teacher / Legend: +% skill learning speed for allies near a
     * mentor whose Prodigy is mastered. Returns the bonus percent.
     */
    public static double learningBonusPercent(LivingEntity entity) {
        double best = 0;
        for (ServerPlayer mentor : mentorsNear(entity, 34)) {
            if (!ProdigyEvents.hasProdigy(mentor) || !teacherMastered(mentor)) {
                continue;
            }
            for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_learning")) {
                double radius = teacherRadius(mentor, n);
                if (entity.distanceTo(mentor) > radius) {
                    continue;
                }
                double pct = ProdigyEffects.sumParam(mentor, "capstone_mentor", "learning");
                if (pct <= 0) {
                    pct = param(n, "percent", 0);
                }
                best = Math.max(best, pct);
            }
        }
        return best;
    }

    private static boolean teacherMastered(ServerPlayer mentor) {
        return SkillAPI.getSkillsFrom(mentor).getSkill(ProdigySkill.PRODIGY_ID)
                .map(i -> i.isMastered(mentor)).orElse(false);
    }

    private static double teacherRadius(ServerPlayer mentor, ProdigyNode node) {
        double radius = param(node, "radius", 16);
        double mult = ProdigyEffects.sumParam(mentor, "capstone_mentor", "radius_mult");
        return radius * (mult > 0 ? mult : 1.0);
    }

    /**
     * War Chorus: -% cooldown on Battlewill skills for allies near a
     * mentor who has {@code allies}-or-more allies in radius.
     * Returns the multiplier to apply (1.0 = no change).
     */
    public static double cooldownMultiplier(LivingEntity entity) {
        for (ServerPlayer mentor : mentorsNear(entity, 20)) {
            if (!ProdigyEvents.hasProdigy(mentor)
                    || !ProdigyEffects.hasNodeType(mentor, "cooldown_reduction")) {
                continue;
            }
            for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "cooldown_reduction")) {
                double radius = param(n, "radius", 16);
                int needed = (int) param(n, "allies", 2);
                double pct = param(n, "percent", 0);
                if (entity.distanceTo(mentor) <= radius
                        && allyCount(mentor, radius) >= needed && pct > 0) {
                    return 1.0 - Math.min(90.0, pct) / 100.0;
                }
            }
        }
        return 1.0;
    }

    /**
     * Symbiosis: allies near a mentor with shared_resistance get a
     * share of the mentor's own resistance-effectiveness bonus.
     * Returns the bonus percent to add to the victim's effectiveness.
     */
    public static double sharedEffectivenessPercent(LivingEntity victim) {
        double best = 0;
        for (ServerPlayer mentor : mentorsNear(victim, 20)) {
            if (mentor == victim || !ProdigyEvents.hasProdigy(mentor)
                    || !ProdigyEffects.hasNodeType(mentor, "shared_resistance")) {
                continue;
            }
            if (!(SubordinateHelper.isAlly(mentor, victim)
                    || SubordinateHelper.isSubordinate(mentor, victim)
                    || victim instanceof net.minecraft.world.entity.player.Player)) {
                continue;
            }
            for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "shared_resistance")) {
                double radius = param(n, "radius", 16);
                double pct = param(n, "percent", 0);
                if (pct > 0 && victim.distanceTo(mentor) <= radius) {
                    best = Math.max(best,
                            ProdigyEffects.resistanceEffectivenessPercent(mentor)
                                    * pct / 100.0);
                }
            }
        }
        return best;
    }

    /**
     * Iron Legion: damage reduction multiplier contribution for an
     * entity being hurt near a mentor with ally_defense.
     * Returns reduction percent (0 = none).
     */
    public static double allyDefenseReduction(LivingEntity victim) {
        for (ServerPlayer mentor : mentorsNear(victim, 20)) {
            if (!ProdigyEvents.hasProdigy(mentor)
                    || !ProdigyEffects.hasNodeType(mentor, "ally_defense")) {
                continue;
            }
            for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_defense")) {
                double radius = param(n, "radius", 16);
                if (victim.distanceTo(mentor) <= radius
                        && (SubordinateHelper.isAlly(mentor, victim)
                                || SubordinateHelper.isSubordinate(mentor, victim)
                                || victim instanceof net.minecraft.world.entity.player.Player)) {
                    return param(n, "damage_reduction", 0);
                }
            }
        }
        return 0;
    }

    /**
     * Iron Legion revive: returns the revive HP percent if this death
     * should be cancelled, else -1. Revives once per entity.
     */
    public static double legionReviveHp(LivingEntity victim) {
        if (victim.getPersistentData().getBoolean("ta_legion_revived")) {
            return -1;
        }
        for (ServerPlayer mentor : mentorsNear(victim, 20)) {
            if (!ProdigyEvents.hasProdigy(mentor)
                    || !ProdigyEffects.hasNodeType(mentor, "ally_defense")) {
                continue;
            }
            for (ProdigyNode n : ProdigyEffects.nodesOfType(mentor, "ally_defense")) {
                double radius = param(n, "radius", 16);
                double hp = param(n, "revive_hp", 0);
                if (hp > 0 && victim.distanceTo(mentor) <= radius
                        && (SubordinateHelper.isAlly(mentor, victim)
                                || SubordinateHelper.isSubordinate(mentor, victim)
                                || victim instanceof net.minecraft.world.entity.player.Player)) {
                    victim.getPersistentData().putBoolean("ta_legion_revived", true);
                    return hp;
                }
            }
        }
        return -1;
    }

    // ---------- helpers ----------

    private static List<ServerPlayer> mentorsNear(Entity entity, double radius) {
        List<ServerPlayer> out = new ArrayList<>();
        if (!(entity.level() instanceof ServerLevel level)) {
            return out;
        }
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class,
                entity.getBoundingBox().inflate(radius))) {
            out.add(p);
        }
        return out;
    }

    private static double param(ProdigyNode node, String key, double fallback) {
        return node.params().has(key) ? node.params().get(key).getAsDouble() : fallback;
    }
}
