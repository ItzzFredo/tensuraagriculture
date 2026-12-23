package com.example.tensuraagriculture.network;

import java.util.ArrayList;
import java.util.List;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.prodigy.ProdigyData;
import com.example.tensuraagriculture.skill.prodigy.ProdigyNode;
import com.example.tensuraagriculture.skill.prodigy.ProdigyTree;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Talent-tree networking:
 *  - S2C OpenTree: full node defs + player state, opens the GUI.
 *  - S2C TreeState: state refresh after purchase/respec/login.
 *  - C2S Purchase / Respec requests (server validates everything).
 */
public final class ProdigyNetwork {
    private ProdigyNetwork() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(RegisterPayloadHandlersEvent.class, ProdigyNetwork::onRegister);
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(OpenTreePayload.TYPE, OpenTreePayload.CODEC, OpenTreePayload::handle);
        registrar.playToClient(TreeStatePayload.TYPE, TreeStatePayload.CODEC, TreeStatePayload::handle);
        registrar.playToClient(XpHudPayload.TYPE, XpHudPayload.CODEC, XpHudPayload::handle);
        registrar.playToClient(MiningSpeedPayload.TYPE, MiningSpeedPayload.CODEC, MiningSpeedPayload::handle);
        registrar.playToServer(PurchasePayload.TYPE, PurchasePayload.CODEC, PurchasePayload::handle);
        registrar.playToServer(RespecPayload.TYPE, RespecPayload.CODEC, RespecPayload::handle);
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "prodigy/" + path);
    }

    // ---------- shared node snapshot ----------

    public record NodeSnapshot(String id, String branch, int cost, List<String> requires,
            String name, String desc, String effectType, String paramsJson,
            int x, int y) {}

    private static List<NodeSnapshot> snapshots() {
        List<NodeSnapshot> out = new ArrayList<>();
        for (ProdigyNode n : ProdigyTree.all()) {
            out.add(new NodeSnapshot(n.id(), n.branch(), n.cost(), List.of(n.requires()),
                    n.name(), n.desc(), n.effectType(), n.params().toString(), n.x(), n.y()));
        }
        return out;
    }

    // ---------- S2C: open the tree screen ----------

    public record OpenTreePayload(List<NodeSnapshot> nodes, double xp, int level,
            int pointsAvailable, int spent, List<String> unlocked) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OpenTreePayload> TYPE =
                new CustomPacketPayload.Type<>(ProdigyNetwork.rl("open_tree"));
        public static final StreamCodec<FriendlyByteBuf, OpenTreePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    writeNodes(buf, p.nodes);
                    buf.writeDouble(p.xp);
                    buf.writeVarInt(p.level);
                    buf.writeVarInt(p.pointsAvailable);
                    buf.writeVarInt(p.spent);
                    writeStrings(buf, p.unlocked);
                },
                buf -> new OpenTreePayload(readNodes(buf), buf.readDouble(), buf.readVarInt(),
                        buf.readVarInt(), buf.readVarInt(), readStrings(buf)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.ProdigyTreeClient
                    .open(nodes, xp, level, pointsAvailable, spent, unlocked));
        }
    }

    // ---------- S2C: state refresh ----------

    public record TreeStatePayload(double xp, int level, int pointsAvailable, int spent,
            List<String> unlocked, List<String> messages) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<TreeStatePayload> TYPE =
                new CustomPacketPayload.Type<>(ProdigyNetwork.rl("tree_state"));
        public static final StreamCodec<FriendlyByteBuf, TreeStatePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeDouble(p.xp);
                    buf.writeVarInt(p.level);
                    buf.writeVarInt(p.pointsAvailable);
                    buf.writeVarInt(p.spent);
                    writeStrings(buf, p.unlocked);
                    writeStrings(buf, p.messages);
                },
                buf -> new TreeStatePayload(buf.readDouble(), buf.readVarInt(),
                        buf.readVarInt(), buf.readVarInt(), readStrings(buf), readStrings(buf)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.ProdigyTreeClient
                    .updateState(xp, level, pointsAvailable, spent, unlocked, messages));
        }
    }

    // ---------- S2C: XP HUD bar state ----------

    /**
     * Lightweight display sync for the transient Prodigy XP bar above the
     * vanilla experience bar. Server computes the display values so the
     * client never reads config; {@code animate} restarts the show timer.
     */
    public record XpHudPayload(boolean active, int level, double cur, double need,
            float progress, boolean animate) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<XpHudPayload> TYPE =
                new CustomPacketPayload.Type<>(ProdigyNetwork.rl("xp_hud"));
        public static final StreamCodec<FriendlyByteBuf, XpHudPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBoolean(p.active);
                    buf.writeVarInt(p.level);
                    buf.writeDouble(p.cur);
                    buf.writeDouble(p.need);
                    buf.writeFloat(p.progress);
                    buf.writeBoolean(p.animate);
                },
                buf -> new XpHudPayload(buf.readBoolean(), buf.readVarInt(),
                        buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readBoolean()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.ProdigyHud
                    .onSync(active, level, cur, need, progress, animate));
        }
    }

    // ---------- S2C: Strong Arm mining speed (client drives break progress) ----------

    public record MiningSpeedPayload(float mult) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<MiningSpeedPayload> TYPE =
                new CustomPacketPayload.Type<>(ProdigyNetwork.rl("mining_speed"));
        public static final StreamCodec<FriendlyByteBuf, MiningSpeedPayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeFloat(p.mult),
                buf -> new MiningSpeedPayload(buf.readFloat()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.ProdigyClientState
                    .setMiningSpeedMult(mult));
        }
    }

    // ---------- C2S ----------

    public record PurchasePayload(String nodeId) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<PurchasePayload> TYPE =
                new CustomPacketPayload.Type<>(ProdigyNetwork.rl("purchase"));
        public static final StreamCodec<FriendlyByteBuf, PurchasePayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeUtf(p.nodeId),
                buf -> new PurchasePayload(buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    List<String> msgs = new ArrayList<>();
                    if (ProdigyTree.purchase(player, nodeId)) {
                        msgs.add("purchased");
                    } else {
                        msgs.add("failed");
                    }
                    sendTreeState(player, msgs);
                }
            });
        }
    }

    public record RespecPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<RespecPayload> TYPE =
                new CustomPacketPayload.Type<>(ProdigyNetwork.rl("respec"));
        public static final StreamCodec<FriendlyByteBuf, RespecPayload> CODEC = StreamCodec.of(
                (buf, p) -> {}, buf -> new RespecPayload());

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    List<String> msgs = new ArrayList<>();
                    msgs.add(switch (ProdigyTree.respec(player)) {
                        case "ok" -> "respec_ok";
                        case "nothing" -> "respec_nothing";
                        default -> "respec_no_item";
                    });
                    sendTreeState(player, msgs);
                }
            });
        }
    }

    // ---------- server -> client ----------

    public static void sendOpenTree(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenTreePayload(snapshots(),
                ProdigyData.getXp(player), ProdigyData.getLevel(player),
                ProdigyData.pointsAvailable(player), ProdigyData.spentPoints(player),
                List.copyOf(ProdigyData.unlockedNodes(player))));
    }

    public static void sendTreeState(ServerPlayer player) {
        sendTreeState(player, List.of());
    }

    public static void sendTreeState(ServerPlayer player, List<String> messages) {
        PacketDistributor.sendToPlayer(player, new TreeStatePayload(
                ProdigyData.getXp(player), ProdigyData.getLevel(player),
                ProdigyData.pointsAvailable(player), ProdigyData.spentPoints(player),
                List.copyOf(ProdigyData.unlockedNodes(player)), messages));
        sendMiningSpeedMult(player);
    }

    /** Last mining-speed value sent per player, for change detection. */
    private static final java.util.Map<java.util.UUID, Float> MINING_SPEED_LAST_SENT =
            new java.util.HashMap<>();

    /**
     * The multiplier the client should apply. Must mirror the server-side
     * {@code onBreakSpeed} gate exactly: no Prodigy (untoggled, disabled
     * or unlearned) means 1.0, otherwise the client would predict faster
     * breaks than the server allows.
     */
    private static float miningSpeedMultFor(ServerPlayer player) {
        return (float) (com.example.tensuraagriculture.prodigy.ProdigyXp.hasProdigy(player)
                ? com.example.tensuraagriculture.prodigy.ProdigyEffects.miningSpeedMult(player)
                : 1.0);
    }

    /** Pushes the Strong Arm multiplier; the client needs it for break progress. */
    public static void sendMiningSpeedMult(ServerPlayer player) {
        float mult = miningSpeedMultFor(player);
        MINING_SPEED_LAST_SENT.put(player.getUUID(), mult);
        PacketDistributor.sendToPlayer(player, new MiningSpeedPayload(mult));
    }

    /**
     * Called ~once per second from the player tick: resend only when the
     * value actually changed — covers the Muscle Memory window expiring,
     * /prodigy level|points|xp|reset, and Prodigy toggles, none of which
     * fire a dedicated sync.
     */
    public static void syncMiningSpeedMult(ServerPlayer player) {
        float mult = miningSpeedMultFor(player);
        Float last = MINING_SPEED_LAST_SENT.get(player.getUUID());
        if (last == null || Math.abs(last - mult) > 0.0001f) {
            sendMiningSpeedMult(player);
        }
    }

    /** Drops the per-player sync record on disconnect. */
    public static void forgetMiningSpeedSync(java.util.UUID id) {
        MINING_SPEED_LAST_SENT.remove(id);
    }

    /**
     * Pushes the XP HUD state to a player. {@code animate} restarts the
     * client's show-and-fade timer; plain syncs just update the values.
     */
    public static void sendXpHud(net.minecraft.world.entity.player.Player player,
            boolean animate) {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        boolean active = com.example.tensuraagriculture.prodigy.ProdigyXp.hasProdigy(sp);
        double perLevel = Config.prodigyXpPerLevel();
        int level = ProdigyData.getLevel(sp);
        double xp = ProdigyData.getXp(sp);
        // XP past the level cap clamps to a full bar.
        double cur = Math.min(Math.max(0, xp - level * perLevel), perLevel);
        float progress = perLevel > 0 ? (float) Math.min(1.0, cur / perLevel) : 0f;
        PacketDistributor.sendToPlayer(sp,
                new XpHudPayload(active, level, cur, perLevel, progress, animate));
    }

    // ---------- codec helpers ----------

    private static void writeNodes(FriendlyByteBuf buf, List<NodeSnapshot> nodes) {
        buf.writeVarInt(nodes.size());
        for (NodeSnapshot n : nodes) {
            buf.writeUtf(n.id());
            buf.writeUtf(n.branch());
            buf.writeVarInt(n.cost());
            writeStrings(buf, n.requires());
            buf.writeUtf(n.name());
            buf.writeUtf(n.desc());
            buf.writeUtf(n.effectType());
            buf.writeUtf(n.paramsJson());
            buf.writeVarInt(n.x());
            buf.writeVarInt(n.y());
        }
    }

    private static List<NodeSnapshot> readNodes(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<NodeSnapshot> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            out.add(new NodeSnapshot(buf.readUtf(), buf.readUtf(), buf.readVarInt(),
                    readStrings(buf), buf.readUtf(), buf.readUtf(), buf.readUtf(),
                    buf.readUtf(), buf.readVarInt(), buf.readVarInt()));
        }
        return out;
    }

    private static void writeStrings(FriendlyByteBuf buf, List<String> values) {
        buf.writeVarInt(values.size());
        for (String s : values) {
            buf.writeUtf(s);
        }
    }

    private static List<String> readStrings(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<String> out = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            out.add(buf.readUtf());
        }
        return out;
    }
}
