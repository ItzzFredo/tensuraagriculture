package com.example.tensuraagriculture;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(TensuraAgriculture.MODID)
public class TensuraAgriculture {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "tensuraagriculture";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public TensuraAgriculture(IEventBus modEventBus, ModContainer modContainer) {
        // Register our items (paxels) and add them to the tools creative tab
        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModRecipes.register(modEventBus);
        LifeBottleData.register(modEventBus);

        // Recipe condition: {"type":"tensuraagriculture:feature_enabled","feature":"..."}
        // reads our COMMON config so disabled features hide their recipes.
        var conditionCodecs = net.neoforged.neoforge.registries.DeferredRegister
                .<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.conditions.ICondition>>create(
                        net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.CONDITION_CODECS,
                        TensuraAgriculture.MODID);
        conditionCodecs.register("feature_enabled",
                () -> com.example.tensuraagriculture.condition.FeatureEnabledCondition.CODEC);
        conditionCodecs.register(modEventBus);

        // Ore Sense ability (requires Tensura's skill system, which is a
        // mandatory dependency anyway).
        if (net.neoforged.fml.ModList.get().isLoaded("tensura")) {
            io.github.manasmods.manascore.skill.api.SkillAPI.getSkillRegistry()
                    .register(com.example.tensuraagriculture.ore.OreSenseData.SKILL_ID,
                            com.example.tensuraagriculture.skill.OreSenseSkill::new);
            // Prodigy is always registered; Config.prodigyEnabled() gates
            // whether it can actually be learned.
            io.github.manasmods.manascore.skill.api.SkillAPI.getSkillRegistry()
                    .register(com.example.tensuraagriculture.skill.ProdigySkill.PRODIGY_ID,
                            com.example.tensuraagriculture.skill.ProdigySkill::new);
            // Undertow is always registered; Config.undertowEnabled() and
            // the unlock_ep requirement gate whether it can be learned.
            io.github.manasmods.manascore.skill.api.SkillAPI.getSkillRegistry()
                    .register(com.example.tensuraagriculture.skill.UndertowSkill.UNDERTOW_ID,
                            com.example.tensuraagriculture.skill.UndertowSkill::new);
            // Da Vinci ultimate skill: acquisition gated inside the skill
            // (maxed Prodigy + True Demon Lord/Hero + EP cost).
            io.github.manasmods.manascore.skill.api.SkillAPI.getSkillRegistry()
                    .register(com.example.tensuraagriculture.skill.DaVinciSkill.DA_VINCI_ID,
                            com.example.tensuraagriculture.skill.DaVinciSkill::new);
            // Plant race line (Sproutling -> Yggdrasilian). Registered
            // unconditionally; Config.plantRaceEnabled() gates effects.
            // The solo-trial flag is mirrored into a custom stat because
            // the evolution menu reads requirement progress client-side;
            // Stats.CUSTOM.get() requires the id in custom_stat registry.
            var customStats = net.neoforged.neoforge.registries.DeferredRegister
                    .<net.minecraft.resources.ResourceLocation>create(
                            net.minecraft.core.registries.Registries.CUSTOM_STAT,
                            TensuraAgriculture.MODID);
            // Must register the canonical instance from PlantRaceData —
            // CUSTOM_STAT value lookups are identity-based.
            customStats.register("solo_trial",
                    () -> com.example.tensuraagriculture.race.PlantRaceData.SOLO_TRIAL_STAT);
            customStats.register(modEventBus);
            com.example.tensuraagriculture.race.PlantRaces.register();
            com.example.tensuraagriculture.race.PlantSkills.register();
            // Add Sproutling to Tensura's starting race pools once configs
            // are loaded (the lists are read live by the race menu).
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    net.neoforged.neoforge.event.server.ServerStartedEvent.class,
                    e -> com.example.tensuraagriculture.race.PlantRaceSelection.inject());
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onIncomingDamage);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onDamagePre);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.davinci.DaVinciEvents::onIncomingDamage);
            // LivingDeathEvent at LOWEST priority receiving canceled events:
            // Tensura cancels death events for some of its entities, and a
            // normal listener would never see those kills.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    net.neoforged.bus.api.EventPriority.LOWEST, true,
                    net.neoforged.neoforge.event.entity.living.LivingDeathEvent.class,
                    com.example.tensuraagriculture.prodigy.ProdigyEvents::onDeath);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onLivingDamage);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onPlayerDealDamage);
            // Mentor: Iron Legion damage reduction for non-player allies.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onAllyIncomingDamage);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onBlockBreak);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onBreakSpeed);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onAnvilUpdate);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onPlayerTick);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onPlayerLoggedIn);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent
                            .PlayerLoggedOutEvent e) ->
                            com.example.tensuraagriculture.network.ProdigyNetwork
                                    .forgetMiningSpeedSync(e.getEntity().getUUID()));
            // Plant race passives (Photosynthesis, Bark Skin, Deep Roots,
            // Verdant Touch) + fire weakness — all automatic, stage-gated.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onPlayerTick);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onIncomingDamage);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onPlayerLoggedOut);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onPlayerLoggedIn);
            // Yggdrasilian kit: World Root knockback immunity, One and
            // Only effect immunity + seed revival, subordinate naming ban.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onKnockBack);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onMobEffectApplicable);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onPlayerDeath);
            // Plant Size resets to x1.0 on death (Clone fires for both
            // respawn and End return; isWasDeath distinguishes them).
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onPlayerClone);
            // Plant Size stealth: shrunk players at max mastery are
            // harder for mobs to detect.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.race.PlantRaceEvents::onLivingChangeTarget);
            com.example.tensuraagriculture.network.PlantSizeNetwork.register(modEventBus);
            // Solo trial boss kills at LOWEST: runs after other mods, so a
            // death cancelled later (boss revival) never credits the trial.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    net.neoforged.bus.api.EventPriority.LOWEST,
                    com.example.tensuraagriculture.race.PlantRaceEvents::onTrialBossDeath);
            io.github.manasmods.tensura.event.TensuraEntityEvents.NAMING_EVENT.register(
                    com.example.tensuraagriculture.race.PlantRaceEvents::onNamingAttempt);
            com.example.tensuraagriculture.network.ProdigyNetwork.register(modEventBus);
            // Talent-tree node definitions: datapack JSON, reloadable.
            // AddReloadListenerEvent is a game event — it goes on the
            // NeoForge bus, not the mod bus.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(net.neoforged.neoforge.event.AddReloadListenerEvent.class,
                            event -> event.addListener(
                            new net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener(
                                    new com.google.gson.Gson(), "prodigy_tree") {
                                @Override
                                protected void apply(java.util.Map<net.minecraft.resources.ResourceLocation,
                                        com.google.gson.JsonElement> map,
                                        net.minecraft.server.packs.resources.ResourceManager rm,
                                        net.minecraft.util.profiling.ProfilerFiller profiler) {
                                    com.example.tensuraagriculture.skill.prodigy.ProdigyTree.load(map);
                                }
                            }));
            // Scholar/XP hooks on the manascore + Tensura skill events.
            io.github.manasmods.manascore.skill.api.SkillEvents.SKILL_MASTERY.register(
                    com.example.tensuraagriculture.prodigy.ProdigyEvents::onSkillMastery);
            io.github.manasmods.manascore.skill.api.SkillEvents.SKILL_MASTERY.register(
                    com.example.tensuraagriculture.davinci.DaVinciEvents::onSkillMastery);
            io.github.manasmods.manascore.skill.api.SkillEvents.UNLOCK_SKILL.register(
                    com.example.tensuraagriculture.prodigy.ProdigyEvents::onSkillUnlock);
            io.github.manasmods.tensura.event.TensuraSkillEvents.SKILL_LEARNING.register(
                    com.example.tensuraagriculture.prodigy.ProdigyEvents::onSkillLearning);
            // Copy/steal protection: cancel SKILL_PLUNDER for our skills.
            com.example.tensuraagriculture.skill.SkillProtection.register();
            // Mentor: War Chorus battlewill cooldown reduction.
            io.github.manasmods.manascore.skill.api.SkillEvents.SKILL_UPDATE_COOLDOWN.register(
                    com.example.tensuraagriculture.prodigy.ProdigyEvents::onSkillCooldown);
            // Mentor: expire stale ally-aura attribute modifiers.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    net.neoforged.neoforge.event.tick.EntityTickEvent.Post.class,
                    e -> com.example.tensuraagriculture.prodigy.MentorAuras
                            .onEntityTick(e.getEntity()));
            // Keep Prodigy in Tensura's starting-unique-skill pool while enabled.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    (net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) ->
                            com.example.tensuraagriculture.prodigy.ProdigyStarterPool.serverTick());
            com.example.tensuraagriculture.network.OreSenseNetwork.register(modEventBus);
            // The skill-wide toggle option is disabled: toggling is handled
            // by pressing the key in Sense mode instead. Tensura's own toggle
            // path ignores canBeToggled, so cancel it via the toggle event.
            io.github.manasmods.manascore.skill.api.SkillEvents.TOGGLE_SKILL.register(
                    (changeable, entity) -> {
                        var inst = changeable.get();
                        if (inst != null
                                && com.example.tensuraagriculture.ore.OreSenseData.SKILL_ID
                                        .equals(inst.getSkillId())) {
                            return dev.architectury.event.EventResult.interruptFalse();
                        }
                        return dev.architectury.event.EventResult.pass();
                    });
            // When the skill is removed (e.g. /tensura reset or unlearning),
            // wipe our progress data too so discoveries don't linger.
            io.github.manasmods.manascore.skill.api.SkillEvents.REMOVE_SKILL.register(
                    (inst, entity, changeable) -> {
                        if (inst != null
                                && entity instanceof net.minecraft.world.entity.player.Player
                                && com.example.tensuraagriculture.ore.OreSenseData.SKILL_ID
                                        .equals(inst.getSkillId())) {
                            com.example.tensuraagriculture.ore.OreSenseData
                                    .resetSenseData((net.minecraft.world.entity.player.Player) entity);
                        }
                        return dev.architectury.event.EventResult.pass();
                    });
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.ore.OreSenseEvents::onBlockBreak);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.ore.OreSenseEvents::onPlayerLoggedIn);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.ore.OreSenseEvents::onPlayerRespawn);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.ore.OreSenseEvents::onPlayerChangedDimension);
        }

        // Gear Evolution has no fishing EP source; rods chained through our
        // addon_chains would never gain EP without this.
        if (net.neoforged.fml.ModList.get().isLoaded("gearevolution")) {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(GearFishingEp::onItemFished);
        }

        // /tensuraagriculture admin & testing commands.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                .addListener(com.example.tensuraagriculture.command.TensuraAgricultureCommand::register);

        // Migrate legacy config keys/tiers before NeoForge loads the file.
        Config.migrateLegacyConfig();

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // Crop config values can't be read during registration (the config file
        // isn't loaded yet), so apply them once the config loads and on reloads.
        modEventBus.addListener(ModConfigEvent.Loading.class, event -> TensuraCrops.applyConfig());
        modEventBus.addListener(ModConfigEvent.Reloading.class, event -> TensuraCrops.applyConfig());
    }
}
