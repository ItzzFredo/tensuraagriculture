package com.example.tensuraagriculture.race;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.example.tensuraagriculture.Config;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.data.TensuraTags;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side plant race hooks. Phase 2 implements the stages 1-4
 * passives (Photosynthesis, Bark Skin, Deep Roots, Verdant Touch) plus
 * the stages 1-4 fire weakness; the Yggdrasilian kit lands in Phase 3.
 *
 * All effects are automatic — the intrinsic skill entries are markers
 * for the skill menu, the work happens here keyed off race stage.
 */
public final class PlantRaceEvents {
    private PlantRaceEvents() {}

    /** Per-player passive state (stillness buildup, growth budget). */
    private static final class PassiveState {
        int tick;
        double rootsBuildup; // 0..1
        int growthBudget;
        long growthReadyAt;
    }

    private static final Map<UUID, PassiveState> STATES = new HashMap<>();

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

        // Deep Roots: stages 3+.
        if (stage.index() >= PlantStage.TREANT.index()
                && Config.plantSkillEnabled("deep_roots")
                && skillToggled(player, PlantSkills.DEEP_ROOTS_ID)) {
            updateRoots(player, stage, s);
            if (s.rootsBuildup > 0 && s.tick % Config.plantRootsPulseTicks() == 0) {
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
            int interval = growthIntervalTicks();
            int multiplier = Math.max(1, Config.growthAcceleratorGrowthMultiplier());
            int spread = Math.max(1, interval / multiplier);
            if (s.tick % spread == 0 && consumeGrowthTick(player, now)) {
                verdantRandomTick(player);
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

        // Bark Skin (physical) + Deep Roots (all damage), combined under
        // the shared cap. World Root joins this calculation in Phase 3.
        double multiplier = combinedDamageMultiplier(player, stage, source);
        if (multiplier < 1.0) {
            amount *= (float) multiplier;
        }
        event.setAmount(amount);
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof Player player) {
            STATES.remove(player.getUUID());
        }
    }

    /** Called from PlantRace.onRaceEvolution when a player becomes Yggdrasilian. */
    public static void onBecameYggdrasilian(Player player) {
        player.sendSystemMessage(Component.translatable(
                "tensuraagriculture.plant_race.yggdrasilian_evolved"));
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
                food.eat(hunger, Config.plantPhotoSaturation() * (float) scale);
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
     * applies to physical hits only; Deep Roots applies to everything.
     * World Root's factor is added here in Phase 3. The combined
     * reduction is clamped to plant_race.max_damage_reduction.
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
        double remaining = (1.0 - bark) * (1.0 - roots);
        double floor = 1.0 - Config.plantRaceMaxDamageReduction();
        return Math.max(remaining, floor);
    }

    // --- Verdant Touch (shared growth budget with World Root) ---

    private static int growthIntervalTicks() {
        return (int) (Config.growthAcceleratorTickSeconds() * 20);
    }

    /**
     * The shared per-player growth budget: refills to
     * growth_accelerator.growth_multiplier every tick_seconds cycle.
     * Verdant Touch and (Phase 3) World Root both spend from it, so their
     * combined output can never exceed the Growth Accelerator's cap.
     *
     * @return true if one growth tick was consumed
     */
    public static boolean consumeGrowthTick(ServerPlayer player, long now) {
        PassiveState s = STATES.get(player.getUUID());
        if (s == null) {
            return false;
        }
        if (now >= s.growthReadyAt) {
            s.growthReadyAt = now + growthIntervalTicks();
            s.growthBudget = Config.growthAcceleratorGrowthMultiplier();
        }
        if (s.growthBudget <= 0) {
            return false;
        }
        s.growthBudget--;
        return true;
    }

    /** Applies one random growth tick to a random bonemealable block in radius. */
    private static void verdantRandomTick(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        int radius = Config.plantVerdantRadius()
                + (int) Math.round(masteryFraction(player, PlantSkills.VERDANT_TOUCH_ID)
                        * Config.plantVerdantMasteryRadiusBonus());
        BlockPos center = player.blockPosition();
        for (int attempt = 0; attempt < 24; attempt++) {
            BlockPos pos = center.offset(
                    player.getRandom().nextInt(radius * 2 + 1) - radius,
                    player.getRandom().nextInt(radius * 2 + 1) - radius,
                    player.getRandom().nextInt(radius * 2 + 1) - radius);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock && state.isRandomlyTicking()) {
                state.randomTick(level, pos, level.getRandom());
                return;
            }
        }
    }
}
