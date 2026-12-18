package com.example.tensuraagriculture.client;

import java.util.List;
import java.util.Set;

import com.example.tensuraagriculture.client.ProdigyTreeClient.NodeView;
import com.example.tensuraagriculture.network.ProdigyNetwork;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pan/zoom talent-tree screen. World coordinates come from the server's
 * auto-layout; the camera transform is (screen - offset) * zoom.
 */
public class ProdigyTreeScreen extends Screen {
    private static final int WORLD_W = 1400;
    private static final int WORLD_H = 800;
    private static final int NODE_R = 14;

    private double camX = 0, camY = 0, zoom = 1.0;
    private boolean dragging;
    private double dragStartX, dragStartY, camStartX, camStartY;
    private NodeView hover;

    public ProdigyTreeScreen() {
        super(Component.translatable("tensuraagriculture.prodigy_tree.title"));
    }

    @Override
    protected void init() {
        camX = (WORLD_W - width) / 2.0;
        camY = (WORLD_H - height) / 2.0 + 20;
        zoom = Math.min((double) width / WORLD_W, (double) height / WORLD_H) * 0.95;
        zoom = Math.max(zoom, 0.4);
    }

    // ---------- coordinate transforms ----------

    private double toScreenX(double wx) { return (wx - camX) * zoom; }
    private double toScreenY(double wy) { return (wy - camY) * zoom; }
    private double toWorldX(double sx) { return sx / zoom + camX; }
    private double toWorldY(double sy) { return sy / zoom + camY; }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            // Respec button zone (bottom-right).
            if (mx > width - 110 && my > height - 30) {
                PacketDistributor.sendToServer(new ProdigyNetwork.RespecPayload());
                return true;
            }
            NodeView n = nodeAt(mx, my);
            if (n != null && canPurchase(n)) {
                PacketDistributor.sendToServer(new ProdigyNetwork.PurchasePayload(n.id));
                return true;
            }
            dragging = true;
            dragStartX = mx;
            dragStartY = my;
            camStartX = camX;
            camStartY = camY;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            camX = camStartX - (mx - dragStartX) / zoom;
            camY = camStartY - (my - dragStartY) / zoom;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        // Keep the world point under the cursor stationary while zooming.
        double wx = toWorldX(mx), wy = toWorldY(my);
        zoom = Math.max(0.3, Math.min(3.0, zoom * (scrollY > 0 ? 1.15 : 0.87)));
        camX = wx - mx / zoom;
        camY = wy - my / zoom;
        return true;
    }

    private NodeView nodeAt(double mx, double my) {
        double wx = toWorldX(mx), wy = toWorldY(my);
        double best = Double.MAX_VALUE;
        NodeView found = null;
        for (NodeView n : ProdigyTreeClient.nodes()) {
            double d = Math.hypot(n.x - wx, n.y - wy);
            if (d < NODE_R / zoom + 4 && d < best) {
                best = d;
                found = n;
            }
        }
        return found;
    }

    private boolean canPurchase(NodeView n) {
        Set<String> unlocked = ProdigyTreeClient.unlocked();
        if (unlocked.contains(n.id) || ProdigyTreeClient.pointsAvailable() < n.cost) {
            return false;
        }
        for (String req : n.requires) {
            if (!unlocked.contains(req)) {
                return false;
            }
        }
        return true;
    }

    private boolean requirementsMet(NodeView n) {
        Set<String> unlocked = ProdigyTreeClient.unlocked();
        for (String req : n.requires) {
            if (!unlocked.contains(req)) {
                return false;
            }
        }
        return true;
    }

    // ---------- rendering ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        hover = nodeAt(mouseX, mouseY);

        g.pose().pushPose();
        // Draw in world space via manual transform on each element.
        for (NodeView n : ProdigyTreeClient.nodes()) {
            for (String req : n.requires) {
                NodeView parent = find(req);
                if (parent != null) {
                    drawLink(g, parent, n);
                }
            }
        }
        for (NodeView n : ProdigyTreeClient.nodes()) {
            drawNode(g, n);
        }
        g.pose().popPose();

        // Header: level / xp / points.
        g.drawCenteredString(font, Component.translatable(
                "tensuraagriculture.prodigy_tree.header",
                ProdigyTreeClient.level(), (long) ProdigyTreeClient.xp(),
                ProdigyTreeClient.pointsAvailable()), width / 2, 8, 0xFFFFFF);

        // Respec button.
        g.fill(width - 112, height - 28, width - 12, height - 8, 0x80302020);
        g.drawCenteredString(font, Component.translatable("tensuraagriculture.prodigy_tree.respec"),
                width - 62, height - 22, 0xFFDDDDDD);

        // Hover tooltip.
        if (hover != null) {
            renderTooltip(g, hover, mouseX, mouseY);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private NodeView find(String id) {
        for (NodeView n : ProdigyTreeClient.nodes()) {
            if (n.id.equals(id)) {
                return n;
            }
        }
        return null;
    }

    private void drawLink(GuiGraphics g, NodeView from, NodeView to) {
        boolean lit = ProdigyTreeClient.unlocked().contains(from.id)
                && ProdigyTreeClient.unlocked().contains(to.id);
        int color = lit ? 0xFF66FF66 : 0xFF444444;
        int x1 = (int) toScreenX(from.x), y1 = (int) toScreenY(from.y);
        int x2 = (int) toScreenX(to.x), y2 = (int) toScreenY(to.y);
        // Simple line via filled rects (GuiGraphics has no line primitive pre-1.21.2 drawLine? use fillGradient trick)
        drawLine(g, x1, y1, x2, y2, color);
    }

    private static void drawLine(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int dx = Math.abs(x2 - x1), dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1, sy = y1 < y2 ? 1 : -1;
        int err = dx - dy, x = x1, y = y1;
        while (true) {
            g.fill(x, y, x + 1, y + 1, color);
            if (x == x2 && y == y2) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x += sx; }
            if (e2 < dx) { err += dx; y += sy; }
        }
    }

    private void drawNode(GuiGraphics g, NodeView n) {
        boolean unlocked = ProdigyTreeClient.unlocked().contains(n.id);
        boolean reqs = requirementsMet(n);
        boolean affordable = ProdigyTreeClient.pointsAvailable() >= n.cost;
        int cx = (int) toScreenX(n.x), cy = (int) toScreenY(n.y);
        int r = (int) (NODE_R * zoom);
        if (r < 4) r = 4;

        int color;
        if (unlocked) {
            color = branchColor(n.branch, 0xFF);
        } else if (reqs && affordable) {
            color = 0xFFFFFF; // purchasable: white
        } else if (reqs) {
            color = 0xFF888888; // met reqs, can't afford
        } else {
            color = 0xFF333333; // locked
        }
        g.fill(cx - r, cy - r, cx + r, cy + r, color);
        g.fill(cx - r + 2, cy - r + 2, cx + r - 2, cy + r - 2,
                unlocked ? darken(color) : 0xFF101010);
        if (n == hover) {
            g.fill(cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2, 0xFFFFFFFF);
        }
    }

    private static int branchColor(String branch, int alpha) {
        int rgb = switch (branch) {
            case "scholar" -> 0xFFD700;   // gold
            case "survivor" -> 0x55CC55; // green
            case "artisan" -> 0xCC8844;  // amber
            case "warrior" -> 0xCC4444;  // red
            case "mentor" -> 0xAA66DD;   // purple
            default -> 0xAAAAAA;
        };
        return (alpha << 24) | rgb;
    }

    private static int darken(int argb) {
        int r = Math.max(0, ((argb >> 16) & 0xFF) * 2 / 3);
        int g = Math.max(0, ((argb >> 8) & 0xFF) * 2 / 3);
        int b = Math.max(0, (argb & 0xFF) * 2 / 3);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void renderTooltip(GuiGraphics g, NodeView n, int mx, int my) {
        Set<String> unlocked = ProdigyTreeClient.unlocked();
        Component state = unlocked.contains(n.id)
                ? Component.translatable("tensuraagriculture.prodigy_tree.state.unlocked")
                : canPurchase(n)
                        ? Component.translatable("tensuraagriculture.prodigy_tree.state.available")
                        : Component.translatable("tensuraagriculture.prodigy_tree.state.locked");
        List<Component> lines = List.of(
                Component.literal(n.name).withColor(0xFFD700),
                Component.translatable("tensuraagriculture.prodigy_tree.cost", n.cost),
                state,
                Component.literal(n.desc).withColor(0xAAAAAA));
        g.renderComponentTooltip(font, lines, mx, my);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ProdigyTreeClient.setOpen(false);
        super.onClose();
    }
}
