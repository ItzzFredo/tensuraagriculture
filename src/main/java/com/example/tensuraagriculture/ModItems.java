package com.example.tensuraagriculture;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.manasmods.tensura.item.TensuraToolTiers;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Tiers;
import net.neoforged.fml.ModList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TensuraAgriculture.MODID);

    /** Paxel name -> Tensura tool tier. */
    private static final Map<String, TensuraToolTiers> PAXELS = new LinkedHashMap<>();

    static {
        PAXELS.put("silver", TensuraToolTiers.SILVER);
        PAXELS.put("low_magisteel", TensuraToolTiers.LOW_MAGISTEEL);
        PAXELS.put("high_magisteel", TensuraToolTiers.HIGH_MAGISTEEL);
        PAXELS.put("pure_magisteel", TensuraToolTiers.PURE_MAGISTEEL);
        PAXELS.put("mithril", TensuraToolTiers.MITHRIL);
        PAXELS.put("orichalcum", TensuraToolTiers.ORICHALCUM);
        PAXELS.put("adamantite", TensuraToolTiers.ADAMANTITE);
        PAXELS.put("hihiirokane", TensuraToolTiers.HIHIIROKANE);
    }

    /** Vanilla paxel name -> vanilla tool tier. GE chain: wood->stone->iron->diamond->netherite->low_magisteel. */
    private static final Map<String, Tier> VANILLA_PAXELS = new LinkedHashMap<>();

    static {
        VANILLA_PAXELS.put("wooden", Tiers.WOOD);
        VANILLA_PAXELS.put("stone", Tiers.STONE);
        VANILLA_PAXELS.put("iron", Tiers.IRON);
        VANILLA_PAXELS.put("golden", Tiers.GOLD);
        VANILLA_PAXELS.put("diamond", Tiers.DIAMOND);
        VANILLA_PAXELS.put("netherite", Tiers.NETHERITE);
    }

    private static final Map<String, DeferredItem<? extends Item>> PAXEL_ITEMS = new LinkedHashMap<>();

    public static DeferredItem<HihiirokaneBottleItem> HIHIIROKANE_BOTTLE;
    public static DeferredItem<HihiirokaneBottleItem> HIHIIROKANE_BOTTLE_FILLED;
    /** Shared tier essence for Magicium seeds, like MA's supremium_essence. */
    public static DeferredItem<Item> MAGICIUM_ESSENCE;
    public static DeferredItem<LifeBottleItem> EP_BOTTLE;
    public static DeferredItem<LifeBottleItem> MAGICULE_BOTTLE;
    public static DeferredItem<LifeBottleItem> AURA_BOTTLE;

    /** Skill crop potions keyed by their Kind (resistance..mastery). */
    public static final Map<SkillPotionItem.Kind, DeferredItem<SkillPotionItem>> SKILL_POTIONS =
            new java.util.EnumMap<>(SkillPotionItem.Kind.class);

    public static void register(IEventBus modEventBus) {
        HIHIIROKANE_BOTTLE = ITEMS.register("hihiirokane_bottle",
                () -> new HihiirokaneBottleItem(new Item.Properties(), false));
        HIHIIROKANE_BOTTLE_FILLED = ITEMS.register("hihiirokane_bottle_filled",
                () -> new HihiirokaneBottleItem(new Item.Properties(), true));
        EP_BOTTLE = ITEMS.register("ep_bottle",
                () -> new LifeBottleItem(new Item.Properties(), LifeBottleItem.Type.EP));
        MAGICULE_BOTTLE = ITEMS.register("magicule_bottle",
                () -> new LifeBottleItem(new Item.Properties(), LifeBottleItem.Type.MAGICULE));
        AURA_BOTTLE = ITEMS.register("aura_bottle",
                () -> new LifeBottleItem(new Item.Properties(), LifeBottleItem.Type.AURA));
        MAGICIUM_ESSENCE = ITEMS.register("magicium_essence", () -> new Item(new Item.Properties()));
        ITEMS.register("magicium_farmland", () -> new net.minecraft.world.item.BlockItem(
                ModBlocks.MAGICIUM_FARMLAND.get(), new Item.Properties()));
        ITEMS.register("magicium_growth_accelerator", () -> new net.minecraft.world.item.BlockItem(
                ModBlocks.MAGICIUM_GROWTH_ACCELERATOR.get(), new Item.Properties()));

        for (SkillPotionItem.Kind kind : SkillPotionItem.Kind.values()) {
            SKILL_POTIONS.put(kind, ITEMS.register(kind.configName() + "_potion",
                    () -> new SkillPotionItem(new Item.Properties(), kind)));
        }

        PAXELS.forEach((name, tier) ->
                PAXEL_ITEMS.put(name + "_paxel",
                        ITEMS.register(name + "_paxel", () -> new TensuraPaxelItem(tier, new Item.Properties()))));
        VANILLA_PAXELS.forEach((name, tier) ->
                PAXEL_ITEMS.put(name + "_paxel",
                        ITEMS.register(name + "_paxel", () -> new TensuraPaxelItem(tier, new Item.Properties()))));
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES
                && Config.paxelsEnabled()
                && ModList.get().isLoaded("mysticalagradditions")) {
            PAXEL_ITEMS.values().forEach(event::accept);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(MAGICIUM_ESSENCE);
            event.accept(ModBlocks.MAGICIUM_FARMLAND.get().asItem());
            if (Config.growthAcceleratorEnabled()) {
                event.accept(ModBlocks.MAGICIUM_GROWTH_ACCELERATOR.get().asItem());
            }
            if (Config.hihiirokaneBottleAvailable()) {
                event.accept(HIHIIROKANE_BOTTLE);
                event.accept(HIHIIROKANE_BOTTLE_FILLED);
            }
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            for (LifeBottleItem.Type type : LifeBottleItem.Type.values()) {
                if (Config.lifeBottleEnabled(type)) {
                    event.accept(switch (type) {
                        case EP -> EP_BOTTLE;
                        case MAGICULE -> MAGICULE_BOTTLE;
                        case AURA -> AURA_BOTTLE;
                    });
                }
            }
            SKILL_POTIONS.forEach((kind, item) -> {
                if (Config.potionEnabled(kind)) {
                    event.accept(item);
                }
            });
        }
    }
}
