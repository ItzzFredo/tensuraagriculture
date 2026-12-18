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
    private static final int NODE_R = 16;

    private int worldW = 1600, worldH = 700;
    private double camX = 0, camY = 0, zoom = 1.0;
    private boolean dragging;
    private double dragStartX, dragStartY, camStartX, camStartY;
    private NodeView hover;

    public ProdigyTreeScreen() {
        super(Component.translatable("tensuraagriculture.prodigy_tree.title"));
    }

    @Override
    protected void init() {
        // Fit the actual node bounds (layout is server-computed).
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (NodeView n : ProdigyTreeClient.nodes()) {
            minX = Math.min(minX, n.x); minY = Math.min(minY, n.y);
            maxX = Math.max(maxX, n.x); maxY = Math.max(maxY, n.y);
        }
        if (maxX > minX) {
            worldW = maxX - minX + 160;
            worldH = maxY - minY + 160;
        }
        // Open at a readable zoom centered on the tree, not fit-to-screen —
        // fitting the whole ~1800-unit tree makes every node a smudge.
        double fit = Math.min((double) width / worldW, (double) height / worldH) * 0.95;
        zoom = Math.max(0.7, Math.min(1.1, fit * 2.2));
        camX = (minX + maxX) / 2.0 - width / (2 * zoom);
        camY = (minY + maxY) / 2.0 - height / (2 * zoom);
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
        // Opaque backdrop — without it the vanilla blurred world shows
        // through the sparse tree and the whole screen looks blurry.
        g.fill(0, 0, width, height, 0xFF0B0B10);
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
        int thickness = Math.max(1, Math.min(3, (int) Math.round(2 * zoom)));
        drawLine(g, x1, y1, x2, y2, color, thickness);
    }

    private static void drawLine(GuiGraphics g, int x1, int y1, int x2, int y2,
            int color, int thickness) {
        int dx = Math.abs(x2 - x1), dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1, sy = y1 < y2 ? 1 : -1;
        int err = dx - dy, x = x1, y = y1;
        int half = thickness / 2;
        while (true) {
            g.fill(x - half, y - half, x - half + thickness, y - half + thickness, color);
            if (x == x2 && y == y2) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x += sx; }
            if (e2 < dx) { err += dx; y += sy; }
        }
    }

    /** Filled circle via horizontal scanlines — crisp at integer coords. */
    private static void fillCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    private void drawNode(GuiGraphics g, NodeView n) {
        boolean unlocked = ProdigyTreeClient.unlocked().contains(n.id);
        boolean reqs = requirementsMet(n);
        boolean affordable = ProdigyTreeClient.pointsAvailable() >= n.cost;
        int cx = (int) toScreenX(n.x), cy = (int) toScreenY(n.y);
        int r = Math.max(5, (int) Math.round(NODE_R * zoom));

        int color;
        if (unlocked) {
            color = branchColor(n.branch, 0xFF);
        } else if (reqs && affordable) {
            color = 0xFFFFFFFF; // purchasable: white
        } else if (reqs) {
            color = 0xFF888888; // met reqs, can't afford
        } else {
            color = 0xFF333333; // locked
        }
        // Hover ring behind the node.
        if (n == hover) {
            fillCircle(g, cx, cy, r + 3, 0xFFFFFFFF);
        }
        fillCircle(g, cx, cy, r, color);
        fillCircle(g, cx, cy, Math.max(2, r - Math.max(1, r / 4)), 0xFF101010);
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
