package com.example.tensuraagriculture.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Transient golden XP bar drawn above the vanilla experience bar. Shown
 * for a short time after Prodigy XP gains (trickle is silent). Gains
 * keep it alive, but once the fade-out begins it is irreversible for
 * that streak — the bar can never brighten again until it has fully
 * disappeared and a later gain starts a fresh streak. The fill sweeps
 * smoothly toward each new progress value. All values arrive
 * precomputed from the server via {@code ProdigyNetwork.XpHudPayload};
 * nothing here is authoritative.
 */
public final class ProdigyHud {
    private static final long SHOW_MS = 1500;
    /** Fill takes this long to sweep to a newly received progress value. */
    private static final long FILL_MS = 400;
    /** Last stretch of the window where the bar fades out. */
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
    /** Bar hides this long after the most recent gain. */
    private static long showUntilMs;
    /**
     * The gain timestamp that anchored the current fade-out, or -1 while
     * still in the solid phase. Once set it never moves, so the fade is
     * monotonic even if later gains extend {@link #showUntilMs}.
     */
    private static long fadeAnchorGainMs = -1;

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
        if (animate && a) {
            // Sweep from whatever the fill currently displays — gains
            // chain smoothly even when they arrive faster than FILL_MS.
            animFrom = Math.min(shownAt(now), p);
            animStartMs = now;
            // Restart the fade-in when the bar was actually hidden or its
            // fade has fully completed; otherwise a straggler gain mid-window
            // would blink it out and back in. Without the faded-out check,
            // gains that keep extending showUntilMs would leave the stale
            // anchor latched forever and the bar could never reappear.
            boolean fadedOut = fadeAnchorGainMs >= 0
                    && now >= fadeAnchorGainMs + SHOW_MS;
            if (now >= showUntilMs || fadedOut) {
                streakStartMs = now;
                fadeAnchorGainMs = -1;
            }
            // Every gain extends the visible window — including ones
            // during fade-out, so the bar never expires mid-activity.
            // The fade itself is anchored and cannot recover.
            showUntilMs = now + SHOW_MS;
        } else if (!a) {
            showUntilMs = 0;
            fadeAnchorGainMs = -1;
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

        // Latch the fade anchor the first frame the bar enters its last
        // FADE_OUT_MS — from then on opacity only decreases, even if
        // later gains keep extending showUntilMs.
        if (fadeAnchorGainMs < 0 && now > showUntilMs - FADE_OUT_MS) {
            fadeAnchorGainMs = showUntilMs - SHOW_MS;
        }

        // Fade in fast once per streak; fade out over FADE_OUT_MS measured
        // from the anchored gain — monotonic regardless of extensions.
        float fadeIn = Math.min(1f, Math.max(0f, (now - streakStartMs) / 150f));
        float fadeOut = 1f;
        if (fadeAnchorGainMs >= 0) {
            fadeOut = Math.min(1f, Math.max(0f,
                    (fadeAnchorGainMs + SHOW_MS - now) / (float) FADE_OUT_MS));
        }
        int a8 = Math.round(fadeIn * fadeOut * 255f);
        // Font.adjustColor treats alpha 0-3 as fully opaque — drawing at
        // those values makes the text flash solid on the last fade frames.
        if (a8 < 4) {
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
        // dark bar is already invisible — fade it out ahead of the bar.
        int textA8 = Math.round(a8 * Math.min(1f, fadeOut * 1.6f));
        if (textA8 >= 4) {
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
