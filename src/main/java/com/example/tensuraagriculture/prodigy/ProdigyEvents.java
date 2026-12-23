package com.example.tensuraagriculture.prodigy;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.blakebr0.mysticalagriculture.block.MysticalCropBlock;
import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;
import com.example.tensuraagriculture.TensuraPaxelItem;
import com.example.tensuraagriculture.network.OreSenseNetwork;
import com.example.tensuraagriculture.ore.OreSenseData;
import com.example.tensuraagriculture.skill.ProdigySkill;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.skill.resist.ResistSkill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server-side Prodigy hooks. Hard Lessons: repeated hits of the same
 * damage type teach the matching Tensura resistance skill directly,
 * bypassing its normal acquisition requirements. Learn from Defeat data
 * (last killer) is recorded here for the Survivor node.
 */
public final class ProdigyEvents {
    private ProdigyEvents() {}

    public static boolean hasProdigy(ServerPlayer player) {
        if (!Config.prodigyEnabled()) {
            return false;
        }
        return SkillAPI.getSkillsFrom(player).getSkill(ProdigySkill.PRODIGY_ID)
                .map(ManasSkillInstance::isToggled)
                .orElse(false);
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        // Tactician: being hit counts as combat for the mentor aura.
        ProdigyData.markCombat(player, player.level().getGameTime());
        DamageSource source = event.getSource();
        if (source == null || player.isInvulnerableTo(source)) {
            return;
        }

        // --- Survivor node defenses (before Hard Lessons counting) ---
        // Avoidance: flat dodge chance.
        double dodge = ProdigyEffects.sumParam(player, "dodge", "percent");
        if (dodge > 0 && player.getRandom().nextDouble() < dodge / 100.0) {
            event.setCanceled(true);
            return;
        }
        // Tenacious / low-HP damage reduction.
        double takenMult = ProdigyEffects.incomingDamageMultiplier(player);
        // Learn from Defeat: less damage from the recorded killer type.
        String killerType = ProdigyData.lastKillerType(player);
        if (!killerType.isEmpty()
                && killerType.equals(ProdigyData.damageKey(source))
                && player.level().getGameTime() - ProdigyData.lastKillerTime(player) < 12000) {
            double lfd = ProdigyEffects.sumParam(player, "learn_from_defeat", "damage_reduction");
            double lfdMult = ProdigyEffects.sumParam(player, "capstone_survivor", "lfd_mult");
            if (lfdMult > 0) {
                lfd *= lfdMult;
            }
            if (lfd > 0) {
                takenMult *= 1.0 - Math.min(0.9, lfd / 100.0);
            }
        }
        // Second Nature: mastered resistances can fully nullify a hit.
        // Thick Skin (+ Symbiosis share): resisted hits take extra
        // % reduction — the ResistSkill multiplier itself is a global
        // config constant, so effectiveness is applied here instead.
        double nullPct = ProdigyEffects.nullificationChancePercent(player);
        double effPct = ProdigyEffects.resistanceEffectivenessPercent(player)
                + MentorAuras.sharedEffectivenessPercent(player);
        boolean resisted = (nullPct > 0 || effPct > 0)
                && ProdigyEffects.isResistedByMastered(player, source);
        if (resisted && nullPct > 0
                && player.getRandom().nextDouble() < nullPct / 100.0) {
            event.setAmount(0.0f);
        } else if (resisted && effPct > 0) {
            takenMult *= 1.0 - Math.min(0.9, effPct / 100.0);
        }
        if (takenMult < 1.0) {
            event.setAmount((float) (event.getAmount() * takenMult));
        }
        // Survivor XP: damage taken.
        if (event.getAmount() > 0) {
            ProdigyXp.addXp(player, ProdigyXp.Source.SURVIVOR, ProdigyXp.DAMAGE_TAKEN);
        }

        String key = ProdigyData.damageKey(source);
        // At most one counted hit per configured interval, across all
        // damage types, so burst damage can't fast-forward the lesson.
        long now = player.level().getGameTime();
        if (now - ProdigyData.lastHardLessonHit(player)
                < Config.prodigyHardLessonIntervalTicks()) {
            return;
        }
        ProdigyData.markHardLessonHit(player, now);
        int hits = ProdigyData.addHardLessonHit(player, key);
        if (hits < Config.prodigyHardLessonHits()) {
            return;
        }
        learnResistanceForDamage(player, source);
    }

    /**
     * Second Wind: survive a would-be fatal hit at 1 HP. Runs on
     * LivingDamageEvent.Pre so the check uses post-armor/post-mitigation
     * damage — hits armor would have survived no longer burn the cooldown.
     */
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        // Near-death Survivor XP: post-mitigation damage only — hits a
        // shield (or armor) fully blocked have newDamage == 0 and must
        // not count.
        if (event.getNewDamage() > 0
                && player.getHealth() / player.getMaxHealth() < 0.1) {
            ProdigyXp.addXp(player, ProdigyXp.Source.SURVIVOR, ProdigyXp.NEAR_DEATH);
        }
        if (!Config.prodigySecondWindEnabled()
                || !ProdigyEffects.hasNode(player, "survivor_second_wind")
                || player.level().getGameTime() < ProdigyData.secondWindReadyAt(player)) {
            return;
        }
        float newDamage = event.getNewDamage();
        if (newDamage <= 0 || player.getHealth() - newDamage > 1.0f) {
            return;
        }
        event.setNewDamage(Math.max(0f, player.getHealth() - 1.0f));
        ProdigyData.markSecondWindUsed(player,
                player.level().getGameTime() + Config.prodigySecondWindCooldownTicks());
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.prodigy_tree.second_wind"));
    }

    /**
     * Teaches the resistance skill matching this damage source, if one
     * exists and hasn't been taught yet (Hard Lessons bookkeeping is
     * shared, so Prodigy and Da Vinci's Adaptive Intellect never
     * double-teach the same skill).
     *
     * @return true if a resistance skill was learned from this hit.
     */
    public static boolean learnResistanceForDamage(ServerPlayer player, DamageSource source) {
        ManasSkill match = findMatchingResistance(player, source);
        if (match == null) {
            return false;
        }
        String skillId = match.getRegistryName().toString();
        if (ProdigyData.isHardLessonLearned(player, skillId)) {
            return false;
        }
        Skills storage = SkillAPI.getSkillsFrom(player);
        if (storage.getSkill(match.getRegistryName()).isPresent()
                || !storage.learnSkill(match)) {
            return false;
        }
        ProdigyData.markHardLessonLearned(player, skillId);
        // Head start on the skill's learn progress so the lesson isn't
        // just a name in the menu.
        storage.getSkill(match.getRegistryName()).ifPresent(inst -> {
            if (match instanceof TensuraSkill tensura
                    && inst.getMastery() < 0) {
                double req = tensura.getLearningPointRequirement(inst, player, 0);
                if (req > 0) {
                    tensura.addLearnPoint(inst, player, 0, req * 0.25);
                }
            }
        });
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.skill.prodigy.hard_lesson.learned", match.getName()));
        return true;
    }

    /** First unmastered-or-unowned resistance skill that resists this damage. */
    private static ManasSkill findMatchingResistance(ServerPlayer player, DamageSource source) {
        Skills storage = SkillAPI.getSkillsFrom(player);
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
            if (!(skill instanceof ResistSkill resist)
                    || resist.getResistType() != ResistSkill.ResistType.RESISTANCE) {
                continue;
            }
            String id = skill.getRegistryName().toString();
            if (ProdigyData.isHardLessonLearned(player, id)) {
                continue;
            }
            ManasSkillInstance instance = storage.getSkill(skill.getRegistryName())
                    .orElseGet(skill::createDefaultInstance);
            try {
                if (resist.isDamageResisted(player, source, instance)) {
                    return skill;
                }
            } catch (RuntimeException ignored) {
                // Some resist skills may need a fully-owned instance; skip them.
            }
        }
        return null;
    }

    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer player && hasProdigy(player)) {
            DamageSource source = event.getSource();
            if (source != null) {
                ProdigyData.recordKiller(player, ProdigyData.damageKey(source));
            }
        }
        // Mentor: Iron Legion revive — cancel death once, revive at HP%.
        if (!(victim instanceof Player)) {
            double reviveHp = MentorAuras.legionReviveHp(victim);
            if (reviveHp > 0) {
                event.setCanceled(true);
                victim.setHealth((float) (victim.getMaxHealth() * reviveHp / 100.0));
            }
        }
        // Warrior XP: player kill credit. Any non-player living victim counts
        // (Tensura mobs are all Mob subclasses, but bosses/parts may differ).
        if (!(victim instanceof Player)) {
            ServerPlayer killer = resolveKiller(event.getSource());
            if (killer != null && hasProdigy(killer)) {
                String mobId = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(victim.getType()).toString();
                boolean first = !ProdigyData.isMobSeen(killer, mobId);
                ProdigyData.markMobSeen(killer, mobId);
                ProdigyXp.addXp(killer, ProdigyXp.Source.WARRIOR,
                        first ? ProdigyXp.FIRST_KILL : ProdigyXp.KILL);
            }
            // Mentor XP: a nearby ally/subordinate got the kill.
            LivingEntity actor = event.getSource().getEntity() instanceof LivingEntity le
                    ? le : event.getSource().getDirectEntity() instanceof LivingEntity le2 ? le2 : null;
            if (actor != null && actor != victim) {
                creditMentorNearby(actor, ProdigyXp.ALLY_EVENT);
            }
        }
    }

    /** Resolves the responsible player for a killing damage source. */
    private static ServerPlayer resolveKiller(DamageSource source) {
        if (source == null) {
            return null;
        }
        net.minecraft.world.entity.Entity e = source.getEntity();
        if (e == null) {
            e = source.getDirectEntity();
        }
        // Projectile/skill sources: walk to the owner.
        if (e instanceof net.minecraft.world.entity.projectile.Projectile proj
                && proj.getOwner() != null) {
            e = proj.getOwner();
        }
        return e instanceof ServerPlayer sp ? sp : null;
    }

    /**
     * LivingIncomingDamageEvent for ANY victim: Mentor Iron Legion
     * damage reduction when the victim is a mentor's ally/subordinate.
     */
    public static void onAllyIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim == null || source == null || victim.isInvulnerableTo(source)) {
            return;
        }
        double reduction = MentorAuras.allyDefenseReduction(victim);
        if (reduction > 0) {
            event.setAmount((float) (event.getAmount()
                    * (1.0 - Math.min(90.0, reduction) / 100.0)));
        }
    }

    /**
     * LivingIncomingDamageEvent on the VICTIM side: when a prodigy
     * player deals damage, apply Warrior outgoing bonuses — scoped
     * damage %, Bloodlust, Berserker, Executioner, Battle Momentum,
     * Spell Weave charges, Duelist crit.
     */
    public static void onPlayerDealDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim == null || source == null) {
            return;
        }
        net.minecraft.world.entity.Entity attackerEntity = source.getEntity();
        if (attackerEntity instanceof net.minecraft.world.entity.projectile.Projectile proj
                && proj.getOwner() != null) {
            attackerEntity = proj.getOwner();
        }
        if (!(attackerEntity instanceof ServerPlayer player) || !hasProdigy(player)
                || victim == player) {
            return;
        }
        // Tactician: dealing damage counts as combat for the mentor aura.
        ProdigyData.markCombat(player, player.level().getGameTime());

        boolean magic = TensuraDamageHelper.isTensuraMagic(source);
        boolean melee = !magic && TensuraDamageHelper.isPhysicalAttack(source);
        if (!magic && !melee) {
            return;
        }

        double mult = ProdigyEffects.outgoingDamageMultiplier(player, victim, magic);

        if (melee) {
            // Battle Momentum: stack count feeds the bonus.
            int stacks = ProdigyEffects.recordCombatHit(player);
            if (stacks > 0) {
                mult += stacks * ProdigyEffects.sumParam(player, "hit_stacks", "percent") / 100.0;
            }
            // Spell Weave: consume a charge for the empowered hit.
            mult += ProdigyEffects.weaveDamagePercent(player) / 100.0;
            // Duelist crit: roll for a damage spike.
            double crit = ProdigyEffects.critChancePercent(player);
            if (crit > 0 && player.getRandom().nextDouble() < crit / 100.0) {
                mult += 0.5;
            }
            // Bloodlust scales with missing HP (melee line).
            mult += ProdigyEffects.missingHpDamagePercent(player) / 100.0;
        }

        // Berserker + Executioner apply to all outgoing damage.
        mult += ProdigyEffects.berserkerDamagePercent(player) / 100.0;
        mult += ProdigyEffects.executePercent(player, victim) / 100.0;

        if (mult > 1.0) {
            event.setAmount((float) (event.getAmount() * mult));
        }

        // Dealing Tensura magic damage arms Spell Weave for the next attack.
        if (magic) {
            ProdigyEffects.triggerWeave(player);
        }
    }

    /** LivingDamageEvent.Post: reflect damage (Unbreakable) etc. */
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        // Unbreakable capstone: reflect 10% of damage taken. Reflect onto
        // the entity that actually dealt this damage — fall/fire hits must
        // not retroactively hit an earlier attacker.
        double reflect = ProdigyEffects.sumParam(player, "capstone_survivor", "reflect");
        if (reflect > 0 && event.getNewDamage() > 0) {
            net.minecraft.world.entity.Entity attacker = event.getSource().getEntity();
            if (attacker instanceof LivingEntity living && living.isAlive()) {
                living.hurt(player.damageSources().generic(),
                        (float) (event.getNewDamage() * reflect / 100.0));
            }
        }
    }

    /** Artisan XP on block breaks; crops pay the harvest rate. */
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        BlockState state = event.getState();
        boolean crop = state.getBlock() instanceof CropBlock;
        ProdigyXp.addXp(player, ProdigyXp.Source.ARTISAN,
                crop ? ProdigyXp.CROP_HARVEST : ProdigyXp.BLOCK_BREAK);

        if (player.isCreative()) {
            return; // no bonus drops or vein mining in creative
        }

        // Muscle Memory: record the action, then scale artisan magnitudes.
        ProdigyEffects.recordArtisanAction(player, crop ? "harvest" : "mine");
        if (ProdigyEffects.sumParam(player, "mining_speed", "percent") > 0) {
            com.example.tensuraagriculture.network.ProdigyNetwork
                    .sendMiningSpeedMult(player);
        }
        double stackMult = ProdigyEffects.artisanStackMult(player);

        // Dexterous: +% harvest yield on mature crops.
        if (crop && ((CropBlock) state.getBlock()).isMaxAge(state)) {
            bonusDrop(player, event,
                    ProdigyEffects.sumParam(player, "harvest_yield", "percent") * stackMult);
        }
        // Salvager: % chance of one extra normal drop on any break.
        bonusDrop(player, event,
                ProdigyEffects.sumParam(player, "extra_drop", "percent") * stackMult);

        // Fortune's Touch / Master Hand: bonus drops on our crops or
        // whenever a Tensura paxel is doing the mining.
        int fortune = ProdigyEffects.fortuneLevels(player);
        if (fortune > 0 && (isOurCrop(state)
                || player.getMainHandItem().getItem() instanceof TensuraPaxelItem)) {
            for (int i = 0; i < fortune; i++) {
                bonusDrop(player, event, 10.0 * stackMult);
            }
        }

        tryVeinMine(player, event);
        tryProspectorPulse(player);
    }

    /**
     * Strong Arm: +% block breaking speed. The client drives break
     * progress, so the multiplier is computed server-side, synced via
     * ProdigyNetwork, and applied on both sides.
     */
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        double mult;
        if (player instanceof ServerPlayer sp && hasProdigy(sp)) {
            mult = ProdigyEffects.miningSpeedMult(sp);
        } else if (player.level().isClientSide) {
            mult = com.example.tensuraagriculture.client.ProdigyClientState
                    .miningSpeedMult();
        } else {
            return;
        }
        if (mult <= 1.0) {
            return;
        }
        event.setNewSpeed(event.getNewSpeed() * (float) mult);
    }

    /** Tinkerer: our paxels cost less XP levels and material to repair. */
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !hasProdigy(player)) {
            return;
        }
        if (!(event.getLeft().getItem() instanceof TensuraPaxelItem)
                || event.getRight().isEmpty()) {
            return;
        }
        double pct = ProdigyEffects.sumParam(player, "tool_durability", "repair");
        if (pct <= 0) {
            return;
        }
        // NeoForge only honours cost changes when the event also supplies
        // an output (otherwise vanilla recomputes everything and the
        // discount is dropped). Replicate vanilla's createResult for the
        // paxel case, then apply the discount to the real numbers.
        AnvilComputation c = computeAnvilResult(player, event.getLeft(),
                event.getRight(), event.getName());
        if (c.output().isEmpty()) {
            return; // invalid combo — let vanilla produce its empty result
        }
        double keep = 1.0 - Math.min(95.0, pct) / 100.0;
        int materialCost = c.materialCost() > 0
                ? Math.max(1, (int) Math.ceil(c.materialCost() * keep)) : 0;
        long cost = Math.max(1L, (long) Math.ceil(c.cost() * keep));
        if (cost >= 40 && !player.getAbilities().instabuild) {
            return; // still too expensive — let vanilla decide
        }
        event.setOutput(c.output());
        event.setMaterialCost(materialCost);
        event.setCost(cost);
    }

    private record AnvilComputation(ItemStack output, int materialCost, long cost) {}

    /**
     * Mirrors {@link net.minecraft.world.inventory.AnvilMenu#createResult()}
     * for a paxel in the left slot. Returns the vanilla result, material
     * cost and XP cost so the caller can discount them.
     */
    private static AnvilComputation computeAnvilResult(Player player, ItemStack itemstack,
            ItemStack itemstack2, String itemName) {
        ItemStack empty = ItemStack.EMPTY;
        if (!EnchantmentHelper.canStoreEnchantments(itemstack)) {
            return new AnvilComputation(empty, 0, 0);
        }
        ItemStack itemstack1 = itemstack.copy();
        ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(
                EnchantmentHelper.getEnchantmentsForCrafting(itemstack1));
        long priorWork = (long) itemstack.getOrDefault(DataComponents.REPAIR_COST, 0)
                + (long) itemstack2.getOrDefault(DataComponents.REPAIR_COST, 0);
        int materialCost = 0;
        int addedCost = 0;
        boolean rightIsBook = false;
        if (!itemstack2.isEmpty()) {
            rightIsBook = itemstack2.has(DataComponents.STORED_ENCHANTMENTS);
            if (itemstack1.isDamageableItem()
                    && itemstack1.getItem().isValidRepairItem(itemstack, itemstack2)) {
                int repair = Math.min(itemstack1.getDamageValue(),
                        itemstack1.getMaxDamage() / 4);
                if (repair <= 0) {
                    return new AnvilComputation(empty, 0, 0);
                }
                int used;
                for (used = 0; repair > 0 && used < itemstack2.getCount(); used++) {
                    itemstack1.setDamageValue(itemstack1.getDamageValue() - repair);
                    addedCost++;
                    repair = Math.min(itemstack1.getDamageValue(),
                            itemstack1.getMaxDamage() / 4);
                }
                materialCost = used;
            } else {
                if (!rightIsBook && (!itemstack1.is(itemstack2.getItem())
                        || !itemstack1.isDamageableItem())) {
                    return new AnvilComputation(empty, 0, 0);
                }
                if (itemstack1.isDamageableItem() && !rightIsBook) {
                    int remaining = itemstack.getMaxDamage() - itemstack.getDamageValue();
                    int sacrifice = itemstack2.getMaxDamage() - itemstack2.getDamageValue();
                    int bonus = sacrifice + itemstack1.getMaxDamage() * 12 / 100;
                    int repaired = itemstack1.getMaxDamage() - (remaining + bonus);
                    if (repaired < 0) {
                        repaired = 0;
                    }
                    if (repaired < itemstack1.getDamageValue()) {
                        itemstack1.setDamageValue(repaired);
                        addedCost += 2;
                    }
                }
                ItemEnchantments rightEnchants =
                        EnchantmentHelper.getEnchantmentsForCrafting(itemstack2);
                boolean anyApplied = false;
                boolean anyRejected = false;
                for (Entry<Holder<Enchantment>> entry : rightEnchants.entrySet()) {
                    Holder<Enchantment> holder = entry.getKey();
                    int leftLevel = enchants.getLevel(holder);
                    int newLevel = entry.getIntValue();
                    newLevel = leftLevel == newLevel ? newLevel + 1 : Math.max(newLevel, leftLevel);
                    Enchantment enchantment = holder.value();
                    boolean compatible = itemstack.supportsEnchantment(holder)
                            || player.getAbilities().instabuild;
                    for (Holder<Enchantment> existing : enchants.keySet()) {
                        if (!existing.equals(holder)
                                && !Enchantment.areCompatible(holder, existing)) {
                            compatible = false;
                            addedCost++;
                        }
                    }
                    if (!compatible) {
                        anyRejected = true;
                    } else {
                        anyApplied = true;
                        if (newLevel > enchantment.getMaxLevel()) {
                            newLevel = enchantment.getMaxLevel();
                        }
                        enchants.set(holder, newLevel);
                        int enchantCost = enchantment.getAnvilCost();
                        if (rightIsBook) {
                            enchantCost = Math.max(1, enchantCost / 2);
                        }
                        addedCost += enchantCost * newLevel;
                        if (itemstack.getCount() > 1) {
                            addedCost = 40;
                        }
                    }
                }
                if (anyRejected && !anyApplied) {
                    return new AnvilComputation(empty, 0, 0);
                }
            }
        }
        int renameCost = 0;
        if (itemName != null && !StringUtil.isBlank(itemName)) {
            if (!itemName.equals(itemstack.getHoverName().getString())) {
                renameCost = 1;
                addedCost += renameCost;
                itemstack1.set(DataComponents.CUSTOM_NAME, Component.literal(itemName));
            }
        } else if (itemstack.has(DataComponents.CUSTOM_NAME)) {
            renameCost = 1;
            addedCost += renameCost;
            itemstack1.remove(DataComponents.CUSTOM_NAME);
        }
        if (rightIsBook && !itemstack1.isBookEnchantable(itemstack2)) {
            itemstack1 = empty;
        }
        long cost = Mth.clamp(priorWork + addedCost, 0L, Integer.MAX_VALUE);
        if (addedCost <= 0) {
            itemstack1 = empty;
        }
        if (renameCost == addedCost && renameCost > 0 && cost >= 40) {
            cost = 39;
        }
        if (cost >= 40 && !player.getAbilities().instabuild) {
            itemstack1 = empty;
        }
        if (!itemstack1.isEmpty()) {
            int repairCost = itemstack1.getOrDefault(DataComponents.REPAIR_COST, 0);
            int rightRepairCost = itemstack2.getOrDefault(DataComponents.REPAIR_COST, 0);
            if (repairCost < rightRepairCost) {
                repairCost = rightRepairCost;
            }
            if (renameCost != addedCost || renameCost == 0) {
                repairCost = AnvilMenu.calculateIncreasedRepairCost(repairCost);
            }
            itemstack1.set(DataComponents.REPAIR_COST, repairCost);
            EnchantmentHelper.setEnchantments(itemstack1, enchants.toImmutable());
        }
        return new AnvilComputation(itemstack1, materialCost, cost);
    }

    /**
     * Bonus drops (Salvager, Dexterous, Fortune's Touch) are limited to
     * natural ores and mature crops the player's tool can actually
     * harvest — never arbitrary placeable blocks, block entities, or
     * immature crops, so placed diamond blocks / shulker boxes can't
     * be duped.
     */
    private static boolean bonusDropEligible(ServerPlayer player, BlockState state) {
        if (state.isAir() || state.hasBlockEntity()
                || !player.hasCorrectToolForDrops(state)) {
            return false;
        }
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        return OreSenseData.isOreBlock(state);
    }

    /** Rolls a chance and spawns one item from the block's real drop table. */
    private static void bonusDrop(ServerPlayer player, BlockEvent.BreakEvent event,
            double chancePercent) {
        if (chancePercent <= 0
                || player.getRandom().nextDouble() >= Math.min(100.0, chancePercent) / 100.0) {
            return;
        }
        BlockState state = event.getState();
        if (!bonusDropEligible(player, state)
                || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, level, event.getPos(),
                level.getBlockEntity(event.getPos()), player, player.getMainHandItem());
        List<ItemStack> nonEmpty = drops.stream().filter(s -> !s.isEmpty()).toList();
        if (nonEmpty.isEmpty()) {
            return;
        }
        // Silk Touch drops the ore block itself — a bonus copy could be
        // placed and mined again for another roll, so ores get no bonus
        // when their own block is among the drops. Crops are unaffected.
        if (OreSenseData.isOreBlock(state)
                && nonEmpty.stream().anyMatch(s -> s.is(state.getBlock().asItem()))) {
            return;
        }
        ItemStack drop = nonEmpty.get(player.getRandom().nextInt(nonEmpty.size())).copy();
        drop.setCount(1);
        Block.popResource(level, event.getPos(), drop);
    }

    /** True for Mystical Agriculture crops registered by this mod. */
    private static boolean isOurCrop(BlockState state) {
        return state.getBlock() instanceof MysticalCropBlock crop
                && TensuraAgriculture.MODID.equals(crop.getCrop().getId().getNamespace());
    }

    /** Reentrancy guard: gameMode.destroyBlock fires BreakEvent again. */
    private static final ThreadLocal<Boolean> VEIN_MINING = ThreadLocal.withInitial(() -> false);

    /**
     * Vein Miner: ores and mature crops only — digging through a whole farm or
     * ore pocket is useful, chain-mining stone is not. Breaks go through the
     * player's game mode so tool tier, Fortune/Silk Touch, XP, durability and
     * protection checks all apply; mature crops only, never immature ones.
     */
    private static void tryVeinMine(ServerPlayer player, BlockEvent.BreakEvent event) {
        if (VEIN_MINING.get()) {
            return;
        }
        BlockState originState = event.getState();
        // DEBUG: temporary vein-miner tracing
        TensuraAgriculture.LOGGER.info("VeinMine check: {} target={} chance={}",
                net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(originState.getBlock()),
                isVeinTarget(originState),
                ProdigyEffects.sumParam(player, "vein_miner", "chance")
                        + ProdigyEffects.sumParam(player, "capstone_artisan", "vein_chance"));
        if (!isVeinTarget(originState)) {
            return;
        }
        // Master Hand (capstone_artisan.vein_chance) tops the roll up —
        // 25% base + 75% = guaranteed vein mining.
        double chance = ProdigyEffects.sumParam(player, "vein_miner", "chance")
                + ProdigyEffects.sumParam(player, "capstone_artisan", "vein_chance");
        int cap = (int) ProdigyEffects.sumParam(player, "vein_miner", "cap");
        if (chance <= 0 || cap <= 0) {
            return;
        }
        chance = Math.min(100.0, chance * ProdigyEffects.artisanStackMult(player));
        if (player.getRandom().nextDouble() >= chance / 100.0) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos origin = event.getPos();
        Block originBlock = event.getState().getBlock();

        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(origin);
        int broken = 0;
        VEIN_MINING.set(true);
        try {
            while (!queue.isEmpty() && broken < cap) {
                BlockPos current = queue.poll();
                for (Direction dir : Direction.values()) {
                    if (broken >= cap) {
                        break;
                    }
                    BlockPos next = current.relative(dir);
                    if (!visited.add(next) || next.distSqr(origin) > 64) {
                        continue;
                    }
                    BlockState s = level.getBlockState(next);
                    if (s.isAir() || s.getBlock() != originBlock || !isVeinTarget(s)
                            || s.getDestroySpeed(level, next) < 0 || s.hasBlockEntity()
                            || level.isOutsideBuildHeight(next)) {
                        continue;
                    }
                    if (player.gameMode.destroyBlock(next)) {
                        broken++;
                        queue.add(next);
                    } else {
                        TensuraAgriculture.LOGGER.info(
                                "VeinMine: destroyBlock refused {} at {}",
                                net.minecraft.core.registries.BuiltInRegistries.BLOCK
                                        .getKey(s.getBlock()), next);
                    }
                }
            }
        } finally {
            VEIN_MINING.remove();
        }
        TensuraAgriculture.LOGGER.info("VeinMine: broke {} blocks from {}",
                broken, net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(originBlock));
    }

    /** Ore or mature crop — the only blocks Vein Miner will break. */
    private static boolean isVeinTarget(BlockState state) {
        if (OreSenseData.isOreBlock(state)) {
            return true;
        }
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    /** Prospector: brief ore reveal pulse, on a cooldown, unless Ore Sense is active. */
    private static void tryProspectorPulse(ServerPlayer player) {
        if (ProdigyEffects.sumParam(player, "ore_reveal", "radius") <= 0) {
            return;
        }
        long now = player.level().getGameTime();
        if (now < ProdigyData.prospectorReadyAt(player)) {
            return;
        }
        // Don't stomp an active Ore Sense persistent view.
        var inst = SkillAPI.getSkillsFrom(player).getSkill(OreSenseData.SKILL_ID).orElse(null);
        if (inst != null && inst.isToggled()) {
            return;
        }
        int ticks = (int) ProdigyEffects.sumParam(player, "ore_reveal", "ticks");
        int radius = (int) ProdigyEffects.sumParam(player, "ore_reveal", "radius");
        ProdigyData.markProspectorUsed(player, now, 200);
        PacketDistributor.sendToPlayer(player, new OreSenseNetwork.StatePayload(
                OreSenseNetwork.MODE_PULSE, Math.max(20, ticks), Math.max(4, radius),
                List.copyOf(ProdigyEffects.allOreIds())));
    }

    /**
     * Player tick: ~once per second, resend the Strong Arm mining-speed
     * multiplier when it changed (Muscle Memory window expiry, /prodigy
     * commands, Prodigy toggles) — none of those fire a dedicated sync.
     */
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        com.example.tensuraagriculture.network.ProdigyNetwork.syncMiningSpeedMult(player);
    }

    /** Login: refresh attribute effects and push tree state to the client. */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ProdigyEffects.refreshAttributes(player);
            com.example.tensuraagriculture.network.ProdigyNetwork.sendTreeState(player);
            com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(player, false);
        }
    }

    // ---------- Scholar: mastery / learning / unlock hooks ----------

    /**
     * SKILL_MASTERY: the Changeable holds the new mastery value. Scale the
     * delta by scoped node bonuses + Eureka, then award Scholar XP and
     * Mentor shared-mastery bonuses.
     */
    public static dev.architectury.event.EventResult onSkillMastery(
            ManasSkillInstance instance, LivingEntity entity,
            Changeable<Double> changeable) {
        if (!(entity instanceof ServerPlayer player) || !hasProdigy(player)) {
            return dev.architectury.event.EventResult.pass();
        }
        if (instance.getMastery() < 0 || changeable.get() == null) {
            return dev.architectury.event.EventResult.pass();
        }
        double old = instance.getMastery();
        double target = changeable.get();
        double delta = target - old;
        if (delta <= 0) {
            return dev.architectury.event.EventResult.pass();
        }

        // Scoped mastery bonuses (global "all" scope already rides the
        // ABILITY_MASTERY_GAIN attribute) + Deep Study low-mastery bonus.
        double pct = ProdigyEffects.masteryBonusPercent(player, instance, false)
                + ProdigyEffects.lowMasteryBonusPercent(player, instance);
        double mult = 1.0 + pct / 100.0;

        // Eureka: chance of a burst multiplier on this gain.
        double eurekaChance = ProdigyEffects.eurekaChancePercent(player);
        if (eurekaChance > 0 && player.getRandom().nextDouble() < eurekaChance / 100.0) {
            mult *= 1.0 + ProdigyEffects.eurekaBurstPercent(player) / 100.0;
        }
        if (mult != 1.0) {
            double boosted = old + delta * mult;
            int max = instance.getMaxMastery();
            changeable.set(max > 0 ? Math.min(boosted, max) : boosted);
            delta = changeable.get() - old;
        }

        // Scholar XP for mastery gains.
        ProdigyXp.addXp(player, ProdigyXp.Source.SCHOLAR, ProdigyXp.MASTERY_GAIN);

        // Shared Lessons: allies who know this skill get a cut of the gain.
        double share = ProdigyEffects.sumParam(player, "shared_mastery", "percent");
        if (share > 0) {
            shareAlliesMastery(player, instance, delta * share / 100.0);
        }
        return dev.architectury.event.EventResult.pass();
    }

    /** SKILL_LEARNING: scale learn-point progress by learning-reduction nodes. */
    public static dev.architectury.event.EventResult onSkillLearning(
            ManasSkillInstance instance, LivingEntity entity, int mode,
            double baseIncrement, Changeable<Double> changeable) {
        if (!(entity instanceof ServerPlayer player) || !hasProdigy(player)) {
            // Mentor Teacher aura: allies near a mastered mentor learn
            // skills faster. Prodigy players use their own bonuses.
            double allyPct = MentorAuras.learningBonusPercent(entity);
            if (allyPct > 0 && changeable.get() != null
                    && instance.getMastery() < 0) {
                double old = instance.getMastery();
                double delta = changeable.get() - old;
                if (delta < 0) {
                    double speedMult = Math.min(3.0, 1.0 + allyPct / 100.0);
                    changeable.set(old + delta * speedMult);
                }
            }
            return dev.architectury.event.EventResult.pass();
        }
        if (changeable.get() == null || instance.getMastery() >= 0) {
            return dev.architectury.event.EventResult.pass();
        }
        double old = instance.getMastery();
        double target = changeable.get();
        double delta = target - old; // negative while learning
        if (delta >= 0) {
            return dev.architectury.event.EventResult.pass();
        }
        double pct = ProdigyEffects.learningBonusPercent(player, instance);
        // Learn from Defeat: 2x resistance learning speed.
        if (instance.getSkill() instanceof ResistSkill
                && ProdigyEffects.hasNode(player, "survivor_learn_defeat")) {
            pct += 100.0; // doubles the learning rate
        }
        if (pct > 0) {
            // Cap effective speed at ~3x to avoid degenerate values.
            double speedMult = Math.min(3.0, 1.0 + pct / 100.0);
            changeable.set(old + delta * speedMult);
        }
        // Small Scholar XP for learning progress (rate-limited by the cap).
        ProdigyXp.addXp(player, ProdigyXp.Source.SCHOLAR, 1.0);
        return dev.architectury.event.EventResult.pass();
    }

    /**
     * SKILL_UPDATE_COOLDOWN: Mentor War Chorus — Battlewill cooldowns
     * are shortened for allies near a mentor with enough allies around.
     */
    public static dev.architectury.event.EventResult onSkillCooldown(
            ManasSkillInstance instance, LivingEntity entity, int mode,
            int cooldown, Changeable<Integer> changeable) {
        if (changeable.get() == null
                || !(instance.getSkill()
                        instanceof io.github.manasmods.tensura.ability.battlewill.Battlewill)) {
            return dev.architectury.event.EventResult.pass();
        }
        double mult = MentorAuras.cooldownMultiplier(entity);
        if (mult < 1.0) {
            changeable.set((int) Math.round(changeable.get() * mult));
        }
        return dev.architectury.event.EventResult.pass();
    }

    /** UNLOCK_SKILL: a skill finished learning — Scholar XP + Mentor events. */
    public static dev.architectury.event.EventResult onSkillUnlock(
            ManasSkillInstance instance, LivingEntity entity,
            Changeable<MutableComponent> changeable) {
        if (entity instanceof ServerPlayer player && hasProdigy(player)) {
            ProdigyXp.addXp(player, ProdigyXp.Source.SCHOLAR, ProdigyXp.SKILL_LEARNED);
        }
        // Mentor: an ally/subordinate nearby just learned a skill.
        creditMentorNearby(entity, ProdigyXp.ALLY_EVENT);
        return dev.architectury.event.EventResult.pass();
    }

    /** Grants Mentor XP to prodigy users near {@code actor} for whom actor is an ally/subordinate. */
    private static void creditMentorNearby(LivingEntity actor, double amount) {
        if (actor.level().isClientSide()) {
            return;
        }
        for (var e : actor.level().getEntities(actor,
                actor.getBoundingBox().inflate(16))) {
            if (e instanceof ServerPlayer player && player != actor && hasProdigy(player)) {
                if (SubordinateHelper.isAlly(player, actor)
                        || SubordinateHelper.isSubordinate(player, actor)
                        || actor instanceof Player) {
                    ProdigyXp.addXp(player, ProdigyXp.Source.MENTOR, amount);
                }
            }
        }
    }

    /** Shared Lessons: give allies a fraction of the master's mastery gain. */
    private static void shareAlliesMastery(ServerPlayer master, ManasSkillInstance instance,
            double bonus) {
        if (bonus <= 0) {
            return;
        }
        var skillId = instance.getSkillId();
        for (var e : master.level().getEntities(master,
                master.getBoundingBox().inflate(16))) {
            LivingEntity target = null;
            if (e instanceof ServerPlayer p
                    && (SubordinateHelper.isAlly(master, p) || SubordinateHelper.isSubordinate(master, p))) {
                target = p;
            } else if (e instanceof LivingEntity le
                    && SubordinateHelper.isSubordinate(master, le)) {
                target = le;
            }
            if (target == null) {
                continue;
            }
            var theirInst = SkillAPI.getSkillsFrom(target).getSkill(skillId).orElse(null);
            // Must already know the skill — and NOT be mastered, because
            // TensuraSkill.addMasteryPoint no-ops on mastered instances.
            if (theirInst == null || theirInst.isMastered(target)) {
                continue;
            }
            if (theirInst.getSkill() instanceof TensuraSkill ts) {
                ts.addMasteryPoint(theirInst, target, bonus);
            }
        }
    }
}
