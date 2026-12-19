package com.example.tensuraagriculture.prodigy;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.example.tensuraagriculture.Config;

import net.minecraft.server.level.ServerPlayer;

/**
 * Prodigy talent-tree XP engine. Six sources, each with a configurable
 * per-minute anti-AFK cap (0 = unlimited). All XP requires the Prodigy
 * skill to be learned and toggled on.
 */
public final class ProdigyXp {
    public enum Source {
        TRICKLE, SCHOLAR, WARRIOR, ARTISAN, SURVIVOR, MENTOR;

        public String configKey() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final long WINDOW_MS = 60_000;

    /** player -> source -> {timestamp, amount} pairs granted in the window. */
    private static final Map<UUID, Map<Source, Deque<double[]>>> HISTORY = new HashMap<>();

    private ProdigyXp() {}

    public static boolean hasProdigy(ServerPlayer player) {
        if (!Config.prodigyEnabled()) {
            return false;
        }
        return io.github.manasmods.manascore.skill.api.SkillAPI.getSkillsFrom(player)
                .getSkill(com.example.tensuraagriculture.skill.ProdigySkill.PRODIGY_ID)
                .map(io.github.manasmods.manascore.skill.api.ManasSkillInstance::isToggled)
                .orElse(false);
    }

    /**
     * Grants XP from a source, respecting the per-minute cap.
     * Returns the amount actually granted.
     */
    public static double addXp(ServerPlayer player, Source source, double amount) {
        if (amount <= 0 || !hasProdigy(player)) {
            return 0;
        }
        // Harvester node: +% XP from farming/mining.
        if (source == Source.ARTISAN) {
            amount *= 1.0 + ProdigyEffects.artisanXpBonusPercent(player) / 100.0;
        }
        double cap = Config.prodigyXpCap(source.configKey());
        if (cap > 0) {
            long now = System.currentTimeMillis();
            Deque<double[]> window = window(player, source);
            while (!window.isEmpty() && now - (long) window.peekFirst()[0] > WINDOW_MS) {
                window.pollFirst();
            }
            double used = 0;
            for (double[] e : window) {
                used += e[1];
            }
            if (used + amount > cap) {
                return 0;
            }
            window.addLast(new double[]{now, amount});
        }
        ProdigyData.addXp(player, amount);
        // Actionbar feedback so gains are visible; trickle is silent.
        if (source != Source.TRICKLE) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "tensuraagriculture.prodigy_tree.xp_gain",
                    (long) amount, source.configKey()), true);
        }
        return amount;
    }

    private static Deque<double[]> window(ServerPlayer player, Source source) {
        return HISTORY.computeIfAbsent(player.getUUID(), k -> new HashMap<>())
                .computeIfAbsent(source, k -> new ArrayDeque<>());
    }

    public static void clearPlayer(UUID id) {
        HISTORY.remove(id);
    }

    // ---------- named amounts (first-pass defaults, tune later) ----------

    public static final double TRICKLE = 0; // uses config prodigyXpTrickle per second
    public static final double SKILL_LEARNED = 25;
    public static final double MASTERY_GAIN = 2;
    public static final double FIRST_KILL = 30;
    public static final double KILL = 10;
    public static final double BLOCK_BREAK = 1;
    public static final double CROP_HARVEST = 3;
    public static final double DAMAGE_TAKEN = 1;
    public static final double NEAR_DEATH = 20;
    public static final double RESISTANCE_LEARNED = 15;
    public static final double ALLY_EVENT = 10;
}
