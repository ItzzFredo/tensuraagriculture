package com.example.tensuraagriculture;

import java.util.Arrays;

import com.mojang.serialization.Codec;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-player Life Bottle drink counters, kept in a NeoForge attachment so the
 * data is saved with the player and copied on death (copyOnDeath).
 */
public final class LifeBottleData {
    private LifeBottleData() {
    }

    private static final int SIZE = LifeBottleItem.Type.values().length;

    private static final Codec<int[]> CODEC = Codec.INT.listOf().xmap(
            list -> list.stream().mapToInt(Integer::intValue).toArray(),
            arr -> Arrays.stream(arr).boxed().toList());

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TensuraAgriculture.MODID);

    public static final net.neoforged.neoforge.registries.DeferredHolder<AttachmentType<?>, AttachmentType<int[]>>
            COUNTS = ATTACHMENTS.register("life_bottle_counts",
                    () -> AttachmentType.<int[]>builder(LifeBottleData::newCounts)
                            .serialize(CODEC)
                            .copyOnDeath()
                            .build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }

    private static int[] newCounts() {
        return new int[SIZE];
    }

    private static int[] counts(Player player) {
        int[] counts = player.getData(COUNTS.get());
        if (counts == null || counts.length < SIZE) {
            counts = newCounts();
            player.setData(COUNTS.get(), counts);
        }
        return counts;
    }

    public static int drinks(Player player, LifeBottleItem.Type type) {
        return counts(player)[type.ordinal()];
    }

    public static void recordDrink(Player player, LifeBottleItem.Type type) {
        int[] counts = counts(player);
        counts[type.ordinal()]++;
        player.setData(COUNTS.get(), counts);
    }
}
