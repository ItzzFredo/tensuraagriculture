package com.example.tensuraagriculture.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.example.tensuraagriculture.network.ProdigyNetwork.NodeSnapshot;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client-side cache of the Prodigy talent tree (nodes + player state). */
public final class ProdigyTreeClient {
    private ProdigyTreeClient() {}

    public static final class NodeView {
        public final String id, branch, name, desc, effectType;
        public final int cost, x, y;
        public final List<String> requires;
        public final com.google.gson.JsonObject params;

        NodeView(NodeSnapshot s) {
            this.id = s.id();
            this.branch = s.branch();
            this.name = s.name();
            this.desc = s.desc();
            this.effectType = s.effectType();
            this.cost = s.cost();
            this.x = s.x();
            this.y = s.y();
            this.requires = s.requires();
            this.params = JsonParser.parseString(s.paramsJson()).getAsJsonObject();
        }
    }

    private static final List<NodeView> NODES = new ArrayList<>();
    private static final Set<String> UNLOCKED = new LinkedHashSet<>();
    private static double xp;
    private static int level;
    private static int pointsAvailable;
    private static int spent;
    private static boolean open;

    public static void open(List<NodeSnapshot> nodes, double xp, int level,
            int pointsAvailable, int spent, List<String> unlocked) {
        NODES.clear();
        for (NodeSnapshot s : nodes) {
            NODES.add(new NodeView(s));
        }
        applyState(xp, level, pointsAvailable, spent, unlocked);
        open = true;
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ProdigyTreeScreen());
    }

    public static void updateState(double xp, int level, int pointsAvailable, int spent,
            List<String> unlocked, List<String> messages) {
        applyState(xp, level, pointsAvailable, spent, unlocked);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            for (String m : messages) {
                switch (m) {
                    case "purchased" -> mc.player.displayClientMessage(
                            Component.translatable("tensuraagriculture.prodigy_tree.purchased"), true);
                    case "failed" -> mc.player.displayClientMessage(
                            Component.translatable("tensuraagriculture.prodigy_tree.purchase_failed"), true);
                    case "respec_ok" -> mc.player.displayClientMessage(
                            Component.translatable("tensuraagriculture.prodigy_tree.respec_ok"), true);
                    case "respec_nothing" -> mc.player.displayClientMessage(
                            Component.translatable("tensuraagriculture.prodigy_tree.respec_nothing"), true);
                    case "respec_no_item" -> mc.player.displayClientMessage(
                            Component.translatable("tensuraagriculture.prodigy_tree.respec_no_item",
                                    respecItemName(), com.example.tensuraagriculture.Config.prodigyRespecCount()), true);
                    default -> { }
                }
            }
        }
        // If the tree screen is open, it reads state live each frame.
    }

    /** Display name of the configured respec item for messages. */
    private static String respecItemName() {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation
                .tryParse(com.example.tensuraagriculture.Config.prodigyRespecItem());
        if (id == null) {
            return com.example.tensuraagriculture.Config.prodigyRespecItem();
        }
        net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
        return item == net.minecraft.world.item.Items.AIR
                ? com.example.tensuraagriculture.Config.prodigyRespecItem()
                : new net.minecraft.world.item.ItemStack(item).getHoverName().getString();
    }

    private static void applyState(double xp, int level, int pointsAvailable,
            int spent, List<String> unlocked) {
        ProdigyTreeClient.xp = xp;
        ProdigyTreeClient.level = level;
        ProdigyTreeClient.pointsAvailable = pointsAvailable;
        ProdigyTreeClient.spent = spent;
        UNLOCKED.clear();
        UNLOCKED.addAll(unlocked);
    }

    public static List<NodeView> nodes() { return NODES; }
    public static Set<String> unlocked() { return UNLOCKED; }
    public static double xp() { return xp; }
    public static int level() { return level; }
    public static int pointsAvailable() { return pointsAvailable; }
    public static int spent() { return spent; }
    public static boolean isOpen() { return open; }
    public static void setOpen(boolean v) { open = v; }
}
