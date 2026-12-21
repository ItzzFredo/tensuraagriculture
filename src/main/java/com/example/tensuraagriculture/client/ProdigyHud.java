package com.example.tensuraagriculture.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Transient golden XP bar drawn above the vanilla experience bar. Shown
 * for a few seconds after each real Prodigy XP gain (trickle is silent),
 * rising slightly and fading out. All values arrive precomputed from the
 * server via {@code ProdigyNetwork.XpHudPayload}; nothing here is
 * authoritative.
 */
public final class ProdigyHud {
    private static final long SHOW_MS = 3000;
    private static final int BAR_W = 140;
    private static final int BAR_H = 5;
    /** Vertical offset from the settled position; the bar rises to 0. */
    private static final int RISE_PX = 5;

    private static boolean active;
    private static int level;
    private static double cur;
    private static double need;
    private static float progress;
    private static long showUntilMs;

    private ProdigyHud() {}

    public static void onSync(boolean a, int lvl, double c, double n,
            float p, boolean animate) {
        active = a;
        level = lvl;
        cur = c;
        need = n;
        progress = p;
        if (animate && a) {
            showUntilMs = System.currentTimeMillis() + SHOW_MS;
        } else if (!a) {
            showUntilMs = 0;
        }
    }

    public static void render(RenderGuiEvent.Post event) {
        if (!active) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now >= showUntilMs) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        float elapsed = SHOW_MS - (showUntilMs - now);
        float t = Math.min(1f, elapsed / SHOW_MS);
        // Ease-out cubic: quick rise, gentle settle.
        float eased = 1f - (float) Math.pow(1.0 - t, 3.0);
        int offset = Math.round((1f - eased) * RISE_PX);
        // Fade in fast, fade out over the last ~700ms.
        float alpha = Math.min(1f, elapsed / 150f)
                * Math.min(1f, (showUntilMs - now) / 700f);
        int a8 = Math.round(alpha * 255f);
        if (a8 <= 0) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        int guiW = g.guiWidth();
        int guiH = g.guiHeight();
        int cx = guiW / 2;
        // Sits above the vanilla XP level number (which tops out ~guiH-44).
        int barY = guiH - 52 + offset;
        int x0 = cx - BAR_W / 2;
        int x1 = x0 + BAR_W;
        int y1 = barY + BAR_H;

        // Dark gold backing, then the golden fill.
        g.fill(x0 - 1, barY - 1, x1 + 1, y1 + 1, (a8 << 24) | 0x2A1A00);
        int fillW = Math.round(progress * (BAR_W - 2));
        if (fillW > 0) {
            g.fill(x0, barY, x0 + fillW, y1, (a8 << 24) | 0xFFCC33);
        }

        String curStr = num(cur);
        String needStr = num(need);
        Component label = Component.translatable(
                "tensuraagriculture.prodigy_tree.hud", level, curStr, needStr);
        g.drawCenteredString(mc.font, label, cx, barY - 10 + offset,
                (a8 << 24) | 0xFFD700);
    }

    private static String num(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15) {
            return Long.toString((long) v);
        }
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
