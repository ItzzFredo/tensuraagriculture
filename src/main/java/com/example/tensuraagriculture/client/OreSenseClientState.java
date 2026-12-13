package com.example.tensuraagriculture.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class OreSenseClientState {
    public static final byte MODE_OFF = 0;
    public static final byte MODE_PULSE = 1;
    public static final byte MODE_PERSISTENT = 2;

    private static byte mode = MODE_OFF;
    private static int ticksRemaining = 0;
    private static int pulseTotal = 0;
    private static int radius = 0;
    private static final Set<String> oreIds = new HashSet<>();

    private OreSenseClientState() {}

    public static void update(byte newMode, int ticks, int newRadius, List<String> ores) {
        if (newMode == MODE_PULSE) {
            pulseTotal = Math.max(1, ticks);
        }
        mode = newMode;
        ticksRemaining = ticks;
        radius = newRadius;
        oreIds.clear();
        for (String id : ores) {
            oreIds.add(com.example.tensuraagriculture.ore.OreSenseData.normalizeOreId(id));
        }
    }

    public static void clear() {
        mode = MODE_OFF;
        ticksRemaining = 0;
        oreIds.clear();
    }

    public static void tick() {
        if (mode == MODE_PULSE) {
            spawnPulseRing();
            if (--ticksRemaining <= 0) {
                mode = MODE_OFF;
                oreIds.clear();
            }
        }
    }

    // Expanding ring of particles around the player while a Search pulse runs.
    private static void spawnPulseRing() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || mc.level == null || radius <= 0) {
            return;
        }
        double progress = 1.0 - (double) ticksRemaining / pulseTotal;
        double ringRadius = 0.5 + progress * radius;
        double px = mc.player.getX();
        double py = mc.player.getY() + 0.8;
        double pz = mc.player.getZ();
        int count = 24;
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2 * i) / count;
            double x = px + Math.cos(angle) * ringRadius;
            double z = pz + Math.sin(angle) * ringRadius;
            mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.WITCH,
                    x, py + (i % 3) * 0.25, z, 0.0, 0.02, 0.0);
        }
    }

    public static boolean isActive() {
        return mode != MODE_OFF && !oreIds.isEmpty();
    }

    public static boolean isPulsing() {
        return mode == MODE_PULSE;
    }

    public static boolean isPersistent() {
        return mode == MODE_PERSISTENT;
    }

    public static int remainingTicks() {
        return ticksRemaining;
    }

    public static int radius() {
        return radius;
    }

    public static boolean matches(BlockState state) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key != null && oreIds.contains(
                com.example.tensuraagriculture.ore.OreSenseData.normalizeOreId(key.toString()));
    }

    public static void init() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                .addListener(ClientTickEvent.Post.class, e -> tick());
    }
}
