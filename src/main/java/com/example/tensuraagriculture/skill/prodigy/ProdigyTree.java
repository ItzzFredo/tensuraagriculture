package com.example.tensuraagriculture.skill.prodigy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.prodigy.ProdigyData;
import com.example.tensuraagriculture.prodigy.ProdigyEffects;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Registry of Prodigy talent-tree nodes loaded from
 * data/tensuraagriculture/prodigy_tree/*.json.
 */
public final class ProdigyTree {
    private static final Gson GSON = new Gson();
    private static final Map<String, ProdigyNode> NODES = new LinkedHashMap<>();
    private static final Map<String, List<ProdigyNode>> BY_BRANCH = new LinkedHashMap<>();

    public static final String[] BRANCH_ORDER = {"scholar", "survivor", "artisan", "warrior", "mentor"};

    private ProdigyTree() {}

    // ---------- loading ----------

    /**
     * Loads nodes from datapack JSON. Called by the
     * SimpleJsonResourceReloadListener registered in TensuraAgriculture,
     * so it runs on world load and on {@code /reload}.
     */
    public static void load(Map<ResourceLocation, JsonElement> resources) {
        NODES.clear();
        BY_BRANCH.clear();
        for (var entry : resources.entrySet()) {
            try {
                JsonObject root = entry.getValue().getAsJsonObject();
                String branch = root.has("branch") ? root.get("branch").getAsString() : "unknown";
                JsonArray nodes = root.getAsJsonArray("nodes");
                for (JsonElement el : nodes) {
                    ProdigyNode node = parse(branch, el.getAsJsonObject());
                    if (node != null) {
                        NODES.put(node.id(), node);
                    }
                }
            } catch (Exception e) {
                TensuraAgriculture.LOGGER.error("Failed to load prodigy tree file {}",
                        entry.getKey(), e);
            }
        }
        layout();
        TensuraAgriculture.LOGGER.info("Loaded {} prodigy tree nodes", NODES.size());
    }

    private static ProdigyNode parse(String branch, JsonObject o) {
        String id = o.get("id").getAsString();
        JsonArray req = o.has("requires") ? o.getAsJsonArray("requires") : new JsonArray();
        String[] requires = new String[req.size()];
        for (int i = 0; i < req.size(); i++) {
            requires[i] = req.get(i).getAsString();
        }
        JsonObject effect = o.has("effect") ? o.getAsJsonObject("effect") : new JsonObject();
        JsonObject params = effect.has("params") ? effect.getAsJsonObject("params") : new JsonObject();
        // Deep-copy params so each node owns its values.
        params = JsonParser.parseString(GSON.toJson(params)).getAsJsonObject();
        return new ProdigyNode(id, branch, o.get("cost").getAsInt(), requires,
                o.get("name").getAsString(), o.get("desc").getAsString(),
                effect.has("type") ? effect.get("type").getAsString() : "none",
                params, 0, 0);
    }

    // ---------- layout (auto-position for the GUI) ----------

    private static void layout() {
        // Group by branch, compute depth = longest requires-chain within branch.
        Map<String, Integer> depth = new HashMap<>();
        for (ProdigyNode n : NODES.values()) {
            depth.put(n.id(), computeDepth(n.id(), depth, new HashSet<>()));
        }
        Map<String, Integer> branchIndex = new HashMap<>();
        for (int i = 0; i < BRANCH_ORDER.length; i++) {
            branchIndex.put(BRANCH_ORDER[i], i);
        }
        // Rebuild nodes with positions (record is immutable).
        // Column spacing must fit the widest row: maxRowNodes * SPREAD + gap.
        int maxRow = 1;
        for (String branch : BRANCH_ORDER) {
            Map<Integer, Integer> rowCounts = new HashMap<>();
            for (ProdigyNode n : NODES.values()) {
                if (n.branch().equals(branch)) {
                    int d = depth.getOrDefault(n.id(), 0);
                    rowCounts.merge(d, 1, Integer::sum);
                }
            }
            maxRow = Math.max(maxRow, rowCounts.values().stream().mapToInt(Integer::intValue).max().orElse(1));
        }
        final int SPREAD = 52;
        final int COL_GAP = 70;
        final int colSpacing = maxRow * SPREAD + COL_GAP;
        final int x0 = 80;
        Map<String, ProdigyNode> positioned = new LinkedHashMap<>();
        int bi = 0;
        for (String branch : BRANCH_ORDER) {
            List<ProdigyNode> members = new ArrayList<>();
            for (ProdigyNode n : NODES.values()) {
                if (n.branch().equals(branch)) {
                    members.add(n);
                }
            }
            members.sort(Comparator.comparingInt(n -> depth.getOrDefault(n.id(), 0)));
            // Row per depth level; spread nodes on the same row.
            Map<Integer, List<ProdigyNode>> rows = new HashMap<>();
            for (ProdigyNode n : members) {
                rows.computeIfAbsent(depth.getOrDefault(n.id(), 0), k -> new ArrayList<>()).add(n);
            }
            for (var row : rows.entrySet()) {
                List<ProdigyNode> rowNodes = row.getValue();
                for (int i = 0; i < rowNodes.size(); i++) {
                    ProdigyNode n = rowNodes.get(i);
                    int x = x0 + bi * colSpacing + (int) ((i - (rowNodes.size() - 1) / 2.0) * SPREAD);
                    int y = 60 + row.getKey() * 110;
                    positioned.put(n.id(), new ProdigyNode(n.id(), n.branch(), n.cost(),
                            n.requires(), n.name(), n.desc(), n.effectType(), n.params(),
                            (int) x, (int) y));
                }
            }
            bi++;
        }
        NODES.clear();
        NODES.putAll(positioned);
        for (ProdigyNode n : NODES.values()) {
            BY_BRANCH.computeIfAbsent(n.branch(), k -> new ArrayList<>()).add(n);
        }
    }

    private static int computeDepth(String id, Map<String, Integer> memo, Set<String> visiting) {
        if (memo.containsKey(id)) {
            return memo.get(id);
        }
        if (!visiting.add(id)) {
            return 0; // cycle guard
        }
        ProdigyNode n = NODES.get(id);
        if (n == null) {
            return 0;
        }
        int d = 0;
        for (String req : n.requires()) {
            d = Math.max(d, computeDepth(req, memo, visiting) + 1);
        }
        visiting.remove(id);
        memo.put(id, d);
        return d;
    }

    // ---------- queries ----------

    public static Collection<ProdigyNode> all() {
        return Collections.unmodifiableCollection(NODES.values());
    }

    public static ProdigyNode get(String id) {
        return NODES.get(id);
    }

    public static List<ProdigyNode> branch(String branch) {
        return BY_BRANCH.getOrDefault(branch, List.of());
    }

    /**
     * Max Prodigy level = combined cost of every enabled node, so all
     * nodes can eventually be unlocked. Recomputed on each call (cheap).
     */
    public static int maxLevel() {
        int total = 0;
        for (ProdigyNode n : NODES.values()) {
            if (n.enabled()) {
                total += n.cost();
            }
        }
        return Math.max(1, total);
    }

    public static boolean isEnabled(ProdigyNode node) {
        if (Config.isBranchDisabled(node.branch())) {
            return false;
        }
        return !Config.isNodeDisabled(node.id());
    }

    // ---------- purchase / respec ----------

    public static boolean canPurchase(ServerPlayer player, ProdigyNode node) {
        if (node == null || !node.enabled()) {
            return false;
        }
        if (ProdigyData.isNodeUnlocked(player, node.id())) {
            return false;
        }
        for (String req : node.requires()) {
            ProdigyNode reqNode = NODES.get(req);
            if (reqNode == null || !ProdigyData.isNodeUnlocked(player, req)) {
                return false;
            }
        }
        return ProdigyData.pointsAvailable(player) >= node.cost();
    }

    /** Attempts to unlock a node. Returns true on success. */
    public static boolean purchase(ServerPlayer player, String nodeId) {
        ProdigyNode node = NODES.get(nodeId);
        if (!canPurchase(player, node)) {
            return false;
        }
        ProdigyData.unlockNode(player, node.id(), node.cost());
        ProdigyEffects.onNodeChanged(player);
        return true;
    }

    /**
     * Respec: consume configured items, refund all spent points, clear nodes.
     * @return "ok", "nothing" (no points spent) or "no_item" (missing respec item)
     */
    public static String respec(ServerPlayer player) {
        int spent = ProdigyData.spentPoints(player);
        if (spent <= 0) {
            TensuraAgriculture.LOGGER.info("[prodigy] respec by {}: nothing spent",
                    player.getGameProfile().getName());
            return "nothing";
        }
        int cost = Config.prodigyRespecCount();
        ResourceLocation itemId = ResourceLocation.tryParse(Config.prodigyRespecItem());
        if (itemId == null) {
            TensuraAgriculture.LOGGER.warn("[prodigy] respec: bad respec_item config '{}'",
                    Config.prodigyRespecItem());
            return "no_item";
        }
        Item respecItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemId);
        if (respecItem == net.minecraft.world.item.Items.AIR) {
            TensuraAgriculture.LOGGER.warn("[prodigy] respec: unknown respec_item '{}'",
                    Config.prodigyRespecItem());
            return "no_item";
        }
        ItemStack needed = new ItemStack(respecItem, cost);
        // Count matching items.
        int have = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(needed.getItem())) {
                have += s.getCount();
            }
        }
        if (have < cost) {
            TensuraAgriculture.LOGGER.info("[prodigy] respec by {}: has {}/{} {}",
                    player.getGameProfile().getName(), have, cost, itemId);
            return "no_item";
        }
        int remaining = cost;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(needed.getItem())) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        ProdigyData.respec(player);
        ProdigyEffects.onNodeChanged(player);
        TensuraAgriculture.LOGGER.info("[prodigy] respec by {}: ok, {} points refunded",
                player.getGameProfile().getName(), spent);
        return "ok";
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, path);
    }
}
