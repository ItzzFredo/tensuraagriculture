package com.example.tensuraagriculture.ore;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

public final class OreSenseData {
    public static final ResourceLocation SKILL_ID =
            ResourceLocation.fromNamespaceAndPath(TensuraAgriculture.MODID, "ore_sense");
    private static final String DATA_KEY = "tensuraagriculture:ore_sense";

    private OreSenseData() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(DATA_KEY);
    }

    private static void save(Player player, CompoundTag data) {
        player.getPersistentData().put(DATA_KEY, data);
    }

    public static boolean isOreBlock(BlockState state) {
        if (state.is(Tags.Blocks.ORES)) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals("minecraft")) {
            return false;
        }
        String path = id.getPath();
        return path.endsWith("_ore") || path.equals("ancient_debris");
    }

    public static int getMinedCount(Player player) {
        return data(player).getInt("mined");
    }

    public static Set<String> getDiscoveredOres(Player player) {
        return readIdList(data(player).getList("ores", Tag.TAG_STRING));
    }

    public static Set<String> getSelectedOres(Player player) {
        return readIdList(data(player).getList("selected", Tag.TAG_STRING));
    }

    private static Set<String> readIdList(ListTag list) {
        Set<String> out = new LinkedHashSet<>();
        for (Tag t : list) {
            out.add(t.getAsString());
        }
        return out;
    }

    private static ListTag toListTag(Set<String> ids) {
        ListTag list = new ListTag();
        for (String id : ids) {
            list.add(StringTag.valueOf(id));
        }
        return list;
    }

    /** Called when a player breaks a block. Returns true if the skill was just learned. */
    public static boolean onOreMined(ServerPlayer player, BlockState state) {
        if (!isOreBlock(state)) {
            return false;
        }
        CompoundTag data = data(player);
        int mined = data.getInt("mined") + 1;
        data.putInt("mined", mined);

        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        Set<String> ores = getDiscoveredOres(player);
        if (ores.add(id)) {
            data.put("ores", toListTag(ores));
        }
        save(player, data);

        if (mined >= Config.oreSenseOresToLearn()) {
            // Idempotent: no-ops once the skill instance exists, so this is
            // safe to call on every ore past the threshold (covers resets).
            tryLearnSense(player);
        }
        return false;
    }

    /**
     * Grants Ore Sense as a learning instance — the same thing Tensura's
     * AttributeHandler loop does for skills whose checkAcquiringRequirement
     * passes. The skill then shows as unlearned in the Extra Skills list and
     * is finished by earning learn points through normal use.
     */
    public static void tryLearnSense(ServerPlayer player) {
        if (!hasMetOreRequirement(player)) {
            return;
        }
        if (SkillAPI.getSkillsFrom(player).getSkill(SKILL_ID).isPresent()) {
            return;
        }
        var skill = SkillAPI.getSkillRegistry().get(SKILL_ID);
        if (!(skill instanceof io.github.manasmods.tensura.ability.TensuraSkill tensuraSkill)) {
            return;
        }
        var instance = tensuraSkill.createLearningInstance(player);
        if (io.github.manasmods.tensura.ability.SkillHelper.learnSkill(player, instance)) {
            player.sendSystemMessage(Component.translatable("tensuraagriculture.ore_sense.learnable"));
        }
    }

    public static boolean hasMetOreRequirement(Player player) {
        return getMinedCount(player) >= Config.oreSenseOresToLearn();
    }

    /** Wipes all Ore Sense progress (mined count, discovered and selected ores). */
    public static void resetSenseData(Player player) {
        player.getPersistentData().remove(DATA_KEY);
    }

    /** Marks the ore requirement as met and grants the learning instance. */
    public static void unlockSense(Player player) {
        CompoundTag data = data(player);
        data.putInt("mined", Config.oreSenseOresToLearn());
        save(player, data);
        if (player instanceof ServerPlayer serverPlayer) {
            tryLearnSense(serverPlayer);
        }
    }

    public static ManasSkillInstance getSkillInstance(ServerPlayer player) {
        return SkillAPI.getSkillsFrom(player).getSkill(SKILL_ID).orElse(null);
    }

    public static double getMasteryProgress(ServerPlayer player) {
        ManasSkillInstance instance = getSkillInstance(player);
        if (instance == null) {
            return 0;
        }
        int max = instance.getMaxMastery();
        if (max <= 0) {
            return instance.isMastered(player) ? 1.0 : 0.0;
        }
        return Math.min(1.0, instance.getMastery() / max);
    }

    public static boolean isMastered(ServerPlayer player) {
        ManasSkillInstance instance = getSkillInstance(player);
        return instance != null && instance.isMastered(player);
    }

    /** -1 means unlimited. */
    public static int pickLimit(ServerPlayer player) {
        if (isMastered(player)) {
            return -1;
        }
        double p = getMasteryProgress(player);
        int base = Config.oreSenseBasePickLimit();
        int max = Config.oreSenseMaxPickLimit();
        return Math.max(1, base + (int) Math.floor((max - base) * p));
    }

    public static int senseRadius(ServerPlayer player) {
        double p = getMasteryProgress(player);
        int base = Config.oreSenseBaseRadius();
        int max = Config.oreSenseMaxRadius();
        return base + (int) Math.round((max - base) * p);
    }

    /**
     * Normalizes an ore block id so deepslate variants share one entry:
     * "minecraft:deepslate_iron_ore" -> "minecraft:iron_ore".
     */
    public static String normalizeOreId(String blockId) {
        ResourceLocation rl = ResourceLocation.tryParse(blockId);
        if (rl == null) {
            return blockId;
        }
        String path = rl.getPath();
        if (path.startsWith("deepslate_")) {
            return rl.getNamespace() + ":" + path.substring("deepslate_".length());
        }
        return rl.toString();
    }

    /** True if the normalized id or its deepslate variant exists as a block. */
    private static boolean oreVariantExists(String normalizedId) {
        ResourceLocation rl = ResourceLocation.tryParse(normalizedId);
        if (rl == null) {
            return false;
        }
        if (BuiltInRegistries.BLOCK.containsKey(rl)) {
            return true;
        }
        return BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(
                rl.getNamespace(), "deepslate_" + rl.getPath()));
    }

    /** Validates and stores a new ore selection. Returns the accepted selection. */
    public static Set<String> applySelection(ServerPlayer player, List<String> requested) {
        CompoundTag data = data(player);
        Set<String> discovered = new LinkedHashSet<>();
        for (String id : getDiscoveredOres(player)) {
            discovered.add(normalizeOreId(id));
        }
        Set<String> accepted = new LinkedHashSet<>();
        for (String id : requested) {
            String norm = normalizeOreId(id);
            if (discovered.contains(norm) && oreVariantExists(norm)) {
                accepted.add(norm);
            }
        }
        int limit = pickLimit(player);
        if (limit >= 0 && accepted.size() > limit) {
            accepted = new LinkedHashSet<>(new ArrayList<>(accepted).subList(0, limit));
        }
        data.put("selected", toListTag(accepted));
        save(player, data);
        return accepted;
    }

    /** Rarity weight for mastery rewards. Unknown/modded ores default to 2. */
    public static int rarityWeight(String blockId) {
        String path = blockId.substring(blockId.indexOf(':') + 1);
        if (path.contains("ancient_debris")) return 8;
        if (path.contains("emerald")) return 6;
        if (path.contains("diamond")) return 5;
        if (path.contains("gold")) return 4;
        if (path.contains("redstone") || path.contains("lapis")) return 3;
        if (path.contains("quartz")) return 2;
        if (path.contains("iron") || path.contains("copper")) return 2;
        if (path.contains("coal")) return 1;
        // Unknown/modded ores default to 2 — assumed more valuable than common vanilla ore.
        return 2;
    }

    /**
     * Scans the player's surroundings for selected ore blocks.
     * Returns counts keyed by block id.
     */
    public static java.util.Map<String, Integer> scanSelectedOres(ServerPlayer player) {
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        Set<String> selected = getSelectedOres(player);
        if (selected.isEmpty()) {
            return counts;
        }
        Set<net.minecraft.world.level.block.Block> wanted = new java.util.HashSet<>();
        for (String id : selected) {
            ResourceLocation rl = ResourceLocation.tryParse(normalizeOreId(id));
            if (rl == null) {
                continue;
            }
            if (BuiltInRegistries.BLOCK.containsKey(rl)) {
                wanted.add(BuiltInRegistries.BLOCK.get(rl));
            }
            ResourceLocation deep = ResourceLocation.fromNamespaceAndPath(
                    rl.getNamespace(), "deepslate_" + rl.getPath());
            if (BuiltInRegistries.BLOCK.containsKey(deep)) {
                wanted.add(BuiltInRegistries.BLOCK.get(deep));
            }
        }
        if (wanted.isEmpty()) {
            return counts;
        }
        int radius = senseRadius(player);
        var level = player.level();
        net.minecraft.core.BlockPos center = player.blockPosition();
        int minY = Math.max(level.getMinBuildHeight(), center.getY() - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + radius);
        int minCX = (center.getX() - radius) >> 4;
        int maxCX = (center.getX() + radius) >> 4;
        int minCZ = (center.getZ() - radius) >> 4;
        int maxCZ = (center.getZ() + radius) >> 4;
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int cx = minCX; cx <= maxCX; cx++) {
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                int x0 = Math.max(cx << 4, center.getX() - radius);
                int x1 = Math.min((cx << 4) + 15, center.getX() + radius);
                int z0 = Math.max(cz << 4, center.getZ() - radius);
                int z1 = Math.min((cz << 4) + 15, center.getZ() + radius);
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        for (int y = minY; y <= maxY; y++) {
                            pos.set(x, y, z);
                            var state = level.getBlockState(pos);
                            if (wanted.contains(state.getBlock())) {
                                String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                                counts.merge(id, 1, Integer::sum);
                            }
                        }
                    }
                }
            }
        }
        return counts;
    }

    /** Grants mastery based on rarity-weighted ore count found in the last scan. Minimum 1. */
    public static void grantScanMastery(ServerPlayer player) {
        ManasSkillInstance instance = getSkillInstance(player);
        if (instance == null) {
            return;
        }
        long now = player.level().getGameTime();
        var data = player.getPersistentData().getCompound(DATA_KEY);
        if (now - data.getLong("last_mastery") < 100) {
            return;
        }
        data.putLong("last_mastery", now);
        player.getPersistentData().put(DATA_KEY, data);

        var counts = scanSelectedOres(player);
        if (counts.isEmpty()) {
            instance.addMasteryPoint(player, 1.0);
            return;
        }
        double weight = 0;
        for (var e : counts.entrySet()) {
            weight += rarityWeight(e.getKey()) * e.getValue();
        }
        double points = Math.max(1.0, weight / Config.oreSenseMasteryScanDivisor());
        instance.addMasteryPoint(player, points);
    }

    public static double getMagicule(Player player) {
        return TensuraStorages.getExistenceFrom(player).getMagicule();
    }

    public static void setMagicule(Player player, double value) {
        TensuraStorages.getExistenceFrom(player).setMagicule(Math.max(0, value));
    }
}
