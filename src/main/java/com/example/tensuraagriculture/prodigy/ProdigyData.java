package com.example.tensuraagriculture.prodigy;

import java.util.LinkedHashSet;
import java.util.Set;

import com.example.tensuraagriculture.PersistedData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/**
 * Per-player Prodigy persistence (survives death via persistent data).
 * Currently holds Hard Lessons hit counters, learned-via-hard-lessons
 * resistance ids and last-killer info for Learn from Defeat; the talent
 * tree state will live here too.
 */
public final class ProdigyData {
    private static final String DATA_KEY = "tensuraagriculture:prodigy";

    private ProdigyData() {}

    private static CompoundTag data(Player player) {
        return PersistedData.get(player, DATA_KEY);
    }

    private static void save(Player player, CompoundTag data) {
        PersistedData.put(player, DATA_KEY, data);
    }

    // --- Hard Lessons: hits per damage type ---

    public static int hardLessonHits(Player player, String damageKey) {
        return data(player).getCompound("hard_lessons").getInt(damageKey);
    }

    public static int addHardLessonHit(Player player, String damageKey) {
        CompoundTag data = data(player);
        CompoundTag hits = data.getCompound("hard_lessons");
        int count = hits.getInt(damageKey) + 1;
        hits.putInt(damageKey, count);
        data.put("hard_lessons", hits);
        save(player, data);
        return count;
    }

    /** Game time of the last counted Hard Lessons hit (rate limit). */
    public static long lastHardLessonHit(Player player) {
        return data(player).getLong("hard_lesson_last_hit");
    }

    public static void markHardLessonHit(Player player, long gameTime) {
        CompoundTag data = data(player);
        data.putLong("hard_lesson_last_hit", gameTime);
        save(player, data);
    }

    public static boolean isHardLessonLearned(Player player, String skillId) {
        return readList(data(player).getList("hard_lesson_skills", Tag.TAG_STRING)).contains(skillId);
    }

    public static void markHardLessonLearned(Player player, String skillId) {
        CompoundTag data = data(player);
        Set<String> set = new LinkedHashSet<>(readList(data.getList("hard_lesson_skills", Tag.TAG_STRING)));
        set.add(skillId);
        ListTag list = new ListTag();
        for (String id : set) {
            list.add(StringTag.valueOf(id));
        }
        data.put("hard_lesson_skills", list);
        save(player, data);
    }

    private static Set<String> readList(ListTag list) {
        Set<String> out = new LinkedHashSet<>();
        for (Tag t : list) {
            out.add(t.getAsString());
        }
        return out;
    }

    /** Wipes all Prodigy progress (Hard Lessons, last-killer, tree state). */
    public static void reset(Player player) {
        PersistedData.remove(player, DATA_KEY);
    }

    // --- Talent tree: XP and level ---

    public static double getXp(Player player) {
        return data(player).getDouble("xp");
    }

    public static void setXp(Player player, double xp) {
        CompoundTag data = data(player);
        data.putDouble("xp", Math.max(0, xp));
        save(player, data);
    }

    public static void addXp(Player player, double amount) {
        double xp = getXp(player) + amount;
        setXp(player, xp);
        setLevel(player, levelForXp(xp));
    }

    public static int getLevel(Player player) {
        return data(player).getInt("level");
    }

    public static void setLevel(Player player, int level) {
        CompoundTag data = data(player);
        data.putInt("level", Math.min(com.example.tensuraagriculture.skill.prodigy.ProdigyTree.maxLevel(),
                Math.max(0, level)));
        save(player, data);
    }

    /** Level derived from total XP: 1 point per level, capped at the tree's max level. */
    public static int levelForXp(double xp) {
        return (int) Math.min(com.example.tensuraagriculture.skill.prodigy.ProdigyTree.maxLevel(),
                xp / com.example.tensuraagriculture.Config.prodigyXpPerLevel());
    }

    // --- Talent tree: unlocked nodes & spent points ---

    public static boolean isNodeUnlocked(Player player, String nodeId) {
        return readList(data(player).getList("nodes", Tag.TAG_STRING)).contains(nodeId);
    }

    public static Set<String> unlockedNodes(Player player) {
        return readList(data(player).getList("nodes", Tag.TAG_STRING));
    }

    public static void unlockNode(Player player, String nodeId, int cost) {
        CompoundTag d = data(player);
        Set<String> set = new LinkedHashSet<>(readList(d.getList("nodes", Tag.TAG_STRING)));
        set.add(nodeId);
        ListTag list = new ListTag();
        for (String id : set) {
            list.add(StringTag.valueOf(id));
        }
        d.put("nodes", list);
        d.putInt("spent", d.getInt("spent") + cost);
        save(player, d);
    }

    public static int spentPoints(Player player) {
        return data(player).getInt("spent");
    }

    /** Points available to spend = level earned minus points already spent. */
    public static int pointsAvailable(Player player) {
        return Math.max(0, getLevel(player) - spentPoints(player));
    }

    /** Refunds all spent points and clears every unlocked node. */
    public static void respec(Player player) {
        CompoundTag d = data(player);
        d.putInt("spent", 0);
        d.remove("nodes");
        save(player, d);
    }

    // --- Learn from Defeat: last killing damage type ---

    public static void recordKiller(Player player, String damageKey) {
        CompoundTag data = data(player);
        data.putString("last_killer_type", damageKey);
        data.putLong("last_killer_time", player.level().getGameTime());
        save(player, data);
    }

    public static String lastKillerType(Player player) {
        return data(player).getString("last_killer_type");
    }

    public static long lastKillerTime(Player player) {
        return data(player).getLong("last_killer_time");
    }

    /** Stable key for a damage source: its damage type registry id. */
    public static String damageKey(net.minecraft.world.damagesource.DamageSource source) {
        return source.typeHolder().unwrapKey()
                .map(k -> k.location().toString())
                .orElseGet(source::getMsgId);
    }

    // --- Second Wind cooldown ---

    public static long secondWindReadyAt(Player player) {
        return data(player).getLong("second_wind_ready");
    }

    public static void markSecondWindUsed(Player player, long gameTime) {
        CompoundTag d = data(player);
        d.putLong("second_wind_ready", gameTime);
        save(player, d);
    }

    // --- Muscle Memory: repeated-action stacks ---

    /**
     * Records an artisan action ("mine"/"harvest"). Repeating the same
     * action within {@code windowTicks} increments the stack (capped);
     * a different action or an expired window resets it to 1.
     * Returns the stack count after the update.
     */
    public static int recordArtisanAction(Player player, String action,
            int windowTicks, int cap) {
        CompoundTag d = data(player);
        long now = player.level().getGameTime();
        int stacks;
        if (now - d.getLong("mm_time") <= windowTicks
                && d.getString("mm_action").equals(action)) {
            stacks = Math.min(Math.max(1, cap), d.getInt("mm_stacks") + 1);
        } else {
            stacks = 1;
        }
        d.putString("mm_action", action);
        d.putLong("mm_time", now);
        d.putInt("mm_stacks", stacks);
        save(player, d);
        return stacks;
    }

    /**
     * Current Muscle Memory stack count, or 0 once the action window has
     * expired. Stacks must decay — otherwise the bonus lasts forever.
     */
    public static int artisanStacks(Player player, int windowTicks) {
        CompoundTag d = data(player);
        if (windowTicks > 0
                && player.level().getGameTime() - d.getLong("mm_time") > windowTicks) {
            return 0;
        }
        return d.getInt("mm_stacks");
    }

    // --- Battle Momentum: consecutive-hit stacks ---

    /**
     * Records a melee combat hit. Repeating within {@code windowTicks}
     * increments the stack (capped); otherwise resets to 1.
     * Returns the stack count after the update.
     */
    public static int recordCombatHit(Player player, long gameTime,
            int windowTicks, int cap) {
        CompoundTag d = data(player);
        int stacks;
        if (gameTime - d.getLong("combat_hit_time") <= windowTicks) {
            stacks = Math.min(Math.max(1, cap), d.getInt("combat_stacks") + 1);
        } else {
            stacks = 1;
        }
        d.putLong("combat_hit_time", gameTime);
        d.putInt("combat_stacks", stacks);
        save(player, d);
        return stacks;
    }

    public static int combatStacks(Player player) {
        return data(player).getInt("combat_stacks");
    }

    // --- Spell Weave: charges granted by magic damage ---

    public static long weaveExpiry(Player player) {
        return data(player).getLong("weave_expiry");
    }

    public static int weaveCharges(Player player) {
        return data(player).getInt("weave_charges");
    }

    public static void setWeave(Player player, long expiry, int charges) {
        CompoundTag d = data(player);
        d.putLong("weave_expiry", expiry);
        d.putInt("weave_charges", charges);
        save(player, d);
    }

    /** Consumes one Spell Weave charge if still active. */
    public static boolean consumeWeave(Player player, long gameTime) {
        CompoundTag d = data(player);
        if (gameTime >= d.getLong("weave_expiry") || d.getInt("weave_charges") <= 0) {
            return false;
        }
        d.putInt("weave_charges", d.getInt("weave_charges") - 1);
        save(player, d);
        return true;
    }

    // --- Mentor: last combat time (Tactician aura) ---

    public static long lastCombatTime(Player player) {
        return data(player).getLong("last_combat");
    }

    public static void markCombat(Player player, long gameTime) {
        CompoundTag d = data(player);
        d.putLong("last_combat", gameTime);
        save(player, d);
    }

    // --- Prospector reveal cooldown ---

    public static long prospectorReadyAt(Player player) {
        return data(player).getLong("prospector_ready");
    }

    public static void markProspectorUsed(Player player, long gameTime, int cooldownTicks) {
        CompoundTag d = data(player);
        d.putLong("prospector_ready", gameTime + cooldownTicks);
        save(player, d);
    }

    // --- Warrior XP: mob types already killed ---

    public static boolean isMobSeen(Player player, String mobId) {
        return readList(data(player).getList("seen_mobs", Tag.TAG_STRING)).contains(mobId);
    }

    public static void markMobSeen(Player player, String mobId) {
        CompoundTag d = data(player);
        Set<String> set = new LinkedHashSet<>(readList(d.getList("seen_mobs", Tag.TAG_STRING)));
        set.add(mobId);
        ListTag list = new ListTag();
        for (String id : set) {
            list.add(StringTag.valueOf(id));
        }
        d.put("seen_mobs", list);
        save(player, d);
    }
}
