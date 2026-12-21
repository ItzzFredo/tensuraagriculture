package com.example.tensuraagriculture;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.blakebr0.mysticalagriculture.api.IMysticalAgriculturePlugin;
import com.blakebr0.mysticalagriculture.api.MysticalAgriculturePlugin;
import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.api.crop.CropTextures;
import com.blakebr0.mysticalagriculture.api.crop.CropTier;
import com.blakebr0.mysticalagriculture.api.crop.CropType;
import com.blakebr0.mysticalagriculture.api.lib.LazyIngredient;
import com.blakebr0.mysticalagriculture.api.lib.PluginConfig;
import com.blakebr0.mysticalagriculture.api.registry.ICropRegistry;
import com.blakebr0.mysticalagriculture.api.registry.IMobSoulTypeRegistry;
import com.blakebr0.mysticalagriculture.api.soul.MobSoulType;
import com.blakebr0.mysticalagriculture.api.util.MobSoulUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

@MysticalAgriculturePlugin
public class TensuraCrops implements IMysticalAgriculturePlugin {
    private static final String MOD_ID = "tensuraagriculture";

    /**
     * Magicium: our tier above Supremium (value 6). Crops moved here only grow
     * on magicium_farmland; when farming.magicium_strict_farmland is false,
     * Supremium farmland also works so pre-existing plantings keep growing.
     */
    public static final CropTier MAGICIUM = new CropTier(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "magicium"), 7, 0xFFD700,
            net.minecraft.ChatFormatting.GOLD) {
        @Override
        public boolean isEffectiveFarmland(net.minecraft.world.level.block.Block block) {
            if (super.isEffectiveFarmland(block)) {
                return true;
            }
            return !Config.magiciumStrictFarmland() && block == net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                    ResourceLocation.parse("mysticalagriculture:supremium_farmland"));
        }
    };

    static {
        MAGICIUM.setFarmland(() -> ModBlocks.MAGICIUM_FARMLAND.get());
        MAGICIUM.setEssence(() -> ModItems.MAGICIUM_ESSENCE.get());
        MAGICIUM.setDisplayName(net.minecraft.network.chat.Component
                .translatable("cropTier.tensuraagriculture.magicium"));
    }

    /** Crops created during registration, keyed by crop name, so config can adjust them later. */
    private static final Map<String, Crop> REGISTERED = new LinkedHashMap<>();

    /** Common shape of a crop definition, implemented by both record types. */
    public interface CropDefBase {
        String name();
        CropTier tier();
        String material();
    }

    /**
     * One crop definition. The tier, material and enabled state can be
     * overridden by players in the mod's config file.
     */
    public record CropDef(String name, CropTier tier, int color, String material, boolean customTextures)
            implements CropDefBase {}

    // customTextures = true expects these 16x16 PNGs in the mod jar:
    //   assets/tensuraagriculture/textures/block/flower/<name>_flower.png
    //   assets/tensuraagriculture/textures/item/essence/<name>_essence.png
    //   assets/tensuraagriculture/textures/item/seeds/<name>_seeds.png
    // false uses Mystical Agriculture's tinted ingot texture set instead.
    public static final List<CropDef> CROPS = List.of(
            // name, tier, colour, item used to craft the seed (4 needed), custom textures
            // Silver is not here: Mystical Agriculture already has a silver crop.
            // Colour is white because custom textures keep their own colours.
            new CropDef("magic_ore",      CropTier.TWO,   0xFFFFFF, "tensura:magic_ore_shard",       true),
            new CropDef("low_magisteel",  CropTier.THREE, 0xFFFFFF, "tensura:low_magisteel_ingot",   true),
            new CropDef("high_magisteel", CropTier.FOUR,  0xFFFFFF, "tensura:high_magisteel_ingot",  true),
            new CropDef("pure_magisteel", MAGICIUM, 0xFFFFFF, "tensura:pure_magisteel_ingot",  true),
            new CropDef("mithril",        CropTier.FOUR,  0xFFFFFF, "tensura:mithril_ingot",         true),
            new CropDef("orichalcum",     MAGICIUM, 0xFFFFFF, "tensura:orichalcum_ingot",      true),

            new CropDef("adamantite",     MAGICIUM, 0xFFFFFF, "tensura:adamantite_ingot",      true),
            new CropDef("hihiirokane",    MAGICIUM, 0xFFFFFF, "tensura:hihiirokane_ingot",     true),

            // --- Monster-drop / material crops ---
            // Seed materials are substitutes where the real drop is rare; all
            // can be overridden in the config.
            new CropDef("slime_core",             CropTier.THREE, 0xFFFFFF, "tensura:slime_core",                     true),
            new CropDef("low_magic_crystal",      CropTier.TWO,   0xFFFFFF, "tensura:low_quality_magic_crystal",              true),
            new CropDef("medium_magic_crystal",   CropTier.THREE, 0xFFFFFF, "tensura:medium_quality_magic_crystal",    true),
            new CropDef("high_magic_crystal",     CropTier.FOUR,  0xFFFFFF, "tensura:high_quality_magic_crystal", true),
            new CropDef("earth_elemental",        CropTier.THREE, 0xFFFFFF, "tensura:earth_elemental_shard",                   true),
            new CropDef("fire_elemental",         CropTier.THREE, 0xFFFFFF, "tensura:fire_elemental_shard",                  true),
            new CropDef("water_elemental",        CropTier.THREE, 0xFFFFFF, "tensura:water_elemental_shard",            true),
            new CropDef("wind_elemental",         CropTier.THREE, 0xFFFFFF, "tensura:wind_elemental_shard",                     true),
            new CropDef("space_elemental",        CropTier.FOUR,  0xFFFFFF, "tensura:space_elemental_shard",                true),

            // --- Shared monster-drop materials (not tied to one mob) ---
            // Material may be a single item ("tensura:spider_fang") or an
            // item tag ("#tensuraagriculture:carapaces") for merged crops.
            // Seed infusion recipes are generated by Mystical Agriculture.
            new CropDef("monster_leather_d",      CropTier.ONE,   0xFFFFFF, "tensura:monster_leather_d",        true),
            new CropDef("monster_leather_c",      CropTier.TWO,   0xFFFFFF, "tensura:monster_leather_c",        true),
            new CropDef("monster_leather_b",      CropTier.THREE, 0xFFFFFF, "tensura:monster_leather_b",        true),
            new CropDef("monster_leather_a",      CropTier.FOUR,  0xFFFFFF, "tensura:monster_leather_a",        true),
            new CropDef("monster_leather_special_a", MAGICIUM, 0xFFFFFF, "tensura:monster_leather_special_a", true),
            new CropDef("beast_horn",             CropTier.TWO,   0xFFFFFF, "tensura:beast_horn",               true),
            new CropDef("copper_shell",           CropTier.TWO,   0xFFFFFF, "tensura:copper_shell",             true),
            new CropDef("marionette_heart",       CropTier.FOUR,  0xFFFFFF, "tensura:marionette_heart",         true),
            new CropDef("dragon_knuckle",         CropTier.FOUR,  0xFFFFFF, "tensura:dragon_knuckle",           true),
            new CropDef("elemental_essence",      CropTier.FOUR,  0xFFFFFF, "tensura:elemental_essence",        true),
            new CropDef("zane_blood",             CropTier.FIVE,  0xFFFFFF, "tensura:zane_blood",               true),
            new CropDef("magic_stone",            CropTier.THREE, 0xFFFFFF, "tensura:magic_stone",              true),
            new CropDef("hipokute_grass",         CropTier.ONE,   0xFFFFFF, "tensura:hipokute_grass",           true),
            new CropDef("bronze_coin",            CropTier.ONE,   0xFFFFFF, "tensura:bronze_coin",              true),
            new CropDef("silver_coin",            CropTier.TWO,   0xFFFFFF, "tensura:silver_coin",              true),
            new CropDef("gold_coin",              CropTier.THREE, 0xFFFFFF, "tensura:gold_coin",                true),
            new CropDef("stellar_gold_coin",      CropTier.FIVE,  0xFFFFFF, "tensura:stellar_gold_coin",        true),

            // Life Seeds: seeds are crafted from filled Hihi'Irokane bottles.
            // Its essence crafts the EP/Magicule/Aura bottles.
            new CropDef("life",                   MAGICIUM, 0xFFFFFF, "tensuraagriculture:hihiirokane_bottle_filled", true),

            // Skill Seeds: seeds are crafted from magic tomes; its essence
            // brews the skill potion line.
            new CropDef("skill",                  MAGICIUM, 0xFFFFFF, "tensura:magic_tome",        true)
    );

    /** Crops whose config "enabled" flag defaults to false for new installs. Empty = all crops opt-out. */
    public static final java.util.Set<String> DEFAULT_DISABLED = java.util.Set.of();

    /**
     * One mob crop: seeds are crafted from a Soul Jar of the mob plus the
     * tier essence. material = "soul:" + entity ids joined by '+'.
     * souls = soul-jar fill per jar (a seed needs 4 full jars); soulColor tints the jar icon.
     */
    public record MobCropDef(String name, CropTier tier, int color, String material,
            double souls, int soulColor, boolean customTextures) implements CropDefBase {}

    // One crop per mob (or mob family sharing identical drops). Secondary
    // drops are covered by alternate essence recipes, not extra crops.
    public static final List<MobCropDef> MOB_CROPS = List.of(
            new MobCropDef("giant_ant",       CropTier.TWO,   0xFFFFFF, "soul:tensura:giant_ant", 8, 0x8B4513, true),
            new MobCropDef("insectar",        CropTier.TWO,   0xFFFFFF, "soul:tensura:army_wasp", 8, 0xDAA520, true),
            new MobCropDef("black_spider",    CropTier.TWO,   0xFFFFFF, "soul:tensura:black_spider", 8, 0x2F2F2F, true),
            new MobCropDef("evil_centipede",  CropTier.TWO,   0xFFFFFF, "soul:tensura:evil_centipede", 8, 0x6B8E23, true),
            new MobCropDef("giant_bat",       CropTier.TWO,   0xFFFFFF, "soul:tensura:giant_bat", 8, 0x555555, true),
            new MobCropDef("tempest_serpent", CropTier.TWO,   0xFFFFFF, "soul:tensura:tempest_serpent", 8, 0x1E90FF, true),

            new MobCropDef("knight_spider",   CropTier.THREE, 0xFFFFFF, "soul:tensura:knight_spider", 12, 0x4A4A4A, true),
            new MobCropDef("unicorn",         CropTier.THREE, 0xFFFFFF, "soul:tensura:unicorn", 16, 0xFFFFFF, true),
            new MobCropDef("hell_moth",       CropTier.THREE, 0xFFFFFF, "soul:tensura:hell_moth+tensura:hell_caterpillar", 16, 0xFF4500, true),
            new MobCropDef("armorsaurus",     CropTier.THREE, 0xFFFFFF, "soul:tensura:armorsaurus", 12, 0x8B7355, true),
            new MobCropDef("blade_tiger",     CropTier.THREE, 0xFFFFFF, "soul:tensura:blade_tiger", 12, 0xFF8C00, true),
            new MobCropDef("sissie",          CropTier.THREE, 0xFFFFFF, "soul:tensura:sissie", 16, 0x4682B4, true),
            new MobCropDef("spear_toro",      CropTier.THREE, 0xFFFFFF, "soul:tensura:spear_toro", 16, 0xCD853F, true),
            new MobCropDef("one_eyed_owl",    CropTier.THREE, 0xFFFFFF, "soul:tensura:one_eyed_owl", 12, 0x9370DB, true),
            new MobCropDef("dragon_peacock",  CropTier.THREE, 0xFFFFFF, "soul:tensura:dragon_peacock", 12, 0x228B22, true),
            new MobCropDef("cattledeer",      CropTier.TWO,   0xFFFFFF, "soul:tensura:cattledeer",                8, 0xDEB887, true),
            new MobCropDef("megalodon",        CropTier.FOUR,  0xFFFFFF, "soul:tensura:megalodon",                  20, 0x4682B4, true),

            new MobCropDef("lizardman",       CropTier.FOUR,  0xFFFFFF, "soul:tensura:lizardman",                         16, 0x556B2F, true),

            new MobCropDef("pegacorn",        CropTier.FOUR,  0xFFFFFF, "soul:tensura:pegacorn",                          12, 0xFFD700, true),
            new MobCropDef("basilisk",        CropTier.FOUR,  0xFFFFFF, "soul:tensura:basilisk",                          24, 0x228B22, true),
            new MobCropDef("charybdis",       MAGICIUM, 0xFFFFFF, "soul:tensura:charybdis",                         1, 0x20B2AA, true),
            new MobCropDef("orc",             CropTier.FOUR,  0xFFFFFF, "soul:tensura:orc+tensura:orc_disaster+tensura:orc_lord", 20, 0x228B22, true),

            new MobCropDef("daemon",          MAGICIUM, 0xFFFFFF, "soul:tensura:lesser_daemon+tensura:greater_daemon+tensura:arch_daemon", 40, 0x800080, true),

            // Hero gear crops: seeds are soul jars of the hero themselves.
            // Essences craft their signature weapons/armor (see recipes).
            new MobCropDef("moonlight",       CropTier.FIVE,  0xFFFFFF, "soul:tensura:hinata_sakaguchi",      1, 0xFFFFE0, true),
            new MobCropDef("ruhk",            CropTier.FIVE,  0xFFFFFF, "soul:tensura:gazel_dwargo",          1, 0x8B4513, true)
    );

    /**
     * Boss-mod crops: registered only while their source mod is installed.
     * Crop name -> required mod id. Single-entity soul specs, so the
     * entity namespace doubles as the mod id.
     */
    public static final List<MobCropDef> OPTIONAL_MOB_CROPS = List.of(
            new MobCropDef("carrion",            MAGICIUM, 0xFFFFFF, "soul:tensura_neb:carrion",              1, 0xDAA520, true),
            new MobCropDef("luminous_valentine", MAGICIUM, 0xFFFFFF, "soul:tensura_neb:luminous_valentine",   1, 0xFF69B4, true),
            new MobCropDef("rimuru_tempest",     MAGICIUM, 0xFFFFFF, "soul:tensura_neb:rimuru_ogre_fight",   1, 0x87CEEB, true)
    );

    /** Crop name -> mod id that must be loaded for the crop to exist. */
    private static final Map<String, String> OPTIONAL_CROP_MODS = Map.of(
            "carrion", "tensura_neb",
            "luminous_valentine", "tensura_neb",
            "rimuru_tempest", "tensura_neb");

    /** Mob crops whose source mod is currently loaded. */
    public static List<MobCropDef> activeMobCrops() {
        List<MobCropDef> all = new java.util.ArrayList<>(MOB_CROPS);
        for (MobCropDef def : OPTIONAL_MOB_CROPS) {
            String mod = OPTIONAL_CROP_MODS.get(def.name());
            if (mod != null
                    && net.neoforged.fml.ModList.get().isLoaded(mod)) {
                all.add(def);
            }
        }
        return all;
    }

    /** Every crop definition (resource + mob) for config generation. */
    public static List<CropDefBase> allDefs() {
        List<CropDefBase> all = new java.util.ArrayList<>(CROPS);
        all.addAll(activeMobCrops());
        return all;
    }

    /** Soul types created for mob crops, keyed by crop name. */
    private static final Map<String, MobSoulType> SOUL_TYPES = new java.util.HashMap<>();

    /**
     * Returns (creating if needed) the MobSoulType for a "soul:" material
     * spec. Entity ids are joined with '+'; the first entity supplies the
     * display-name lang key.
     */
    private static MobSoulType mobSoulType(String key, String material,
            double souls, int soulColor) {
        return SOUL_TYPES.computeIfAbsent(key + "|" + material, k -> {
            String spec = material.substring("soul:".length());
            java.util.Set<ResourceLocation> entityIds = new java.util.LinkedHashSet<>();
            for (String part : spec.split("\\+")) {
                entityIds.add(ResourceLocation.parse(part));
            }
            // Display name resolves as mobSoulType.<modid>.mob_soul.<crop>,
            // lang entries live in our lang file.
            String nameKey = "mob_soul." + key;
            return new MobSoulType(
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "soul_" + key),
                    entityIds, nameKey, souls, soulColor);
        });
    }

    /** Builds the seed ingredient for any material spec (item, #tag, or soul:). */
    public static LazyIngredient ingredientFor(String cropName, String material,
            double souls, int soulColor) {
        if (material != null && material.startsWith("soul:")) {
            MobSoulType type = mobSoulType(cropName, material, souls, soulColor);
            return LazyIngredient.item("mysticalagriculture:soul_jar",
                    MobSoulUtils.makeComponentMap(type));
        }
        return materialIngredient(material);
    }

    /** Souls/color defaults when a mob crop's material is overridden in config. */
    static MobCropDef mobDef(String name) {
        for (MobCropDef def : MOB_CROPS) {
            if (def.name().equals(name)) {
                return def;
            }
        }
        for (MobCropDef def : OPTIONAL_MOB_CROPS) {
            if (def.name().equals(name)) {
                return def;
            }
        }
        return null;
    }

    /**
     * Builds the seed-recipe ingredient for a material string. A leading '#'
     * marks an item tag (e.g. "#tensuraagriculture:carapaces"), anything else
     * is treated as a single item id.
     */
    public static LazyIngredient materialIngredient(String material) {
        if (material != null && material.startsWith("#")) {
            return LazyIngredient.tag(material.substring(1));
        }
        return LazyIngredient.item(material);
    }

    @Override
    public void configure(PluginConfig config) {
        config.setModId(MOD_ID);
    }

    @Override
    public void onRegisterCrops(ICropRegistry registry) {
        registry.registerTier(MAGICIUM);
        for (CropDef def : CROPS) {
            registerCrop(registry, def.name(), def.tier(), CropType.RESOURCE,
                    textures(id(def.name()), def.customTextures()), def.color(),
                    materialIngredient(def.material()));
        }
        for (MobCropDef def : activeMobCrops()) {
            MobCropDef m = def;
            registerCrop(registry, m.name(), m.tier(), CropType.MOB,
                    textures(id(m.name()), m.customTextures()), m.color(),
                    ingredientFor(m.name(), m.material(), m.souls(), m.soulColor()));
        }
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
    }

    private static void registerCrop(ICropRegistry registry, String name, CropTier tier,
            CropType type, CropTextures textures, int color, LazyIngredient material) {
        Crop crop = new Crop(id(name), tier, type, textures, color, material);
        REGISTERED.put(name, crop);
        registry.register(crop);
    }

    @Override
    public void onRegisterMobSoulTypes(IMobSoulTypeRegistry registry) {
        for (MobCropDef def : activeMobCrops()) {
            registry.register(mobSoulType(def.name(), def.material(),
                    def.souls(), def.soulColor()));
        }
    }

    /**
     * Applies the player's config overrides to the registered crops.
     * Called when the config loads and whenever it is reloaded.
     * Runs after registration, so it mutates the Crop objects directly.
     */
    public static void applyConfig() {
        for (CropDefBase def : allDefs()) {
            Crop crop = REGISTERED.get(def.name());
            Config.CropSettings settings = Config.crops.get(def.name());
            if (crop == null || settings == null) {
                continue;
            }

            crop.setEnabled(settings.enabled().get());

            String tierName = settings.tier().get();
            CropTier parsed = parseTier(tierName);
            if (parsed != null) {
                crop.setTier(parsed);
            } else if (tierName != null && !tierName.isBlank()) {
                TensuraAgriculture.LOGGER.warn("Invalid tier '{}' for crop '{}', using default", tierName, def.name());
            }

            String material = settings.material().get();
            MobCropDef mob = material != null && material.startsWith("soul:") ? mobDef(def.name()) : null;
            ModConfigSpec.DoubleValue soulsSetting = Config.mobCropSouls.get(def.name());
            double souls = soulsSetting != null ? soulsSetting.get()
                    : (mob != null ? mob.souls() : 15);
            if (mob != null) {
                // The jar-fill requirement must be updated before the seed
                // ingredient is rebuilt, since it embeds souls == requirement.
                mobSoulType(def.name(), material, souls, mob.soulColor())
                        .setSoulRequirement(souls);
            }
            crop.setCraftingMaterial(ingredientFor(def.name(), material,
                    souls, mob != null ? mob.soulColor() : 0xFFFFFF));
        }
    }

    private static CropTextures textures(ResourceLocation id, boolean custom) {
        if (!custom) {
            return CropTextures.INGOT_CROP_TEXTURES;
        }
        CropTextures textures = new CropTextures();
        textures.init(id);
        return textures;
    }

    private static CropTier parseTier(String name) {
        if (name == null) {
            return null;
        }
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "elemental" -> CropTier.ELEMENTAL;
            case "1", "one", "inferium" -> CropTier.ONE;
            case "2", "two", "prudentium" -> CropTier.TWO;
            case "3", "three", "tertium" -> CropTier.THREE;
            case "4", "four", "imperium" -> CropTier.FOUR;
            case "5", "five", "supremium" -> CropTier.FIVE;
            case "7", "seven", "magicium" -> MAGICIUM;
            default -> null;
        };
    }
}
