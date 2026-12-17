package com.example.tensuraagriculture;

import java.util.List;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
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
 * (our paxels, Mystical Agradditions paxels, the silver farming tools) would
 * otherwise evolve without any enchantments.
 *
 * The table mirrors Tensura's own gear_existence data: holy_coat for the
 * silver/mithril-tier gear and tsukumogami for hihiirokane-tier gear. The two
 * enchantments share Tensura's engraving_exclusive set, so each item gets at
 * most one of them.
 */
public final class EvolutionEnchants {

    private record Entry(ResourceLocation enchantment, int level) {
    }

    private static final Map<ResourceLocation, List<Entry>> TABLE = Map.ofEntries(
            // Our paxels mirror Tensura's gear tiers: mithril gets Holy Coat II,
            // hihiirokane gets Tsukumogami I - same as Tensura's own gear.
            Map.entry(item("tensuraagriculture", "mithril_paxel"),
                    List.of(new Entry(enchant("tensura", "holy_coat"), 2))),
            Map.entry(item("tensuraagriculture", "hihiirokane_paxel"),
                    List.of(new Entry(enchant("tensura", "tsukumogami"), 1))),
            // Agradditions paxels map their top tiers onto the same pattern:
            // imperium ~ silver (Holy Coat I), supremium ~ mithril (Holy Coat II),
            // awakened_supremium ~ hihiirokane (Tsukumogami I).
            Map.entry(item("mysticalagradditions", "imperium_paxel"),
                    List.of(new Entry(enchant("tensura", "holy_coat"), 1))),
            Map.entry(item("mysticalagradditions", "supremium_paxel"),
                    List.of(new Entry(enchant("tensura", "holy_coat"), 2))),
            Map.entry(item("mysticalagradditions", "awakened_supremium_paxel"),
                    List.of(new Entry(enchant("tensura", "tsukumogami"), 1)))
    );

    private EvolutionEnchants() {
    }

    private static ResourceLocation item(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    private static ResourceLocation enchant(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    /**
     * Applies the signature enchantments for {@code stack}'s item, if the item
     * is in the table. Safe to call on any evolved result; missing enchantments
     * (e.g. Tensura absent) are skipped silently.
     */
    public static void apply(ServerPlayer player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        List<Entry> entries = TABLE.get(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (entries == null) {
            return;
        }
        Registry<Enchantment> registry = player.level().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT);
        for (Entry entry : entries) {
            registry.getHolder(entry.enchantment()).ifPresent(holder -> {
                if (EnchantmentHelper.getItemEnchantmentLevel(holder, stack) < entry.level()) {
                    stack.enchant(holder, entry.level());
                }
            });
        }
    }
}
