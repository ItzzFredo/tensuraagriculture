package com.example.tensuraagriculture;

import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Grants Tensura's signature "engraving" enchantments to gear that evolves
 * through Tensura Gear Evolution's addon chains. Gear Evolution only resolves
 * engravings for its own builtin chains, so items chained via addon_chains
 * (our paxels, Mystical Agriculture/Agradditions gear, the silver farming
 * tools) would otherwise evolve without any enchantments.
 *
 * The rules mirror Tensura's own gear_existence data: holy_coat for the
 * silver/mithril-tier gear and tsukumogami for hihiirokane-tier gear. The two
 * enchantments share Tensura's engraving_exclusive set, so each item gets at
 * most one of them.
 */
public final class EvolutionEnchants {

    private record Entry(ResourceLocation enchantment, int level) {
    }

    private static final ResourceLocation HOLY_COAT =
            ResourceLocation.fromNamespaceAndPath("tensura", "holy_coat");
    private static final ResourceLocation TSUKUMOGAMI =
            ResourceLocation.fromNamespaceAndPath("tensura", "tsukumogami");

    /** Our paxels mirror Tensura's gear tiers exactly. */
    private static final Map<ResourceLocation, Entry> PAXEL_TABLE = Map.of(
            ResourceLocation.fromNamespaceAndPath("tensuraagriculture", "mithril_paxel"),
            new Entry(HOLY_COAT, 2),
            ResourceLocation.fromNamespaceAndPath("tensuraagriculture", "hihiirokane_paxel"),
            new Entry(TSUKUMOGAMI, 1));

    /** Mystical Agriculture/Agradditions gear piece suffixes. */
    private static final Set<String> MA_PIECES = Set.of(
            "sword", "pickaxe", "shovel", "axe", "hoe",
            "helmet", "chestplate", "leggings", "boots", "paxel",
            "shears", "bow", "crossbow", "fishing_rod", "scythe", "sickle");

    /**
     * Maps an essence tier onto Tensura's signature enchants, mirroring the
     * silver -> mithril -> hihiirokane progression: imperium ~ silver
     * (Holy Coat I), supremium ~ mithril (Holy Coat II), awakened_supremium ~
     * hihiirokane (Tsukumogami I). Lower tiers get nothing.
     */
    private static Entry forEssenceTier(String tier) {
        return switch (tier) {
            case "imperium" -> new Entry(HOLY_COAT, 1);
            case "supremium" -> new Entry(HOLY_COAT, 2);
            case "awakened_supremium" -> new Entry(TSUKUMOGAMI, 1);
            default -> null;
        };
    }

    private EvolutionEnchants() {
    }

    /**
     * Returns the signature enchantment for {@code stack}'s item, or null if
     * the item has none.
     */
    private static Entry entryFor(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            return null;
        }
        String namespace = id.getNamespace();
        String path = id.getPath();

        if (namespace.equals("tensuraagriculture")) {
            return PAXEL_TABLE.get(id);
        }
        if (namespace.equals("mysticalagriculture") || namespace.equals("mysticalagradditions")) {
            for (String piece : MA_PIECES) {
                String suffix = "_" + piece;
                if (path.endsWith(suffix)) {
                    return forEssenceTier(path.substring(0, path.length() - suffix.length()));
                }
            }
        }
        return null;
    }

    /**
     * Applies the signature enchantment for {@code stack}'s item, if it has
     * one. Safe to call on any evolved result; missing enchantments (e.g.
     * Tensura absent) are skipped silently.
     */
    public static void apply(ServerPlayer player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Entry entry = entryFor(stack);
        if (entry == null) {
            return;
        }
        Registry<Enchantment> registry = player.level().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT);
        registry.getHolder(entry.enchantment()).ifPresent(holder -> {
            if (EnchantmentHelper.getItemEnchantmentLevel(holder, stack) < entry.level()) {
                stack.enchant(holder, entry.level());
            }
        });
    }
}
