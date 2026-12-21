package com.example.tensuraagriculture.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Transient golden XP bar drawn above the vanilla experience bar. Shown
 * for a few seconds after each real Prodigy XP gain (trickle is silent),
 * fading out at the end. The fill sweeps smoothly toward each new
 * progress value. All values arrive precomputed from the server via
 * {@code ProdigyNetwork.XpHudPayload}; nothing here is authoritative.
 */
public final class ProdigyHud {
    private static final long SHOW_MS = 1500;
    /** Fill takes this long to sweep to a newly received progress value. */
    private static final long FILL_MS = 400;
    /** Last stretch of the window where the bar is fading out. */
    private static final long FADE_OUT_MS = 500;
    private static final int BAR_W = 140;
    private static final int BAR_H = 5;

    private static boolean active;
    private static int level;
    private static double cur;
    private static double need;
    /** Fill target received from the server. */
    private static float progress;
    /** Fill value the sweep started from. */
    private static float animFrom;
    private static long animStartMs;
    /** Start of the current visible streak — retriggers don't reset it. */
    private static long streakStartMs;
    private static long showUntilMs;
    private static int prevA8 = -1;

    private ProdigyHud() {}

    /** Monotonic clock — wall-clock steps would make the fade spike. */
    private static long nowMs() {
        return System.nanoTime() / 1_000_000L;
    }

    /** What the fill would show if rendered at {@code now}. */
    private static float shownAt(long now) {
        float t = Math.min(1f, (now - animStartMs) / (float) FILL_MS);
        return animFrom + (progress - animFrom) * t;
    }

    public static void onSync(boolean a, int lvl, double c, double n,
            float p, boolean animate) {
        long now = nowMs();
        com.example.tensuraagriculture.TensuraAgriculture.LOGGER.info(
                "[ProdigyHud] sync animate={} a={} lvl={} p={} remainingMs={}",
                animate, a, lvl, p, showUntilMs - now);
        if (animate && a) {
            // Once the fade-out has begun the bar is on its way out —
            // touching anything now would make it flicker back. Let the
            // current fade finish untouched; the next gain after it
            // disappears starts a fresh appearance.
            if (now < showUntilMs && showUntilMs - now < FADE_OUT_MS) {
                return;
            }
            // Sweep from whatever the fill currently displays — gains
            // chain smoothly even when they arrive faster than FILL_MS.
            animFrom = Math.min(shownAt(now), p);
            animStartMs = now;
            // Only restart the fade-in when the bar was actually
            // hidden; otherwise a straggler gain mid-window would
            // blink it out and back in.
            if (now >= showUntilMs) {
                streakStartMs = now;
            }
            showUntilMs = now + SHOW_MS;
        } else if (!a) {
            showUntilMs = 0;
        }
        active = a;
        level = lvl;
        cur = c;
        need = n;
        progress = p;
    }

    public static void render(RenderGuiEvent.Post event) {
        if (!active) {
            return;
        }
        long now = nowMs();
        if (now >= showUntilMs) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        // Fade in fast once per streak, fade out over the last ~700ms.
        float fadeIn = Math.min(1f, (now - streakStartMs) / 150f);
        float fadeOut = Math.min(1f, (showUntilMs - now) / (float) FADE_OUT_MS);
        int a8 = Math.round(fadeIn * fadeOut * 255f);
        // DEBUG: alpha must never rise once fade-out has started.
        if (a8 > 0 && prevA8 > 0 && a8 > prevA8 + 40
                && showUntilMs - now < FADE_OUT_MS) {
            com.example.tensuraagriculture.TensuraAgriculture.LOGGER.warn(
                    "[ProdigyHud] ALPHA SPIKE a8 {} -> {}, remaining {}ms, p={}, fill={}",
                    prevA8, a8, showUntilMs - now, progress, shownAt(now));
        }
        prevA8 = a8;
        if (a8 <= 0) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        int guiW = g.guiWidth();
        int guiH = g.guiHeight();
        int cx = guiW / 2;
        // Sits above the vanilla XP level number (which tops out ~guiH-44).
        int barY = guiH - 52;
        int x0 = cx - BAR_W / 2;
        int x1 = x0 + BAR_W;
        int y1 = barY + BAR_H;

        // Dark gold backing, then the golden fill.
        g.fill(x0 - 1, barY - 1, x1 + 1, y1 + 1, (a8 << 24) | 0x2A1A00);
        int fillW = Math.round(shownAt(now) * (BAR_W - 2));
        if (fillW > 0) {
            g.fill(x0, barY, x0 + fillW, y1, (a8 << 24) | 0xFFCC33);
        }

        // The bright gold label stays perceptible at alphas where the
        // dark bar is already invisible — fade it out ahead of the bar
        // so it doesn't appear to linger or reappear on its own.
        int textA8 = Math.round(a8 * Math.min(1f,
                (showUntilMs - now) / 400f));
        if (textA8 > 0) {
            String curStr = num(cur);
            String needStr = num(need);
            Component label = Component.translatable(
                    "tensuraagriculture.prodigy_tree.hud", level, curStr, needStr);
            g.drawCenteredString(mc.font, label, cx, barY - 10,
                    (textA8 << 24) | 0xFFD700);
        }
    }

    private static String num(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15) {
            return Long.toString((long) v);
        }
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
