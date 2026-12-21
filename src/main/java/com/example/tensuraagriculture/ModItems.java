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
    // Magicium gear line: prosperity-derived ingot/gemstone feed the paxel,
    // upgrade, storage blocks and (via coal/apple) the rest of the set.
    public static DeferredItem<Item> MAGICIUM_INGOT;
    public static DeferredItem<Item> MAGICIUM_GEMSTONE;
    public static DeferredItem<Item> MAGICIUM_NUGGET;
    public static DeferredItem<BurnTimeItem> MAGICIUM_COAL;
    public static DeferredItem<Item> MAGICIUM_APPLE;
    public static DeferredItem<MagiciumUpgradeItem> MAGICIUM_UPGRADE;
    public static DeferredItem<TensuraPaxelItem> MAGICIUM_PAXEL;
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
        MAGICIUM_INGOT = ITEMS.register("magicium_ingot", () -> new Item(new Item.Properties()));
        MAGICIUM_GEMSTONE = ITEMS.register("magicium_gemstone", () -> new Item(new Item.Properties()));
        MAGICIUM_NUGGET = ITEMS.register("magicium_nugget", () -> new Item(new Item.Properties()));
        // 153,600 ticks = 2x Agradditions' Insanium coal (76,800).
        MAGICIUM_COAL = ITEMS.register("magicium_coal",
                () -> new BurnTimeItem(153_600, new Item.Properties()));
        MAGICIUM_APPLE = ITEMS.register("magicium_apple", () -> new Item(new Item.Properties()
                .food(new net.minecraft.world.food.FoodProperties.Builder()
                        .nutrition(24)
                        .saturationModifier(1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.ABSORPTION, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.REGENERATION, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.DIG_SPEED, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.NIGHT_VISION, 24000), 1.0F)
                        .effect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 24000), 1.0F)
                        .build())));
        MAGICIUM_UPGRADE = ITEMS.register("magicium_upgrade",
                () -> new MagiciumUpgradeItem(new Item.Properties().stacksTo(16)));
        MAGICIUM_PAXEL = ITEMS.register("magicium_paxel",
                () -> new TensuraPaxelItem(MagiciumToolTier.INSTANCE, new Item.Properties()));
        ITEMS.register("magicium_farmland", () -> new net.minecraft.world.item.BlockItem(
                ModBlocks.MAGICIUM_FARMLAND.get(), new Item.Properties()));
        ITEMS.register("magicium_growth_accelerator", () -> new net.minecraft.world.item.BlockItem(
                ModBlocks.MAGICIUM_GROWTH_ACCELERATOR.get(), new Item.Properties()));
        // Coal block burns 9x the single coal, matching Agradditions' blocks.
        ITEMS.register("magicium_coal_block", () -> new BurnTimeBlockItem(
                ModBlocks.MAGICIUM_COAL_BLOCK.get(), 1_382_400, new Item.Properties()));
        ITEMS.register("magicium_ingot_block", () -> new net.minecraft.world.item.BlockItem(
                ModBlocks.MAGICIUM_INGOT_BLOCK.get(), new Item.Properties()));
        ITEMS.register("magicium_gemstone_block", () -> new net.minecraft.world.item.BlockItem(
                ModBlocks.MAGICIUM_GEMSTONE_BLOCK.get(), new Item.Properties()));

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
                && Config.paxelsEnabled()) {
            if (ModList.get().isLoaded("mysticalagradditions")) {
                PAXEL_ITEMS.values().forEach(event::accept);
            }
            if (Config.magiciumGearEnabled()) {
                event.accept(MAGICIUM_PAXEL);
                event.accept(MAGICIUM_UPGRADE);
            }
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS
                && Config.magiciumGearEnabled()) {
            event.accept(MAGICIUM_APPLE);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(MAGICIUM_ESSENCE);
            if (Config.magiciumGearEnabled()) {
                event.accept(MAGICIUM_INGOT);
                event.accept(MAGICIUM_GEMSTONE);
                event.accept(MAGICIUM_NUGGET);
                event.accept(MAGICIUM_COAL);
                event.accept(ModBlocks.MAGICIUM_COAL_BLOCK.get().asItem());
                event.accept(ModBlocks.MAGICIUM_INGOT_BLOCK.get().asItem());
                event.accept(ModBlocks.MAGICIUM_GEMSTONE_BLOCK.get().asItem());
            }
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
