package com.example.tensuraagriculture;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.battlewill.Battlewill;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.magic.Magic;
import io.github.manasmods.tensura.ability.magic.spiritual.SpiritualMagic;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.block.entity.PrayingPathBlockEntity;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.spirit.ISpiritWielder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Skill crop potions. Category potions grant one random unowned skill of
 * their SkillType; the Spiritual potion contracts a random elemental spirit
 * and the Mastery potion adds a fraction of max mastery to a random unmastered
 * owned skill. All rolls are uniform; balance knobs live in the config.
 */
public class SkillPotionItem extends Item {
    public enum Kind {
        RESISTANCE("resistance", Skill.SkillType.RESISTANCE),
        INTRINSIC("intrinsic", Skill.SkillType.INTRINSIC),
        COMMON("common", Skill.SkillType.COMMON),
        EXTRA("extra", Skill.SkillType.EXTRA),
        UNIQUE("unique", Skill.SkillType.UNIQUE),
        ULTIMATE("ultimate", Skill.SkillType.ULTIMATE),
        MAGIC("magic", null),
        BATTLEWILL("battlewill", null),
        SPIRITUAL("spiritual", null),
        MASTERY("mastery", null);

        private final String configName;
        private final Skill.SkillType skillType;

        Kind(String configName, Skill.SkillType skillType) {
            this.configName = configName;
            this.skillType = skillType;
        }

        public String configName() { return configName; }
        public Skill.SkillType skillType() { return skillType; }
        public boolean isCategory() { return skillType != null; }

        public static Kind byName(String name) {
            for (Kind k : values()) {
                if (k.configName.equals(name)) {
                    return k;
                }
            }
            return null;
        }

        /** All potion kinds that need a configurable catalyst. */
        public static List<String> configNames() {
            List<String> names = new ArrayList<>();
            for (Kind k : values()) {
                names.add(k.configName);
            }
            return names;
        }

        /** Kinds backed by a skill category (used for blacklists). */
        public static List<String> categoryNames() {
            List<String> names = new ArrayList<>();
            for (Kind k : values()) {
                if (k.isCategory()) {
                    names.add(k.configName);
                }
            }
            return names;
        }

        /** Every kind that rolls a skill from the registry (gets a blacklist config). */
        public static List<String> poolNames() {
            List<String> names = new ArrayList<>();
            for (Kind k : values()) {
                if (k != SPIRITUAL && k != MASTERY) {
                    names.add(k.configName);
                }
            }
            return names;
        }

        public static String defaultCatalyst(String configName) {
            return switch (configName) {
                case "common" -> "mysticalagriculture:inferium_essence";
                case "resistance" -> "tensura:monster_leather_b";
                case "intrinsic" -> "tensura:monster_leather_a";
                case "extra" -> "tensura:moonlight";
                case "unique" -> "tensura:zane_blood";
                case "ultimate" -> "tensura:hihiirokane_ingot";
                case "magic" -> "tensura:grimoire";
                case "battlewill" -> "tensura:battlewill_manual";
                case "spiritual" -> "tensura:elemental_essence";
                case "mastery" -> "tensura:high_magisteel_ingot";
                default -> "minecraft:stick";
            };
        }

        /** Skill essence items required per potion, next to one catalyst. */
        public static int defaultEssenceCount(String configName) {
            return switch (configName) {
                case "common" -> 1;
                case "resistance", "intrinsic", "magic", "battlewill" -> 2;
                case "extra", "spiritual", "mastery" -> 3;
                case "unique" -> 4;
                case "ultimate" -> 8;
                default -> 1;
            };
        }
    }

    private final Kind kind;

    public SkillPotionItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind getKind() { return kind; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!Config.potionEnabled(kind)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        boolean consumed = true;
        if (!level.isClientSide && entity instanceof Player player) {
            consumed = apply(player);
        }
        if (consumed && !entity.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        return stack;
    }

    /** Applies the potion effect. Returns false when the potion is refunded (not consumed). */
    private boolean apply(Player player) {
        if (!Config.potionEnabled(kind)) {
            return false;
        }
        return switch (kind) {
            case SPIRITUAL -> applySpirit(player);
            case MASTERY -> applyMastery(player);
            case MAGIC -> applyPool(player, s -> s instanceof Magic m
                    && m.getType() != Magic.MagicType.SPIRITUAL);
            case BATTLEWILL -> applyPool(player, Battlewill.class::isInstance);
            default -> applyPool(player, s -> s instanceof Skill tensuraSkill
                    && tensuraSkill.getType() == kind.skillType());
        };
    }

    // --- Skill potions: one random unowned skill matching the pool filter ---

    private boolean applyPool(Player player, java.util.function.Predicate<ManasSkill> filter) {
        Skills storage = SkillAPI.getSkillsFrom(player);
        // Foreign (non-Tensura-class) skills join the pool they're assigned to in config.
        String poolName = kind.configName();
        java.util.function.Predicate<ManasSkill> effective = s -> filter.test(s)
                || poolName.equals(Config.skillPotionForeignPool(
                        s.getRegistryName().toString()));
        List<ManasSkill> candidates = new ArrayList<>();
        var blacklist = Config.skillPotionBlacklist(poolName);
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
            if (skill.getRegistryName().equals(
                    com.example.tensuraagriculture.skill.UndertowSkill.UNDERTOW_ID)
                    || skill.getRegistryName().equals(
                    com.example.tensuraagriculture.skill.DaVinciSkill.DA_VINCI_ID)
                    || skill.getRegistryName().equals(
                    com.example.tensuraagriculture.skill.ProdigySkill.PRODIGY_ID)
                    || com.example.tensuraagriculture.race.PlantSkills.isPlantSkill(
                    skill.getRegistryName())) {
                continue; // Undertow, Da Vinci, Prodigy and plant race passives are never potion-granted.
            }
            if (effective.test(skill)
                    && storage.getSkill(skill.getRegistryName()).isEmpty()
                    && !blacklist.contains(skill.getRegistryName().toString())) {
                candidates.add(skill);
            }
        }

        if (candidates.isEmpty()) {
            if (Config.skillPotionLevelUpMode()) {
                return levelUpRandomOwned(player, storage, effective);
            }
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.skill_potion.no_skill", kindName()), true);
            return false;
        }

        // Weighted pick without replacement: failed learns are removed and re-rolled.
        List<ManasSkill> pool = new ArrayList<>(candidates);
        while (!pool.isEmpty()) {
            ManasSkill skill = pickWeighted(pool, player.getRandom());
            pool.remove(skill);
            if (storage.learnSkill(skill)) {
                player.displayClientMessage(Component.translatable(
                        "tensuraagriculture.skill_potion.learned", skill.getName()), true);
                return true;
            }
        }
        player.displayClientMessage(Component.translatable(
                "tensuraagriculture.skill_potion.learn_failed"), true);
        return false;
    }

    /** Weighted-random pick from the pool using Config.skillPotionWeight (default 1.0). */
    private static ManasSkill pickWeighted(List<ManasSkill> pool, RandomSource random) {
        double total = 0;
        double[] weights = new double[pool.size()];
        for (int i = 0; i < pool.size(); i++) {
            weights[i] = Math.max(0.0, Config.skillPotionWeight(
                    pool.get(i).getRegistryName().toString()));
            total += weights[i];
        }
        if (total <= 0) {
            return pool.get(random.nextInt(pool.size()));
        }
        double roll = random.nextDouble() * total;
        for (int i = 0; i < pool.size(); i++) {
            roll -= weights[i];
            if (roll < 0) {
                return pool.get(i);
            }
        }
        return pool.get(pool.size() - 1);
    }

    /** duplicate_mode=levelup: grant mastery to a random owned skill in the pool. */
    private boolean levelUpRandomOwned(Player player, Skills storage,
            java.util.function.Predicate<ManasSkill> filter) {
        List<ManasSkillInstance> owned = new ArrayList<>();
        for (ManasSkillInstance inst : storage.getLearnedSkills()) {
            if (filter.test(inst.getSkill())) {
                owned.add(inst);
            }
        }
        if (owned.isEmpty()) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.skill_potion.no_skill", kindName()), true);
            return false;
        }
        ManasSkillInstance inst = owned.get(player.getRandom().nextInt(owned.size()));
        grantMasteryFraction(player, inst);
        player.displayClientMessage(Component.translatable(
                "tensuraagriculture.skill_potion.level_up",
                inst.getSkill().getName()), true);
        return true;
    }

    // --- Spiritual potion: random elemental spirit ---

    private boolean applySpirit(Player player) {
        RandomSource random = player.getRandom();
        // All spirit-capable elementals: the five common elements plus the
        // hero elements (darkness, light). Holy/unidentified have no spirits.
        List<Element> elements = Element.getCommandSuggestElemental();
        if (elements.isEmpty()) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.skill_potion.spirit_failed"), true);
            return false;
        }
        SpiritualMagic.SpiritLevel rolled = rollSpiritRank(random);

        ISpiritWielder spirits = TensuraStorages.getSpiritFrom(player);
        // Prefer elements the player does not have yet; only upgrade spirits
        // once every common element is contracted, so potions never waste a
        // roll on a duplicate while unowned spirits remain.
        List<Element> unowned = new ArrayList<>();
        List<Element> upgradeable = new ArrayList<>();
        for (Element e : elements) {
            SpiritualMagic.SpiritLevel lvl = spirits.getSpiritLevel(e);
            if (lvl == null) {
                unowned.add(e);
            } else if (lvl.ordinal() < SpiritualMagic.SpiritLevel.LORD.ordinal()) {
                upgradeable.add(e);
            }
        }
        List<Element> pool = !unowned.isEmpty() ? unowned : upgradeable;
        if (pool.isEmpty()) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.skill_potion.spirit_all_max"), true);
            return false;
        }
        Element element = pool.get(random.nextInt(pool.size()));
        SpiritualMagic.SpiritLevel current = spirits.getSpiritLevel(element);
        SpiritualMagic.SpiritLevel target;
        if (current == null) {
            target = rolled;
        } else {
            int next = Math.min(current.ordinal() + 1, SpiritualMagic.SpiritLevel.LORD.ordinal());
            target = SpiritualMagic.SpiritLevel.values()[Math.max(next, rolled.ordinal())];
        }

        if (!spirits.setSpiritLevel(element, target)) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.skill_potion.spirit_failed"), true);
            return false;
        }
        spirits.markDirty();
        // Same grants Tensura's spirit ritual performs: unlock the spirit's
        // magic skills up to the new rank, plus the element's manipulation skill.
        PrayingPathBlockEntity.grantSpiritMagic(player, element, target);
        PrayingPathBlockEntity.grantManipulation(player, element);
        player.displayClientMessage(Component.translatable(
                "tensuraagriculture.skill_potion.spirit_gained",
                target.getSpiritName(element)), true);
        return true;
    }

    private SpiritualMagic.SpiritLevel rollSpiritRank(RandomSource random) {
        int lesser = Config.spiritLesserWeight();
        int medium = Config.spiritMediumWeight();
        int greater = Config.spiritGreaterWeight();
        int total = lesser + medium + greater;
        if (total <= 0) {
            return SpiritualMagic.SpiritLevel.LESSER;
        }
        int roll = random.nextInt(total);
        if (roll < lesser) {
            return SpiritualMagic.SpiritLevel.LESSER;
        }
        if (roll < lesser + medium) {
            return SpiritualMagic.SpiritLevel.MEDIUM;
        }
        return SpiritualMagic.SpiritLevel.GREATER;
    }

    // --- Mastery potion: +percent of max mastery on a random unmastered skill ---

    private boolean applyMastery(Player player) {
        Skills storage = SkillAPI.getSkillsFrom(player);
        List<ManasSkillInstance> candidates = new ArrayList<>();
        for (ManasSkillInstance inst : storage.getLearnedSkills()) {
            if (!inst.isMastered(player)) {
                candidates.add(inst);
            }
        }
        if (candidates.isEmpty()) {
            return learnAndMaster(player, storage);
        }
        ManasSkillInstance inst = candidates.get(player.getRandom().nextInt(candidates.size()));
        grantMasteryFraction(player, inst);
        player.displayClientMessage(Component.translatable(
                "tensuraagriculture.skill_potion.mastery_gained",
                inst.getSkill().getName()), true);
        return true;
    }

    /**
     * Fallback when every owned skill is mastered: learn a random unowned,
     * non-blacklisted skill and grant it the mastery fraction, so the potion
     * is never wasted while anything can still level.
     */
    private boolean learnAndMaster(Player player, Skills storage) {
        java.util.Set<String> blacklist = new java.util.HashSet<>();
        for (String pool : Kind.poolNames()) {
            blacklist.addAll(Config.skillPotionBlacklist(pool));
        }
        List<ManasSkill> candidates = new ArrayList<>();
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
            if (skill.getRegistryName().equals(
                    com.example.tensuraagriculture.skill.UndertowSkill.UNDERTOW_ID)
                    || skill.getRegistryName().equals(
                    com.example.tensuraagriculture.skill.DaVinciSkill.DA_VINCI_ID)
                    || skill.getRegistryName().equals(
                    com.example.tensuraagriculture.skill.ProdigySkill.PRODIGY_ID)
                    || com.example.tensuraagriculture.race.PlantSkills.isPlantSkill(
                    skill.getRegistryName())) {
                continue;
            }
            if (storage.getSkill(skill.getRegistryName()).isEmpty()
                    && !blacklist.contains(skill.getRegistryName().toString())) {
                candidates.add(skill);
            }
        }
        if (candidates.isEmpty()) {
            player.displayClientMessage(Component.translatable(
                    "tensuraagriculture.skill_potion.mastery_none"), true);
            return false;
        }
        List<ManasSkill> pool = new ArrayList<>(candidates);
        while (!pool.isEmpty()) {
            ManasSkill skill = pickWeighted(pool, player.getRandom());
            pool.remove(skill);
            if (storage.learnSkill(skill)) {
                storage.getSkill(skill.getRegistryName()).ifPresent(inst -> {
                    grantMasteryFraction(player, inst);
                    player.displayClientMessage(Component.translatable(
                            "tensuraagriculture.skill_potion.mastery_learned",
                            skill.getName()), true);
                });
                return true;
            }
        }
        player.displayClientMessage(Component.translatable(
                "tensuraagriculture.skill_potion.learn_failed"), true);
        return false;
    }

    private void grantMasteryFraction(Player player, ManasSkillInstance inst) {
        double gain = inst.getMaxMastery() * Config.skillPotionMasteryPercent();
        inst.setMastery(Math.min(inst.getMaxMastery(), inst.getMastery() + gain));
        inst.markDirty();
        Skills storage = SkillAPI.getSkillsFrom(player);
        if (storage != null) {
            storage.markDirty();
        }
    }

    private String kindName() {
        return Component.translatable("tensuraagriculture.skill_potion." + kind.configName()).getString();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.translatable(
                "tensuraagriculture.skill_potion." + kind.configName() + ".tooltip")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
