package com.example.tensuraagriculture.prodigy;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.skill.ProdigySkill;

import io.github.manasmods.tensura.config.ReincarnationConfig;
import io.github.manasmods.tensura.menu.ReincarnationMenu;

/**
 * Keeps Prodigy in Tensura's starting-unique-skill pool
 * (ReincarnationConfig.Skills.startingSkills) while prodigy.enabled is
 * true, and removes it again when disabled.
 *
 * Tensura offers starting skills by drawing from that config list on the
 * reincarnation/character-creation screen, so appending our skill ID puts
 * Prodigy in the pool without forcing it on anyone — whether a new
 * character sees it depends on Tensura's own random selection.
 *
 * The list is repopulated from the TOML on every config load/sync, so
 * this runs periodically on both logical sides (the selection screen
 * reads the pool client-side) rather than hooking config load, which
 * ManasCore doesn't expose an event for.
 */
public final class ProdigyStarterPool {
    private ProdigyStarterPool() {}

    private static final String ID = ProdigySkill.PRODIGY_ID.toString();
    private static int ticks;

    /** Called once per server tick; injects roughly once per second. */
    public static void serverTick() {
        if (++ticks % 20 == 0) {
            inject();
        }
    }

    /** Client side: same job for the client-side config copy. */
    public static void clientTick() {
        if (++ticks % 20 == 0) {
            inject();
        }
    }

    private static void inject() {
        try {
            ReincarnationConfig config = ReincarnationMenu.CONFIG;
            if (config == null || config.Skills == null
                    || config.Skills.startingSkills == null) {
                return;
            }
            var list = config.Skills.startingSkills;
            boolean present = list.contains(ID);
            if (Config.prodigyEnabled() && !present) {
                list.add(ID);
            } else if (!Config.prodigyEnabled() && present) {
                list.remove(ID);
            }
        } catch (Throwable t) {
            TensuraAgriculture.LOGGER.debug("Prodigy starter-pool inject skipped", t);
        }
    }
}
