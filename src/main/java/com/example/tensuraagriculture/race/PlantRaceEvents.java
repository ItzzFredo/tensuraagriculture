package com.example.tensuraagriculture.race;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraAgriculture;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.block.HipokuteGrass;
import io.github.manasmods.tensura.data.TensuraTags;
import io.github.manasmods.tensura.entity.template.subclass.ISubordinate;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side plant race hooks: stages 1-4 passives (Photosynthesis,
 * Bark Skin, Deep Roots, Verdant Touch), the stages 1-4 fire weakness,
 * the Yggdrasilian kit (World Tree's Light, World Root, One and Only)
 * and the solo-trial boss kill detection.
 *
 * All effects are automatic — the intrinsic skill entries are markers
 * for the skill menu, the work happens here keyed off race stage.
 */
public final class PlantRaceEvents {
    private PlantRaceEvents() {}

    /** Per-player passive state (stillness buildup, growth budget). */
    private static final class PassiveState {
        int tick;
        double rootsBuildup;   // Deep Roots 0..1 (soil stillness)
        double domainBuildup;  // World Root 0..1 (any-ground stillness)
        int growthBudget;
        long growthReadyAt;
        List<BlockPos> growthTargets = new ArrayList<>(); // this cycle's growth targets
        long growthTargetCycle;     // growthReadyAt value they were picked under
        int growthTargetIndex;      // round-robin cursor into growthTargets
        int growthScanRadius;       // radius the current picks were scanned with
        long growthScanRetryAt;     // next allowed scan after an empty result
        long lastRootPulse;    // last world-root mob strike (game time)
        long lastSweep;        // last subordinate sweep (game time)
    }

    private static final Map<UUID, PassiveState> STATES = new HashMap<>();

    /** Bosses that count for the Yggdrasilian solo trial (data tag, editable). */
    private static final TagKey<EntityType<?>> TRIAL_BOSSES = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(
                    TensuraAgriculture.MODID, "yggdrasil_trial_bosses"));

    // --- Events ---

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.level().isClientSide() || !player.isAlive()
                || !enabled()) {
            return;
        }
        PlantStage stage = PlantRaces.stageOf(player);
        if (stage == null) {
            return;
        }
        PassiveState s = STATES.computeIfAbsent(player.getUUID(), k -> new PassiveState());
        s.tick++;
        long now = player.level().getGameTime();

        // Photosynthesis: stages 1-4 (World Tree's Light replaces it at 5).
        if (stage.index() <= PlantStage.ELDER_TREANT.index()
                && Config.plantSkillEnabled("photosynthesis")
                && skillToggled(player, PlantSkills.PHOTOSYNTHESIS_ID)
                && s.tick % Config.plantPhotoIntervalTicks() == 0) {
            photosynthesisPulse(player,
                    masteryScale(player, PlantSkills.PHOTOSYNTHESIS_ID,
                            Config.plantPhotoMasteryBonus()));
        }

        // Deep Roots: stages 3+. Buildup always updates so toggling the
        // skill off lets it decay instead of freezing.
        if (stage.index() >= PlantStage.TREANT.index()
                && Config.plantSkillEnabled("deep_roots")) {
            updateRoots(player, stage, s);
            if (s.rootsBuildup > 0 && s.tick % Config.plantRootsPulseTicks() == 0
                    && skillToggled(player, PlantSkills.DEEP_ROOTS_ID)) {
                player.heal(Config.plantRootsRegen() * (float) s.rootsBuildup
                        * (float) masteryScale(player, PlantSkills.DEEP_ROOTS_ID,
                                Config.plantDeepRootsMasteryBonus()));
            }
        }

        // Verdant Touch: stages 4+. Spreads its growth budget over the
        // cycle so crops tick steadily instead of bursting.
        if (stage.index() >= PlantStage.ELDER_TREANT.index()
                && Config.plantSkillEnabled("verdant_touch")
                && skillToggled(player, PlantSkills.VERDANT_TOUCH_ID)) {
            int spread = growthSpreadTicks();
            if (s.tick % spread == 0) {
                verdantGrowthTick(player, Config.plantVerdantRadius()
                        + (int) Math.round(masteryFraction(player, PlantSkills.VERDANT_TOUCH_ID)
                                * Config.plantVerdantMasteryRadiusBonus()), now);
            }
        }

        // Plant Size: refresh SCALE/JUMP attributes and expire stale
        // adjust sessions (Elder Treant+).
        if (stage.index() >= PlantStage.ELDER_TREANT.index()) {
            PlantSizeData.tick(player);
            if (s.tick % 20 == 0) {
                PlantSizeData.refresh(player);
            }
        }

        // --- Yggdrasilian kit ---
        if (stage == PlantStage.YGGDRASILIAN) {
            // World Tree's Light: replaces Photosynthesis — regen anywhere,
            // doubled in sunlight.
            if (Config.plantSkillEnabled("world_tree_light")
                    && skillToggled(player, PlantSkills.WORLD_TREE_LIGHT_ID)
                    && s.tick % Config.plantTreeLightIntervalTicks() == 0) {
                treeLightPulse(player,
                        masteryScale(player, PlantSkills.WORLD_TREE_LIGHT_ID,
                                Config.plantTreeLightMasteryBonus()));
            }

            // World Root: domain forms after stillness on any ground.
            // Buildup always updates so toggling the skill off lets the
            // domain fade instead of freezing at its current strength.
            if (Config.plantSkillEnabled("world_root")) {
                updateDomain(player, s);
                if (s.domainBuildup > 0
                        && skillToggled(player, PlantSkills.WORLD_ROOT_ID)) {
                    worldRootTick(player, s, now);
                }
            }

            // One and Only: periodic sweep releasing owned subordinates.
            if (Config.plantSkillEnabled("one_and_only")
                    && Config.plantRaceSubordinateRestriction()
                    && skillToggled(player, PlantSkills.ONE_AND_ONLY_ID)
                    && now - s.lastSweep >= 20) {
                s.lastSweep = now;
                releaseSubordinates(player);
            }
        }
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !enabled()) {
            return;
        }
        PlantStage stage = PlantRaces.stageOf(player);
        if (stage == null) {
            return;
        }
        DamageSource source = event.getSource();
        if (source == null || player.isInvulnerableTo(source)) {
            return;
        }
        float amount = event.getAmount();

        // Weakness: stages 1-4 take extra fire damage.
        if (stage.index() < PlantStage.YGGDRASILIAN.index()
                && (source.is(DamageTypeTags.IS_FIRE)
                        || source.is(TensuraTags.DamageTypes.IS_MAGIC_FIRE))) {
            amount *= (float) (1.0 + Config.plantRaceFireVulnerability());
        }

        // Bark Skin (physical) + Deep Roots + World Root (all damage),
        // combined under the shared cap.
        double multiplier = combinedDamageMultiplier(player, stage, source);
        if (multiplier < 1.0) {
            amount *= (float) multiplier;
        }
        event.setAmount(amount);
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof Player player) {
            STATES.remove(player.getUUID());
            PlantSizeData.endAdjustQuietly(player.getUUID());
        }
    }

    /** Respawn after death: Plant Size resets to x1.0 (relog keeps it). */
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player
                && enabled()) {
            PlantSizeData.resetOnDeath(player);
        }
    }

    /** Migrate pre-stat solo-trial flags into the synced custom stat. */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && enabled()) {
            PlantRaceData.syncSoloTrialStat(player);
            // Reapply persisted Plant Size attributes after relog.
            PlantSizeData.refresh(player);
            // Push the persisted size to the client — without this the
            // skill slot shows the default x1.00 until the first scroll.
            com.example.tensuraagriculture.network.PlantSizeNetwork.sendState(
                    player, PlantSizeData.isAdjusting(player),
                    PlantSizeData.getScaleMultiplier(player));
            // Players who evolved to Yggdrasilian before Photosynthesis
            // removal shipped may still have it learned.
            if (PlantRaces.stageOf(player) == PlantStage.YGGDRASILIAN
                    && SkillAPI.getSkillsFrom(player)
                            .getSkill(PlantSkills.PHOTOSYNTHESIS_ID).isPresent()) {
                SkillAPI.getSkillsFrom(player)
                        .forgetSkill(PlantSkills.PHOTOSYNTHESIS_ID);
            }
        }
    }

    /** World Root: knockback immunity while the domain is up. */
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !enabled()) {
            return;
        }
        if (PlantRaces.stageOf(player) != PlantStage.YGGDRASILIAN) {
            return;
        }
        PassiveState s = STATES.get(player.getUUID());
        if (s != null && s.domainBuildup > 0
                && Config.plantSkillEnabled("world_root")
                && skillToggled(player, PlantSkills.WORLD_ROOT_ID)) {
            event.setCanceled(true);
        }
    }

    /** One and Only: immunity to poison/paralysis and similar effects. */
    public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !enabled()) {
            return;
        }
        if (PlantRaces.stageOf(player) != PlantStage.YGGDRASILIAN
                || !Config.plantSkillEnabled("one_and_only")
                || !skillToggled(player, PlantSkills.ONE_AND_ONLY_ID)) {
            return;
        }
        MobEffect effect = event.getEffectInstance().getEffect().value();
        if (isHarmfulEffect(effect)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /**
     * One and Only: seed revival — cancel death once per cooldown,
     * return at full health. Skips /kill, void and creative/spectator.
     */
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !enabled()) {
            return;
        }
        if (PlantRaces.stageOf(player) != PlantStage.YGGDRASILIAN
                || !Config.plantSkillEnabled("one_and_only")
                || !skillToggled(player, PlantSkills.ONE_AND_ONLY_ID)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        DamageSource source = event.getSource();
        // /kill and void damage must never trigger revival.
        if (source.typeHolder().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || source.typeHolder().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        long now = player.level().getGameTime();
        if (now < PlantRaceData.revivalReadyAt(player)) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        // Mastery shortens the revival cooldown (up to the configured
        // reduction at max mastery).
        double frac = masteryFraction(player, PlantSkills.ONE_AND_ONLY_ID);
        long cooldown = Math.round(Config.plantOneOnlyRevivalCooldownTicks()
                * (1.0 - frac * Config.plantOneOnlyRevivalCooldownMasteryReduction()));
        PlantRaceData.setRevivalReadyAt(player, now + cooldown);
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.plant_race.seed_revival"));
    }

    /**
     * Plant Size stealth: at max mastery, a player shrunk below x1.0 is
     * harder for mobs to detect — target acquisition is cancelled when
     * the mob sits beyond {@code followRange * size * stealth_range_factor}.
     * Mobs that recently hurt the player may still retaliate, and the
     * check only applies to mobs (players/tamed entities unaffected).
     */
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (!enabled() || !Config.plantSkillEnabled("plant_size")
                || !Config.plantSizeStealthEnabled()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)
                || !(event.getNewAboutToBeSetTarget() instanceof ServerPlayer player)) {
            return;
        }
        double scale = PlantSizeData.getScaleMultiplier(player);
        if (scale >= 1.0 - 1.0E-6) {
            return;
        }
        if (masteryFraction(player, PlantSkills.PLANT_SIZE_ID) < 0.999) {
            return;
        }
        // A mob the player recently attacked may still retaliate.
        if (mob.getLastHurtByMob() == player
                && mob.tickCount - mob.getLastHurtByMobTimestamp() < 200) {
            return;
        }
        double followRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (followRange <= 0.0) {
            return;
        }
        double allowed = followRange * scale
                * Config.plantSizeStealthRangeFactor();
        if (mob.distanceTo(player) > allowed) {
            event.setCanceled(true);
        }
    }

    /**
     * Solo trial: a plant-race player below Yggdrasilian who lands the
     * final blow on a trial boss while none of their subordinates are
     * near completes the flag {@code SoloTrialRequirement} checks.
     * Registered at LOWEST priority so deaths later cancelled (boss
     * revival etc.) never count.
     */
    public static void onTrialBossDeath(LivingDeathEvent event) {
        if (!enabled() || !(event.getEntity() instanceof LivingEntity dead)
                || !dead.getType().is(TRIAL_BOSSES)) {
            return;
        }
        Entity killer = event.getSource() == null ? null : event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer player)) {
            return; // must be the player themselves — no pet/subordinate kills
        }
        PlantStage stage = PlantRaces.stageOf(player);
        if (stage == null || stage.index() >= PlantStage.YGGDRASILIAN.index()) {
            return;
        }
        if (subordinateNear(dead, player)) {
            player.sendSystemMessage(Component.translatable(
                    "tensuraagriculture.plant_race.trial_subordinates_near"));
            return;
        }
        PlantRaceData.setSoloTrial(player, true);
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.plant_race.trial_complete"));
        if (dead.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.END_ROD,
                    dead.getX(), dead.getY() + 1.0, dead.getZ(),
                    40, 0.6, 0.8, 0.6, 0.05);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    dead.getX(), dead.getY() + 1.0, dead.getZ(),
                    30, 0.6, 0.8, 0.6, 0.0);
        }
    }

    /** True if any entity owned by the player is within radius of the boss. */
    private static boolean subordinateNear(LivingEntity dead, ServerPlayer player) {
        if (!(dead.level() instanceof ServerLevel level)) {
            return false;
        }
        double radius = Config.plantSoloTrialSubordinateRadius();
        AABB box = dead.getBoundingBox().inflate(radius);
        UUID owner = player.getUUID();
        return level.getEntities(player, box,
                e -> e instanceof ISubordinate sub && owner.equals(sub.getOwnerUUID()))
                .stream().findAny().isPresent();
    }

    /** Called from PlantRace.onRaceEvolution when a player becomes Yggdrasilian. */
    public static void onBecameYggdrasilian(Player player) {
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.plant_race.yggdrasilian_evolved"));
        // Photosynthesis is replaced by World Tree's Light — remove the
        // learned instance so it doesn't linger in the skill menu.
        SkillAPI.getSkillsFrom(player).forgetSkill(PlantSkills.PHOTOSYNTHESIS_ID);
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.plant_race.photosynthesis_replaced"));
        // One and Only: evolving releases all owned subordinates.
        if (player instanceof ServerPlayer serverPlayer
                && Config.plantSkillEnabled("one_and_only")
                && Config.plantRaceSubordinateRestriction()) {
            releaseSubordinates(serverPlayer);
        }
    }

    /** Gate shared by every plant race feature. */
    public static boolean enabled() {
        return Config.plantRaceEnabled();
    }

    // --- Skill instance helpers ---

    /** The intrinsic skill instance's toggle state; fail-open if unlearned. */
    private static boolean skillToggled(ServerPlayer player, ResourceLocation id) {
        return SkillAPI.getSkillsFrom(player).getSkill(id)
                .map(ManasSkillInstance::isToggled)
                .orElse(true);
    }

    /** Mastery fraction 0..1 of the player's instance; 0 if unlearned. */
    private static double masteryFraction(ServerPlayer player, ResourceLocation id) {
        return SkillAPI.getSkillsFrom(player).getSkill(id)
                .map(instance -> {
                    int max = instance.getMaxMastery();
                    return max <= 0
                            ? (instance.getMastery() >= 0 ? 1.0 : 0.0)
                            : Math.min(1.0, Math.max(0.0,
                                    instance.getMastery() / (double) max));
                })
                .orElse(0.0);
    }

    /** Output multiplier from mastery: 1 + mastery_fraction * bonus. */
    private static double masteryScale(ServerPlayer player, ResourceLocation id,
            double bonus) {
        return 1.0 + masteryFraction(player, id) * bonus;
    }

    // --- Photosynthesis ---

    private static void photosynthesisPulse(ServerPlayer player, double scale) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        if (!level.canSeeSky(pos)) {
            return; // nothing in darkness / indoors
        }
        if (level.isDay()) {
            int hunger = (int) Math.round(Config.plantPhotoHunger() * scale);
            if (hunger > 0) {
                FoodData food = player.getFoodData();
                food.eat(hunger, 0.0f);
                float sat = Config.plantPhotoSaturation() * (float) scale;
                if (sat > 0) {
                    food.setSaturation(Math.min(food.getFoodLevel(),
                            food.getSaturationLevel() + sat));
                }
            }
            double magicule = Config.plantPhotoMagicule() * scale;
            if (magicule > 0) {
                var existence = TensuraStorages.getExistenceFrom(player);
                double max = player.getAttributeValue(TensuraAttributes.MAX_MAGICULE);
                existence.setMagicule(Math.min(max, existence.getMagicule() + magicule));
            }
        }
        float health = Config.plantPhotoHealth() * (float) scale;
        if (health > 0 && (level.isRaining() || level.isRainingAt(pos) || player.isInWater())) {
            player.heal(health);
        }
    }

    // --- Deep Roots ---

    private static void updateRoots(ServerPlayer player, PlantStage stage, PassiveState s) {
        Level level = player.level();
        boolean rooted = player.onGround()
                && player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4
                && isSoil(level.getBlockState(player.blockPosition().below()));
        if (rooted) {
            s.rootsBuildup = Math.min(1.0,
                    s.rootsBuildup + 1.0 / Config.plantRootsRampTicks());
        } else {
            s.rootsBuildup = Math.max(0.0,
                    s.rootsBuildup - 1.0 / Config.plantRootsDecayTicks());
        }
    }

    private static boolean isSoil(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.FARMLAND)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MYCELIUM);
    }

    // --- Damage reduction (shared cap) ---

    /**
     * Combined damage multiplier for plant race DR sources. Bark Skin
     * applies to physical hits only; Deep Roots and World Root apply to
     * everything. The combined reduction is clamped to
     * plant_race.max_damage_reduction.
     */
    static double combinedDamageMultiplier(ServerPlayer player, PlantStage stage,
            DamageSource source) {
        double bark = 0.0;
        if (Config.plantSkillEnabled("bark_skin")
                && skillToggled(player, PlantSkills.BARK_SKIN_ID)
                && source.is(TensuraTags.DamageTypes.IS_PHYSICAL)) {
            bark = Config.plantBarkSkinReduction(stage.path())
                    * masteryScale(player, PlantSkills.BARK_SKIN_ID,
                            Config.plantBarkSkinMasteryBonus());
        }
        double roots = 0.0;
        if (Config.plantSkillEnabled("deep_roots")
                && stage.index() >= PlantStage.TREANT.index()
                && skillToggled(player, PlantSkills.DEEP_ROOTS_ID)) {
            PassiveState s = STATES.get(player.getUUID());
            if (s != null && s.rootsBuildup > 0) {
                roots = Config.plantDeepRootsReduction(stage.path()) * s.rootsBuildup
                        * masteryScale(player, PlantSkills.DEEP_ROOTS_ID,
                                Config.plantDeepRootsMasteryBonus());
            }
        }
        double domain = 0.0;
        if (stage == PlantStage.YGGDRASILIAN
                && Config.plantSkillEnabled("world_root")
                && skillToggled(player, PlantSkills.WORLD_ROOT_ID)) {
            PassiveState s = STATES.get(player.getUUID());
            if (s != null && s.domainBuildup > 0) {
                domain = Config.plantRootMaxReduction() * s.domainBuildup
                        * masteryScale(player, PlantSkills.WORLD_ROOT_ID,
                                Config.plantRootMasteryBonus());
            }
        }
        double remaining = (1.0 - bark) * (1.0 - roots) * (1.0 - domain);
        double floor = 1.0 - Config.plantRaceMaxDamageReduction();
        return Math.max(remaining, floor);
    }

    // --- Verdant Touch (shared growth budget with World Root) ---

    /** Ticks granted per cycle at a given mastery fraction (0..1). */
    private static int growthBudgetSize(double masteryFraction) {
        return Math.max(1, (int) Math.round(Config.plantVerdantGrowthTicks()
                * (1.0 + masteryFraction * Config.plantVerdantGrowthMasteryBonus())));
    }

    /**
     * Ticks between growth attempts: the cycle interval divided by the
     * LARGEST possible budget, so even a max-mastery player gets enough
     * attempts to spend the whole cycle's ticks.
     */
    private static int growthSpreadTicks() {
        int maxBudget = growthBudgetSize(1.0);
        return Math.max(1, growthIntervalTicks() / maxBudget);
    }

    /** Mastery fraction of whichever growth skill is stronger (0..1). */
    private static double growthMastery(ServerPlayer player) {
        return Math.max(
                masteryFraction(player, PlantSkills.VERDANT_TOUCH_ID),
                masteryFraction(player, PlantSkills.WORLD_ROOT_ID));
    }

    private static int growthIntervalTicks() {
        return (int) (Config.growthAcceleratorTickSeconds() * 20);
    }

    /**
     * The shared per-player growth budget: refills every
     * growth_accelerator.tick_seconds cycle to growth_ticks scaled by
     * the better-mastered of Verdant Touch / World Root. Both skills
     * spend from it, so their combined output stays under one cap.
     *
     * @return true if one growth tick was consumed
     */
    public static boolean consumeGrowthTick(ServerPlayer player, long now,
            double masteryFraction) {
        PassiveState s = STATES.get(player.getUUID());
        if (s == null) {
            return false;
        }
        if (now >= s.growthReadyAt) {
            s.growthReadyAt = now + growthIntervalTicks();
            s.growthBudget = growthBudgetSize(masteryFraction);
        }
        if (s.growthBudget <= 0) {
            return false;
        }
        s.growthBudget--;
        return true;
    }

    /** Crops grown simultaneously at a given mastery fraction (0..1). */
    private static int growthTargetCount(double masteryFraction) {
        return Math.max(1, (int) Math.round(Config.plantVerdantGrowthTargets()
                + masteryFraction * Config.plantVerdantGrowthTargetsMasteryBonus()));
    }

    /**
     * Spends one shared growth-budget tick on this cycle's targets. The
     * target set is picked once per budget cycle — growth_target_count
     * crops at the player's mastery — and ticks are dealt to them
     * round-robin so the budget is split evenly across the patch.
     * Targets that stop being growable mid-cycle are skipped; when
     * none remain valid the cycle's picks are dropped.
     */
    private static void verdantGrowthTick(ServerPlayer player, int radius, long now) {
        PassiveState s = STATES.get(player.getUUID());
        if (s == null || (now < s.growthReadyAt && s.growthBudget <= 0)) {
            return; // budget exhausted — skip the scan entirely
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos center = player.blockPosition();
        double mastery = growthMastery(player);
        // Rescan on a new budget cycle, when a wider radius asks (World
        // Root's domain outranks Verdant Touch's smaller radius), or when
        // the last scan came up empty and its retry time has passed —
        // growthReadyAt can't advance without a target, so an empty area
        // would otherwise trigger a full-radius scan every spread tick.
        boolean rescan = s.growthTargetCycle != s.growthReadyAt
                || radius > s.growthScanRadius
                || (s.growthTargets.isEmpty() && now >= s.growthScanRetryAt);
        if (rescan) {
            s.growthTargets = findBonemeables(level, center, radius,
                    growthTargetCount(mastery));
            s.growthTargetCycle = s.growthReadyAt;
            s.growthScanRadius = radius;
            s.growthTargetIndex = 0;
            if (s.growthTargets.isEmpty()) {
                s.growthScanRetryAt = now + growthIntervalTicks();
                return;
            }
        }
        if (s.growthTargets.isEmpty()) {
            return;
        }
        BlockPos target = null;
        for (int i = 0; i < s.growthTargets.size(); i++) {
            s.growthTargetIndex =
                    (s.growthTargetIndex + 1) % s.growthTargets.size();
            BlockPos candidate = s.growthTargets.get(s.growthTargetIndex);
            if (candidate.closerThan(center, 48)
                    && isGrowable(level.getBlockState(candidate))) {
                target = candidate;
                break;
            }
        }
        if (target == null) {
            s.growthTargets.clear(); // force a fresh pick next cycle
            s.growthTargetCycle = -1;
            s.growthScanRadius = 0;
            return;
        }
        if (!consumeGrowthTick(player, now, mastery)) {
            return;
        }
        level.getBlockState(target)
                .randomTick(level, target, level.getRandom());
    }

    private static boolean isGrowable(BlockState state) {
        return state.getBlock() instanceof BonemealableBlock
                && state.isRandomlyTicking();
    }

    /**
     * Up to {@code count} uniform-random growable blocks in radius via
     * reservoir sampling (no candidate list, unbiased). Crop-like blocks
     * (crops, stems, berries, cacti, vines, Hipokute Grass) fill the
     * picks first; remaining slots fall back to any bonemealable like
     * grass and flowers. For large radii the vertical scan is limited —
     * a full 65^3 scan every 2s is too expensive, and crops live near
     * the surface anyway.
     */
    private static List<BlockPos> findBonemeables(ServerLevel level,
            BlockPos center, int radius, int count) {
        boolean limitedHeight = radius > 16;
        int dyMin = limitedHeight ? -6 : -radius;
        int dyMax = limitedHeight ? 10 : radius;
        BlockPos[] cropReservoir = new BlockPos[count];
        BlockPos[] anyReservoir = new BlockPos[count];
        int cropSeen = 0;
        int anySeen = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = dyMin; dy <= dyMax; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (!isGrowable(state)) {
                        continue;
                    }
                    anySeen++;
                    int slot = level.getRandom().nextInt(anySeen);
                    if (slot < count) {
                        anyReservoir[slot] = pos;
                    }
                    if (isCropLike(state.getBlock())) {
                        cropSeen++;
                        slot = level.getRandom().nextInt(cropSeen);
                        if (slot < count) {
                            cropReservoir[slot] = pos;
                        }
                    }
                }
            }
        }
        List<BlockPos> picks = new ArrayList<>(count);
        for (BlockPos pos : cropReservoir) {
            if (pos != null && !picks.contains(pos)) {
                picks.add(pos);
            }
        }
        for (BlockPos pos : anyReservoir) {
            if (picks.size() >= count) {
                break;
            }
            if (pos != null && !picks.contains(pos)) {
                picks.add(pos);
            }
        }
        return picks;
    }

    /** Edible/harvestable plants — preferred growth targets over decor. */
    private static boolean isCropLike(Block block) {
        return block instanceof CropBlock
                || block instanceof StemBlock
                || block instanceof BushBlock
                || block instanceof CocoaBlock
                || block instanceof NetherWartBlock
                || block instanceof CaveVines
                || block instanceof HipokuteGrass;
    }

    // --- World Tree's Light (Yggdrasilian) ---

    private static void treeLightPulse(ServerPlayer player, double scale) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        double sunlight = level.canSeeSky(pos) && level.isDay()
                ? Config.plantTreeLightSunlightMultiplier() : 1.0;
        double mult = scale * sunlight;
        int hunger = (int) Math.round(Config.plantTreeLightHunger() * mult);
        if (hunger > 0) {
            FoodData food = player.getFoodData();
            food.eat(hunger, 0.0f);
            float sat = Config.plantTreeLightSaturation() * (float) mult;
            if (sat > 0) {
                food.setSaturation(Math.min(food.getFoodLevel(),
                        food.getSaturationLevel() + sat));
            }
        }
        float health = Config.plantTreeLightHealth() * (float) mult;
        if (health > 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(health);
        }
        double magicule = Config.plantTreeLightMagicule() * mult;
        if (magicule > 0) {
            var existence = TensuraStorages.getExistenceFrom(player);
            double max = player.getAttributeValue(TensuraAttributes.MAX_MAGICULE);
            existence.setMagicule(Math.min(max, existence.getMagicule() + magicule));
        }
    }

    // --- World Root (Yggdrasilian domain) ---

    /** Stillness buildup on ANY ground; small steps don't break it. */
    private static void updateDomain(ServerPlayer player, PassiveState s) {
        boolean still = player.onGround()
                && player.getDeltaMovement().horizontalDistanceSqr() < 0.0025;
        if (still) {
            s.domainBuildup = Math.min(1.0,
                    s.domainBuildup + 1.0 / Config.plantRootFormTicks());
        } else {
            s.domainBuildup = Math.max(0.0,
                    s.domainBuildup - 1.0 / Config.plantRootDecayTicks());
        }
    }

    /**
     * While the domain is up: periodic root strikes on hostiles in
     * radius (damage scales with current EP) and faster crops through
     * the shared growth budget.
     */
    private static void worldRootTick(ServerPlayer player, PassiveState s, long now) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double frac = masteryFraction(player, PlantSkills.WORLD_ROOT_ID);
        double scale = 1.0 + frac * Config.plantRootMasteryBonus();
        int radius = Config.plantRootRadius()
                + (int) Math.round(frac * Config.plantRootMasteryRadiusBonus());
        if (now - s.lastRootPulse >= Config.plantRootPulseTicks()) {
            s.lastRootPulse = now;
            rootStrikePulse(player, level, radius, scale);
        }
        // Crops inside the domain draw from the same shared budget as
        // Verdant Touch — combined output stays under one cap.
        int spread = growthSpreadTicks();
        if (s.tick % spread == 0) {
            verdantGrowthTick(player, radius, now);
        }
    }

    private static void rootStrikePulse(ServerPlayer player, ServerLevel level,
            int radius, double scale) {
        var existence = TensuraStorages.getExistenceFrom(player);
        double ep = existence.getMagicule() + existence.getAura();
        double damage = Math.min(Config.plantRootDamageCap(),
                ep * Config.plantRootDamageEpFactor() * scale);
        if (damage <= 0) {
            return;
        }
        int slowTicks = (int) Math.round(Config.plantRootSlowTicks() * scale);
        var box = player.getBoundingBox().inflate(radius);
        for (Entity e : level.getEntities(player, box,
                ent -> ent instanceof Enemy && ent instanceof LivingEntity
                        && ent.isAlive())) {
            LivingEntity mob = (LivingEntity) e;
            mob.hurt(player.damageSources().playerAttack(player), (float) damage);
            if (slowTicks > 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        slowTicks, 0, false, false));
            }
        }
    }

    // --- One and Only: subordinates ---

    /** Releases every entity whose owner UUID is this player. */
    private static void releaseSubordinates(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        UUID owner = player.getUUID();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof ISubordinate sub && owner.equals(sub.getOwnerUUID())) {
                sub.resetOwner(null); // untames and clears the owner link
            }
        }
    }

    /**
     * NAMING_EVENT handler: a Yggdrasilian cannot name non-player
     * entities (naming is the main path to gaining subordinates; the
     * sweeper above catches dominate/summon/mind-control paths).
     * Registered on Tensura's architectury event from the mod class.
     */
    public static dev.architectury.event.EventResult onNamingAttempt(
            LivingEntity target, Player player,
            io.github.manasmods.manascore.network.api.util.Changeable<Double> a,
            io.github.manasmods.manascore.network.api.util.Changeable<Double> b,
            io.github.manasmods.manascore.network.api.util.Changeable<
                    io.github.manasmods.tensura.network.c2s.RequestNamingMenuPacket.NamingType> c,
            io.github.manasmods.manascore.network.api.util.Changeable<String> d) {
        if (player instanceof ServerPlayer serverPlayer
                && !(target instanceof Player)
                && enabled()
                && PlantRaces.stageOf(serverPlayer) == PlantStage.YGGDRASILIAN
                && Config.plantSkillEnabled("one_and_only")
                && Config.plantRaceSubordinateRestriction()
                && skillToggled(serverPlayer, PlantSkills.ONE_AND_ONLY_ID)) {
            return dev.architectury.event.EventResult.interruptFalse();
        }
        return dev.architectury.event.EventResult.pass();
    }

    /** Effects One and Only grants immunity to (poison, paralysis, similar). */
    private static boolean isHarmfulEffect(MobEffect effect) {
        return effect == MobEffects.POISON
                || effect == MobEffects.WITHER
                || effect == TensuraMobEffects.PARALYSIS.get()
                || effect == TensuraMobEffects.PETRIFICATION.get()
                || effect == TensuraMobEffects.FEAR.get()
                || effect == TensuraMobEffects.INSANITY.get()
                || effect == TensuraMobEffects.SILENCE.get()
                || effect == TensuraMobEffects.WEBBED.get()
                || effect == TensuraMobEffects.INFECTION.get()
                || effect == TensuraMobEffects.FATAL_POISON.get()
                || effect == TensuraMobEffects.MAGICULE_POISON.get()
                || effect == TensuraMobEffects.CURSE.get();
    }
}
