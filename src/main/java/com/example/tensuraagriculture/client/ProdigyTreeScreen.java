package com.example.tensuraagriculture.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.client.ProdigyTreeClient.NodeView;
import com.example.tensuraagriculture.network.ProdigyNetwork;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pan/zoom talent-tree screen. World coordinates come from the server's
 * auto-layout; the camera transform is (screen - offset) * zoom. All text is
 * drawn in screen space (never scaled by zoom) and all shapes snap to integer
 * pixels so nothing renders blurry.
 */
public class ProdigyTreeScreen extends Screen {
    private static final int NODE_R = 16;
    private static final ResourceLocation BG_TEXTURE = ResourceLocation
            .fromNamespaceAndPath("tensuraagriculture", "textures/gui/prodigy_tree.png");

    // World-space padding around the node bounds (room for branch labels).
    private static final int PAD_LEFT = 70, PAD_RIGHT = 70;
    private static final int PAD_TOP = 110, PAD_BOTTOM = 60;

    private int minX, minY, worldW, worldH;
    private double camX, camY, zoom = 1.0;
    private boolean dragging;
    private double dragStartX, dragStartY, camStartX, camStartY;
    private NodeView hover;

    public ProdigyTreeScreen() {
        super(Component.translatable("tensuraagriculture.prodigy_tree.title"));
    }

    @Override
    protected void init() {
        // Fit the ENTIRE tree (plus padding) so all five branches are visible.
        int nx0 = Integer.MAX_VALUE, ny0 = Integer.MAX_VALUE;
        int nx1 = Integer.MIN_VALUE, ny1 = Integer.MIN_VALUE;
        for (NodeView n : ProdigyTreeClient.nodes()) {
            nx0 = Math.min(nx0, n.x); ny0 = Math.min(ny0, n.y);
            nx1 = Math.max(nx1, n.x); ny1 = Math.max(ny1, n.y);
        }
        if (nx1 <= nx0) {
            nx0 = 0; nx1 = 800; ny0 = 0; ny1 = 600;
        }
        minX = nx0 - PAD_LEFT;
        minY = ny0 - PAD_TOP;
        worldW = (nx1 + PAD_RIGHT) - minX;
        worldH = (ny1 + PAD_BOTTOM) - minY;

        zoom = Math.min((double) width / worldW, (double) height / worldH) * 0.96;
        zoom = Math.max(0.15, Math.min(2.0, zoom));
        camX = minX + worldW / 2.0 - width / (2 * zoom);
        camY = minY + worldH / 2.0 - height / (2 * zoom);
    }

    // ---------- coordinate transforms ----------

    private double toScreenX(double wx) { return (wx - camX) * zoom; }
    private double toScreenY(double wy) { return (wy - camY) * zoom; }
    private double toWorldX(double sx) { return sx / zoom + camX; }
    private double toWorldY(double sy) { return sy / zoom + camY; }

    private int nodeRadius() {
        return Math.max(6, Math.min(22, (int) Math.round(NODE_R * zoom)));
    }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (inRespecButton(mx, my)) {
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
        zoom = Math.max(0.15, Math.min(3.0, zoom * (scrollY > 0 ? 1.15 : 0.87)));
        camX = wx - mx / zoom;
        camY = wy - my / zoom;
        return true;
    }

    private NodeView nodeAt(double mx, double my) {
        double wx = toWorldX(mx), wy = toWorldY(my);
        double hitR = nodeRadius() / zoom + 6;
        double best = Double.MAX_VALUE;
        NodeView found = null;
        for (NodeView n : ProdigyTreeClient.nodes()) {
            double d = Math.hypot(n.x - wx, n.y - wy);
            if (d < hitR && d < best) {
                best = d;
                found = n;
            }
        }
        return found;
    }

    // ---------- node state ----------

    private static final int COL_AVAILABLE = 0xFFFFFFFF;
    private static final int COL_POOR = 0xFFFF8822;
    private static final int COL_LOCKED = 0xFF565B70;

    /** 0=locked, 1=reqs met but poor, 2=available, 3=unlocked */
    private int nodeState(NodeView n) {
        if (ProdigyTreeClient.unlocked().contains(n.id)) {
            return 3;
        }
        if (!requirementsMet(n)) {
            return 0;
        }
        return ProdigyTreeClient.pointsAvailable() >= n.cost ? 2 : 1;
    }

    private boolean canPurchase(NodeView n) {
        return nodeState(n) == 2;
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
        // IMPORTANT: super.render() must run FIRST. Screen.render() calls
        // renderBackground(), which runs the vanilla menu blur post-process.
        // Calling it after our drawing (as before) blurred the whole screen.
        super.render(g, mouseX, mouseY, partialTick);

        // Opaque backdrop — covers the blurred/dimmed world behind us.
        // The tree texture is stretched to the viewport; a light dark
        // tint keeps node lines and text readable over busy art.
        g.blit(BG_TEXTURE, 0, 0, width, height, 0.0f, 0.0f, 512, 320, 512, 320);
        g.fill(0, 0, width, height, 0x59000000);
        hover = nodeAt(mouseX, mouseY);

        // Links (world space, snapped to pixels).
        for (NodeView n : ProdigyTreeClient.nodes()) {
            for (String req : n.requires) {
                NodeView parent = find(req);
                if (parent != null) {
                    drawLink(g, parent, n);
                }
            }
        }
        // Nodes.
        for (NodeView n : ProdigyTreeClient.nodes()) {
            drawNode(g, n);
        }
        // Branch labels (screen-space text above each column).
        drawBranchLabels(g);
        // Header panel + stats.
        drawHeader(g);
        // Legend.
        drawLegend(g);
        // Respec button + its tooltip.
        drawRespecButton(g, mouseX, mouseY);
        // Hover tooltip.
        if (inRespecButton(mouseX, mouseY)) {
            renderRespecTooltip(g, mouseX, mouseY);
        } else if (hover != null) {
            renderTooltip(g, hover, mouseX, mouseY);
        }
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
        int state = nodeState(to);
        boolean lit = ProdigyTreeClient.unlocked().contains(from.id)
                && state == 3;
        int color = lit ? 0xFF70C070 : state >= 2 ? 0xFF8A8A96 : 0xFF3C3C48;
        int x1 = (int) Math.round(toScreenX(from.x)), y1 = (int) Math.round(toScreenY(from.y));
        int x2 = (int) Math.round(toScreenX(to.x)), y2 = (int) Math.round(toScreenY(to.y));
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
        int state = nodeState(n);
        int cx = (int) Math.round(toScreenX(n.x));
        int cy = (int) Math.round(toScreenY(n.y));
        int r = nodeRadius();

        int fill = switch (state) {
            case 3 -> branchColor(n.branch);
            case 2 -> COL_AVAILABLE;
            case 1 -> COL_POOR;
            default -> COL_LOCKED;
        };

        // Hover ring.
        if (n == hover) {
            fillCircle(g, cx, cy, r + 3, 0xFFFFFFFF);
            fillCircle(g, cx, cy, r + 1, 0xFF000000);
        }
        // Unlocked glow ring first so the body covers its center.
        if (state == 3) {
            fillCircle(g, cx, cy, r + 3, 0xFFFFFFFF);
        }
        // Body + branch-color outline. The state fill stays visible as a
        // rim around the icon — do NOT cover it with a big dark disc.
        fillCircle(g, cx, cy, r, fill);
        drawCircleOutline(g, cx, cy, r, branchColor(n.branch));
        // Item icon, scaled with the node.
        drawNodeIcon(g, n, cx, cy, r);
        // Mute only the icon area for locked/poor nodes.
        if (state <= 1) {
            int iconR = Math.max(3, (int) Math.round(r * 0.62));
            fillCircle(g, cx, cy, iconR, state == 0 ? 0x880F1018 : 0x660F1018);
        }
    }

    private void drawCircleOutline(GuiGraphics g, int cx, int cy, int r, int color) {
        // Ring via two filled circles difference is not possible; draw outer
        // ring scanlines directly: pixels where r-2 < dist <= r.
        int inner = Math.max(0, r - 2);
        for (int dy = -r; dy <= r; dy++) {
            int outer = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            int innerHalf = dy >= -inner && dy <= inner
                    ? (int) Math.sqrt(Math.max(0, inner * inner - dy * dy)) : -1;
            g.fill(cx - outer, cy + dy, cx - innerHalf, cy + dy + 1, color);
            g.fill(cx + innerHalf + 1, cy + dy, cx + outer + 1, cy + dy + 1, color);
        }
    }

    private void drawNodeIcon(GuiGraphics g, NodeView n, int cx, int cy, int r) {
        int size = Math.max(8, (int) Math.round(r * 1.2));
        float k = size / 16f;
        ItemStack stack = iconFor(n);
        g.pose().pushPose();
        g.pose().translate(cx - size / 2f, cy - size / 2f, 0f);
        g.pose().scale(k, k, 1f);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }

    /** Map each effect type to a representative vanilla item icon. */
    private static ItemStack iconFor(NodeView n) {
        Item item = switch (n.effectType) {
            case "mastery_gain", "mastery_gain_low", "mastery_and_learning",
                 "eureka", "capstone_scholar" -> Items.ENCHANTED_BOOK;
            case "learning_reduction" -> Items.WRITABLE_BOOK;
            case "damage_percent", "execute", "missing_hp_damage" -> Items.IRON_SWORD;
            case "capstone_warrior" -> Items.NETHERITE_SWORD;
            case "hit_stacks", "next_attack_bonus" -> Items.ARROW;
            case "attack_speed_crit" -> Items.SPECTRAL_ARROW;
            case "berserker" -> Items.REDSTONE;
            case "aura_flow" -> Items.GHAST_TEAR;
            case "magic_resistance", "damage_reduction_low_hp" -> Items.SHIELD;
            case "resistance_effectiveness", "resistance_bonus",
                 "resistance_degradation", "nullification_chance",
                 "shared_resistance", "capstone_survivor" -> Items.TOTEM_OF_UNDYING;
            case "max_hp" -> Items.GOLDEN_APPLE;
            case "dodge" -> Items.FEATHER;
            case "regen_percent", "hp_per_resistance", "ally_regen",
                 "ally_regen_aura" -> Items.GLISTERING_MELON_SLICE;
            case "learn_from_defeat", "shared_mastery" -> Items.BOOK;
            case "second_wind" -> Items.TOTEM_OF_UNDYING;
            case "harvest_yield", "crop_growth_speed" -> Items.WHEAT;
            case "vein_miner", "mining_speed" -> Items.DIAMOND_PICKAXE;
            case "extra_drop" -> Items.HOPPER;
            case "tool_durability" -> Items.ANVIL;
            case "fortune" -> Items.DIAMOND;
            case "ore_reveal" -> Items.COMPASS;
            case "fuel_efficiency" -> Items.BLAZE_POWDER;
            case "action_stacks" -> Items.REPEATER;
            case "xp_bonus" -> Items.EXPERIENCE_BOTTLE;
            case "ally_stats", "ally_learning", "ally_defense",
                 "ally_combat_damage", "ally_presence", "damage_per_ally",
                 "cooldown_reduction", "capstone_mentor" -> Items.PLAYER_HEAD;
            default -> branchFallback(n.branch);
        };
        return new ItemStack(item);
    }

    private static Item branchFallback(String branch) {
        return switch (branch) {
            case "scholar" -> Items.ENCHANTED_BOOK;
            case "survivor" -> Items.SHIELD;
            case "artisan" -> Items.WHEAT;
            case "warrior" -> Items.IRON_SWORD;
            case "mentor" -> Items.PLAYER_HEAD;
            default -> Items.PAPER;
        };
    }

    private static int branchColor(String branch) {
        int rgb = switch (branch) {
            case "scholar" -> 0xFFD700;   // gold
            case "survivor" -> 0x55DD55; // green
            case "artisan" -> 0xE0A030;  // amber
            case "warrior" -> 0xE04848;  // red
            case "mentor" -> 0xBB77EE;   // purple
            default -> 0xAAAAAA;
        };
        return 0xFF000000 | rgb;
    }

    /** Branch display name above each column. */
    private void drawBranchLabels(GuiGraphics g) {
        Map<String, double[]> cols = new LinkedHashMap<>(); // branch -> [sumX, count, minY]
        for (NodeView n : ProdigyTreeClient.nodes()) {
            double[] c = cols.computeIfAbsent(n.branch, k -> new double[3]);
            c[0] += n.x; c[1]++; c[2] = c[1] == 1 ? n.y : Math.min(c[2], n.y);
        }
        for (var e : cols.entrySet()) {
            double[] c = e.getValue();
            int sx = (int) Math.round(toScreenX(c[0] / c[1]));
            int sy = (int) Math.round(toScreenY(c[2])) - 30;
            if (sy < 14) sy = 14;
            Component label = Component.translatable(
                    "tensuraagriculture.prodigy_tree.branch." + e.getKey());
            g.drawCenteredString(font, label, sx, sy, branchColor(e.getKey()));
        }
    }

    private void drawHeader(GuiGraphics g) {
        Component text = Component.translatable(
                "tensuraagriculture.prodigy_tree.header",
                ProdigyTreeClient.level(), (long) ProdigyTreeClient.xp(),
                ProdigyTreeClient.pointsAvailable());
        int tw = font.width(text);
        int px = width / 2 - tw / 2 - 8, py = 6;
        g.fill(px, py, px + tw + 16, py + 14, 0xCC000000);
        g.renderOutline(px, py, tw + 16, 14, 0xFF3A3A46);
        g.drawString(font, text, px + 8, py + 3, 0xFFFFFFFF, false);
    }

    private void drawLegend(GuiGraphics g) {
        String[] keys = {"unlocked", "available", "poor", "locked"};
        int[] cols = {0xFFD700, COL_AVAILABLE, COL_POOR, COL_LOCKED};
        List<Component> labels = new ArrayList<>();
        int maxW = 0;
        for (String k : keys) {
            Component c = Component.translatable("tensuraagriculture.prodigy_tree.legend." + k);
            labels.add(c);
            maxW = Math.max(maxW, font.width(c));
        }
        int x = 10, y = height - 14 - keys.length * 12;
        int panelW = maxW + 24;
        g.fill(x - 4, y - 4, x + panelW, y + keys.length * 12 + 2, 0xAA000000);
        g.renderOutline(x - 4, y - 4, panelW, keys.length * 12 + 6, 0xFF3A3A46);
        for (int i = 0; i < keys.length; i++) {
            int dy = y + i * 12;
            fillCircle(g, x + 4, dy + 5, 4, cols[i]);
            g.drawString(font, labels.get(i), x + 14, dy, 0xFFCCCCCC, false);
        }
    }

    private boolean inRespecButton(double mx, double my) {
        return mx > width - 190 && mx < width - 10 && my > height - 38 && my < height - 10;
    }

    private void drawRespecButton(GuiGraphics g, int mx, int my) {
        boolean hoverBtn = inRespecButton(mx, my);
        int x1 = width - 190, y1 = height - 38, x2 = width - 10, y2 = height - 10;
        g.fill(x1, y1, x2, y2, hoverBtn ? 0xE0383850 : 0xD0202028);
        g.renderOutline(x1, y1, x2 - x1, y2 - y1, hoverBtn ? 0xFFFFFFFF : 0xFF8A8A96);
        int cost = Config.prodigyRespecCount();
        int textColor = hoverBtn ? 0xFFFFFFFF : 0xFFDDDDDD;
        // Label: "Respec (8× [item])" with the sprite inline.
        String prefix = "Respec (" + cost + "× ";
        int tx = x1 + 8;
        g.drawString(font, prefix, tx, y1 + 5, textColor, false);
        tx += font.width(prefix);
        drawItemIcon(g, respecItemStack(), tx, y1 + 4, 10);
        tx += 12;
        g.drawString(font, ")", tx, y1 + 5, textColor, false);
        Component sub = Component.translatable("tensuraagriculture.prodigy_tree.respec_hint");
        g.drawString(font, sub, x1 + 8, y1 + 15, 0xFF999999, false);
    }

    /** Draws an item sprite at an exact pixel size, top-left anchored. */
    private static void drawItemIcon(GuiGraphics g, ItemStack stack, int x, int y, int size) {
        float k = size / 16f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(k, k, 1f);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }

    private void renderRespecTooltip(GuiGraphics g, int mx, int my) {
        ItemStack respec = respecItemStack();
        int have = 0;
        if (minecraft.player != null) {
            for (int i = 0; i < minecraft.player.getInventory().getContainerSize(); i++) {
                ItemStack s = minecraft.player.getInventory().getItem(i);
                if (s.is(respec.getItem())) {
                    have += s.getCount();
                }
            }
        }
        int cost = Config.prodigyRespecCount();
        List<Component> lines = List.of(
                Component.literal("Respec").withColor(0xFFD700),
                Component.translatable("tensuraagriculture.prodigy_tree.respec_tooltip.desc")
                        .withColor(0xAAAAAA),
                Component.translatable("tensuraagriculture.prodigy_tree.respec_tooltip.cost",
                        cost, respec.getHoverName().getString())
                        .withColor(have >= cost ? 0xFFAAAAAA : 0xFFFF6644),
                Component.translatable("tensuraagriculture.prodigy_tree.respec_tooltip.have", have)
                        .withColor(have >= cost ? 0xFF77DD77 : 0xFFFF6644));
        g.renderComponentTooltip(font, lines, mx, my);
    }

    private static ItemStack respecItemStack() {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation
                .tryParse(Config.prodigyRespecItem());
        if (id == null) {
            return new ItemStack(Items.PAPER);
        }
        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
        return new ItemStack(item == Items.AIR ? Items.PAPER : item);
    }

    private void renderTooltip(GuiGraphics g, NodeView n, int mx, int my) {
        Map<String, NodeView> byId = new LinkedHashMap<>();
        for (NodeView v : ProdigyTreeClient.nodes()) {
            byId.put(v.id, v);
        }
        int state = nodeState(n);
        net.minecraft.network.chat.MutableComponent stateText = switch (state) {
            case 3 -> Component.translatable("tensuraagriculture.prodigy_tree.state.unlocked");
            case 2 -> Component.translatable("tensuraagriculture.prodigy_tree.state.available");
            case 1 -> Component.translatable("tensuraagriculture.prodigy_tree.state.poor");
            default -> Component.translatable("tensuraagriculture.prodigy_tree.state.locked");
        };
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(n.name).withColor(0xFFD700));
        lines.add(stateText.withColor(0xFFAAAAAA));
        lines.add(Component.translatable("tensuraagriculture.prodigy_tree.cost", n.cost));
        lines.add(Component.literal(n.desc).withColor(0xAAAAAA));
        if (!n.requires.isEmpty() && state != 3) {
            List<String> names = new ArrayList<>();
            for (String req : n.requires) {
                NodeView p = byId.get(req);
                names.add(p != null ? p.name : req);
            }
            lines.add(Component.translatable("tensuraagriculture.prodigy_tree.requires",
                    String.join(", ", names)).withColor(0xFF666666));
        }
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
