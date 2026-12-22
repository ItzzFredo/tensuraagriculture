package com.example.tensuraagriculture.network;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.race.PlantSizeData;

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
 * Plant Size networking: S2C adjust-state (client starts/stops capturing
 * the mouse wheel) and C2S scroll deltas while the skill key is held.
 */
public final class PlantSizeNetwork {
    private PlantSizeNetwork() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(RegisterPayloadHandlersEvent.class, PlantSizeNetwork::onRegister);
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(StatePayload.TYPE, StatePayload.CODEC, StatePayload::handle);
        registrar.playToServer(AdjustPayload.TYPE, AdjustPayload.CODEC, AdjustPayload::handle);
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "plant_size/" + path);
    }

    // S2C: whether the client should capture scroll input, plus current scale.
    public record StatePayload(boolean adjusting, float scale) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<StatePayload> TYPE =
                new CustomPacketPayload.Type<>(PlantSizeNetwork.rl("state"));
        public static final StreamCodec<FriendlyByteBuf, StatePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBoolean(p.adjusting);
                    buf.writeFloat(p.scale);
                },
                buf -> new StatePayload(buf.readBoolean(), buf.readFloat()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.example.tensuraagriculture.client.PlantSizeClientState
                    .update(adjusting, scale));
        }
    }

    // C2S: one scroll notch while adjust mode is active.
    public record AdjustPayload(float scrollDelta) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AdjustPayload> TYPE =
                new CustomPacketPayload.Type<>(PlantSizeNetwork.rl("adjust"));
        public static final StreamCodec<FriendlyByteBuf, AdjustPayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeFloat(p.scrollDelta),
                buf -> new AdjustPayload(buf.readFloat()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public void handle(IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                        && PlantSizeData.isAdjusting(player)) {
                    PlantSizeData.adjustScale(player, scrollDelta);
                }
            });
        }
    }

    public static void sendState(ServerPlayer player, boolean adjusting, double scale) {
        PacketDistributor.sendToPlayer(player,
                new StatePayload(adjusting, (float) scale));
    }
}
