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
        ModRecipes.register(modEventBus);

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
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onIncomingDamage);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                    .addListener(com.example.tensuraagriculture.prodigy.ProdigyEvents::onDeath);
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

        // /tensuraagriculture admin & testing commands.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                .addListener(com.example.tensuraagriculture.command.TensuraAgricultureCommand::register);

        // Custom command argument types must be registered or the server
        // cannot serialize the command tree (players can't join worlds).
        modEventBus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class,
                event -> event.enqueueWork(() ->
                        net.minecraft.commands.synchronization.ArgumentTypeInfos.registerByClass(
                                com.example.tensuraagriculture.command.TensuraAgricultureCommand
                                        .FeatureKeyArgument.class,
                                net.minecraft.commands.synchronization.SingletonArgumentInfo
                                        .contextFree(com.example.tensuraagriculture.command
                                                .TensuraAgricultureCommand.FeatureKeyArgument::new))));

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // Crop config values can't be read during registration (the config file
        // isn't loaded yet), so apply them once the config loads and on reloads.
        modEventBus.addListener(ModConfigEvent.Loading.class, event -> TensuraCrops.applyConfig());
        modEventBus.addListener(ModConfigEvent.Reloading.class, event -> TensuraCrops.applyConfig());
    }
}
