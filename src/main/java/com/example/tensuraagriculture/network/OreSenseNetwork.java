package com.example.tensuraagriculture.network;

import java.util.List;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.ore.OreSenseData;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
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

public final class OreSenseNetwork {
    public static final byte MODE_OFF = 0;
    public static final byte MODE_PULSE = 1;
    public static final byte MODE_PERSISTENT = 2;

    private OreSenseNetwork() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(RegisterPayloadHandlersEvent.class, OreSenseNetwork::onRegister);
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(OpenScreenPayload.TYPE, OpenScreenPayload.CODEC, OpenScreenPayload::handle);
        registrar.playToClient(StatePayload.TYPE, StatePayload.CODEC, StatePayload::handle);
        registrar.playToServer(SelectPayload.TYPE, SelectPayload.CODEC, SelectPayload::handle);
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "ore_sense/" + path);
    }

    // S2C: open the ore selection screen on the client.
    public record OpenScreenPayload(List<String> discovered, List<String> selected,
            int pickLimit, boolean mastered) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OpenScreenPayload> TYPE =
                new CustomPacketPayload.Type<>(OreSenseNetwork.rl("open_screen"));
        public static final StreamCodec<FriendlyByteBuf, OpenScreenPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    writeStrings(buf, p.discovered);
                    writeStrings(buf, p.selected);
                    buf.writeVarInt(p.pickLimit);
                    buf.writeBoolean(p.mastered);
                },
                buf -> new OpenScreenPayload(readStrings(buf), readStrings(buf),
                        buf.readVarInt(), buf.readBoolean()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.OreSenseClient
                    .openScreen(discovered, selected, pickLimit, mastered));
        }
    }

    // C2S: client sends its current ore selection.
    public record SelectPayload(List<String> selected) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SelectPayload> TYPE =
                new CustomPacketPayload.Type<>(OreSenseNetwork.rl("select"));
        public static final StreamCodec<FriendlyByteBuf, SelectPayload> CODEC = StreamCodec.of(
                (buf, p) -> writeStrings(buf, p.selected),
                buf -> new SelectPayload(readStrings(buf)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    OreSenseData.applySelection(player, selected);
                    ManasSkillInstance instance = OreSenseData.getSkillInstance(player);
                    if (instance != null && instance.isToggled()) {
                        sendState(player, MODE_PERSISTENT, -1);
                    }
                }
            });
        }
    }

    // S2C: tells the client whether/how the ore sense is active.
    public record StatePayload(byte mode, int ticks, int radius, List<String> ores)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<StatePayload> TYPE =
                new CustomPacketPayload.Type<>(OreSenseNetwork.rl("state"));
        public static final StreamCodec<FriendlyByteBuf, StatePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeByte(p.mode);
                    buf.writeVarInt(p.ticks);
                    buf.writeVarInt(p.radius);
                    writeStrings(buf, p.ores);
                },
                buf -> new StatePayload(buf.readByte(), buf.readVarInt(), buf.readVarInt(),
                        readStrings(buf)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.OreSenseClientState
                    .update(mode, ticks, radius, ores));
        }
    }

    /** Fires a one-shot sense pulse and grants mastery (throttled). */
    public static void activatePulse(ServerPlayer player, ManasSkillInstance instance) {
        if (OreSenseData.getSelectedOres(player).isEmpty()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component
                    .translatable("tensuraagriculture.ore_sense.no_selection"));
            return;
        }
        // Native per-mode cooldown: the Tensura HUD renders it on the ability slot.
        if (instance != null) {
            if (instance.onCoolDown(1)) {
                return;
            }
            instance.setCoolDown(Config.oreSensePulseCooldownSeconds(), 1);
        }
        firePulse(player);
    }

    /** Sends the client a sense pulse and grants scan mastery. No cooldown check. */
    public static void firePulse(ServerPlayer player) {
        sendState(player, MODE_PULSE, Config.oreSensePulseTicks());
        OreSenseData.grantScanMastery(player);
    }

    public static void sendOpenScreen(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenScreenPayload(
                List.copyOf(OreSenseData.getDiscoveredOres(player)),
                List.copyOf(OreSenseData.getSelectedOres(player)),
                OreSenseData.pickLimit(player),
                OreSenseData.isMastered(player)));
    }

    public static void sendState(ServerPlayer player, byte mode, int ticks) {
        ManasSkillInstance instance = SkillAPI.getSkillsFrom(player).getSkill(OreSenseData.SKILL_ID)
                .orElse(null);
        if (mode != MODE_OFF && instance == null) {
            mode = MODE_OFF;
        }
        PacketDistributor.sendToPlayer(player, new StatePayload(mode, ticks,
                OreSenseData.senseRadius(player), List.copyOf(OreSenseData.getSelectedOres(player))));
    }

    private static void writeStrings(FriendlyByteBuf buf, List<String> values) {
        buf.writeVarInt(values.size());
        for (String s : values) {
            buf.writeUtf(s);
        }
    }

    private static List<String> readStrings(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<String> out = new java.util.ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            out.add(buf.readUtf());
        }
        return out;
    }
}
