package com.example.tensuraagriculture.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.LifeBottleItem;
import com.example.tensuraagriculture.ModItems;
import com.example.tensuraagriculture.TensuraCrops;
import com.example.tensuraagriculture.ore.OreSenseData;
import com.example.tensuraagriculture.prodigy.ProdigyData;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /tensuraagriculture — admin & testing commands for the mod's systems.
 * Requires permission level 2 (ops / cheats enabled).
 *
 *   reload                     re-apply crop config
 *   boost <ep|magicule|aura> [player]
 *   bottle fill [player]
 *   oresense reset|unlock [player]
 *   prodigy reset|xp <n>|level <n>|points <n> [player]
 *   skill give|unlearn <id> [player]
 */
public final class TensuraAgricultureCommand {
    private TensuraAgricultureCommand() {}

    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("tensuraagriculture")
                .requires(src -> src.hasPermission(2))
                .executes(TensuraAgricultureCommand::usage);

        root.then(Commands.literal("reload")
                .executes(ctx -> {
                    TensuraCrops.applyConfig();
                    feedback(ctx, "Tensura Agriculture config re-applied.");
                    return 1;
                }));

        root.then(Commands.literal("boost")
                .then(Commands.argument("stat", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                List.of("ep", "magicule", "aura"), b))
                        .executes(ctx -> boost(ctx,
                                StringArgumentType.getString(ctx, "stat"),
                                (ServerPlayer) ctx.getSource().getEntityOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> boost(ctx,
                                        StringArgumentType.getString(ctx, "stat"),
                                        EntityArgument.getPlayer(ctx, "player"))))));

        root.then(Commands.literal("bottle")
                .then(Commands.literal("fill")
                        .executes(ctx -> fillBottle(ctx,
                                (ServerPlayer) ctx.getSource().getEntityOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> fillBottle(ctx,
                                        EntityArgument.getPlayer(ctx, "player"))))));

        root.then(Commands.literal("oresense")
                .then(Commands.literal("reset")
                        .executes(ctx -> oreSense(ctx,
                                (ServerPlayer) ctx.getSource().getEntityOrException(), true))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> oreSense(ctx,
                                        EntityArgument.getPlayer(ctx, "player"), true))))
                .then(Commands.literal("unlock")
                        .executes(ctx -> oreSense(ctx,
                                (ServerPlayer) ctx.getSource().getEntityOrException(), false))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> oreSense(ctx,
                                        EntityArgument.getPlayer(ctx, "player"), false)))));

        root.then(Commands.literal("prodigy")
                .then(Commands.literal("reset")
                        .executes(ctx -> prodigyReset(ctx,
                                (ServerPlayer) ctx.getSource().getEntityOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> prodigyReset(ctx,
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("xp")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000000))
                                .executes(ctx -> prodigyXp(ctx,
                                        IntegerArgumentType.getInteger(ctx, "amount"),
                                        (ServerPlayer) ctx.getSource().getEntityOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> prodigyXp(ctx,
                                                IntegerArgumentType.getInteger(ctx, "amount"),
                                                EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("level")
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> prodigyLevel(ctx,
                                        IntegerArgumentType.getInteger(ctx, "level"),
                                        (ServerPlayer) ctx.getSource().getEntityOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> prodigyLevel(ctx,
                                                IntegerArgumentType.getInteger(ctx, "level"),
                                                EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("points")
                        .then(Commands.argument("points", IntegerArgumentType.integer(0, 1000))
                                .executes(ctx -> prodigyPoints(ctx,
                                        IntegerArgumentType.getInteger(ctx, "points"),
                                        (ServerPlayer) ctx.getSource().getEntityOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> prodigyPoints(ctx,
                                                IntegerArgumentType.getInteger(ctx, "points"),
                                                EntityArgument.getPlayer(ctx, "player")))))));

        root.then(Commands.literal("skill")
                .then(Commands.literal("give")
                        .then(skillIdArg("give")))
                .then(Commands.literal("unlearn")
                        .then(skillIdArg("unlearn"))));

        root.then(Commands.literal("config")
                .then(Commands.literal("set")
                        .then(Commands.argument("input", StringArgumentType.greedyString())
                                .suggests(TensuraAgricultureCommand::suggestSetInputs)
                                .executes(TensuraAgricultureCommand::configSetRaw)))
                .then(Commands.literal("get")
                        .then(Commands.argument("key", StringArgumentType.greedyString())
                                .suggests(TensuraAgricultureCommand::suggestKeys)
                                .executes(ctx -> configGet(ctx,
                                        StringArgumentType.getString(ctx, "key").trim()))))
                .then(Commands.literal("list")
                        .executes(TensuraAgricultureCommand::configList)));

        event.getDispatcher().register(root);
    }

    /** <skill-id> [player] — shared tail for give/unlearn. */
    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String>
            skillIdArg(String action) {
        return Commands.argument("skill", StringArgumentType.word())
                .suggests(TensuraAgricultureCommand::suggestSkills)
                .executes(ctx -> skill(ctx, action,
                        StringArgumentType.getString(ctx, "skill"),
                        (ServerPlayer) ctx.getSource().getEntityOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> skill(ctx, action,
                                StringArgumentType.getString(ctx, "skill"),
                                EntityArgument.getPlayer(ctx, "player"))));
    }

    private static int usage(CommandContext<CommandSourceStack> ctx) {
        feedback(ctx, "Subcommands: reload | boost <ep|magicule|aura> [player] | "
                + "bottle fill [player] | oresense reset|unlock [player] | "
                + "prodigy reset|xp|level|points [player] | skill give|unlearn <id> [player] | "
                + "config set|get|list");
        return 0;
    }

    private static int boost(CommandContext<CommandSourceStack> ctx, String stat, Player player) {
        LifeBottleItem.Type type = switch (stat.toLowerCase(Locale.ROOT)) {
            case "ep" -> LifeBottleItem.Type.EP;
            case "magicule" -> LifeBottleItem.Type.MAGICULE;
            case "aura" -> LifeBottleItem.Type.AURA;
            default -> null;
        };
        if (type == null) {
            feedback(ctx, "Unknown stat '" + stat + "'. Use ep, magicule or aura.");
            return 0;
        }
        LifeBottleItem.applyBoost(player, type);
        feedback(ctx, player.getName().getString() + " received a " + stat
                + " boost (x" + Config.lifeBottleBoost() + ").");
        return 1;
    }

    private static int fillBottle(CommandContext<CommandSourceStack> ctx, Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ModItems.HIHIIROKANE_BOTTLE.get())) {
                if (stack.getCount() == 1) {
                    player.setItemInHand(hand,
                            new ItemStack(ModItems.HIHIIROKANE_BOTTLE_FILLED.get()));
                } else {
                    stack.shrink(1);
                    ItemStack filled = new ItemStack(ModItems.HIHIIROKANE_BOTTLE_FILLED.get());
                    if (!player.getInventory().add(filled)) {
                        player.drop(filled, false);
                    }
                }
                feedback(ctx, player.getName().getString() + "'s bottle filled (free — no EP cost).");
                return 1;
            }
        }
        feedback(ctx, player.getName().getString()
                + " must hold an empty Hihi'Irokane Bottle in either hand.");
        return 0;
    }

    private static int oreSense(CommandContext<CommandSourceStack> ctx, Player player,
            boolean reset) {
        if (reset) {
            OreSenseData.resetSenseData(player);
            feedback(ctx, player.getName().getString()
                    + "'s Ore Sense data was reset (mined ores, discoveries, selection).");
        } else {
            OreSenseData.unlockSense(player);
            feedback(ctx, player.getName().getString()
                    + "'s Ore Sense requirement was marked as met — learn it from the skill menu.");
        }
        return 1;
    }

    private static int prodigyReset(CommandContext<CommandSourceStack> ctx, Player player) {
        ProdigyData.reset(player);
        feedback(ctx, player.getName().getString()
                + "'s Prodigy data was reset (Hard Lessons, XP, levels, tree progress).");
        return 1;
    }

    private static int prodigyXp(CommandContext<CommandSourceStack> ctx, int amount, Player player) {
        ProdigyData.addXp(player, amount);
        feedback(ctx, player.getName().getString() + " gained " + amount
                + " Prodigy XP (total " + (long) ProdigyData.getXp(player) + ").");
        return 1;
    }

    private static int prodigyLevel(CommandContext<CommandSourceStack> ctx, int level, Player player) {
        ProdigyData.setLevel(player, level);
        ProdigyData.setSkillPoints(player, level); // fresh: unspent points = level
        feedback(ctx, player.getName().getString() + "'s Prodigy level set to " + level
                + " (" + ProdigyData.getSkillPoints(player) + " points).");
        return 1;
    }

    private static int prodigyPoints(CommandContext<CommandSourceStack> ctx, int points,
            Player player) {
        ProdigyData.setSkillPoints(player, points);
        feedback(ctx, player.getName().getString() + " now has " + points
                + " Prodigy skill points.");
        return 1;
    }

    private static int skill(CommandContext<CommandSourceStack> ctx, String action, String id,
            Player player) {
        ResourceLocation rl = resolveSkillId(id);
        ManasSkill skill = rl == null ? null : SkillAPI.getSkillRegistry().get(rl);
        if (skill == null) {
            feedback(ctx, "Unknown skill '" + id + "'. Use namespace:path, e.g. tensura:fire_resistance.");
            return 0;
        }
        Skills storage = SkillAPI.getSkillsFrom(player);
        boolean give = action.equals("give");
        if (give) {
            if (storage.getSkill(rl).isPresent()) {
                feedback(ctx, player.getName().getString() + " already knows " + rl + ".");
                return 0;
            }
            if (storage.learnSkill(skill)) {
                feedback(ctx, player.getName().getString() + " learned " + skill.getName() + " (" + rl + ").");
                return 1;
            }
            feedback(ctx, "Failed to learn " + rl + " (requirements not met?).");
            return 0;
        }
        if (storage.getSkill(rl).isEmpty()) {
            feedback(ctx, player.getName().getString() + " doesn't know " + rl + ".");
            return 0;
        }
        storage.forgetSkill(rl);
        feedback(ctx, player.getName().getString() + " forgot " + skill.getName() + " (" + rl + ").");
        return 1;
    }

    /** Accepts "namespace:path" or a bare path (tries tensura:, then tensuraagriculture:). */
    private static ResourceLocation resolveSkillId(String id) {
        if (id.contains(":")) {
            return ResourceLocation.tryParse(id);
        }
        ResourceLocation tensura = ResourceLocation.tryParse("tensura:" + id);
        if (tensura != null && SkillAPI.getSkillRegistry().get(tensura) != null) {
            return tensura;
        }
        ResourceLocation ours = ResourceLocation.tryParse("tensuraagriculture:" + id);
        if (ours != null && SkillAPI.getSkillRegistry().get(ours) != null) {
            return ours;
        }
        return tensura != null ? tensura : ours;
    }

    private static java.util.concurrent.CompletableFuture<Suggestions> suggestSkills(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        List<String> ids = new ArrayList<>();
        for (ManasSkill skill : SkillAPI.getSkillRegistry()) {
            ids.add(skill.getRegistryName().toString());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    }

    /**
     * Feature keys contain ':' (crop:life, potion:resistance) which
     * Brigadier's word() argument refuses to parse — this type reads any
     * run of non-whitespace characters instead, and suggests the keys.
     */
    /**
     * Splits the greedy "<key> <true|false>" input on the last space —
     * feature keys contain ':' which Brigadier's word() refuses, and a
     * custom ArgumentType broke client-side suggestions, so the value
     * rides inside the same argument instead.
     */
    private static int configSetRaw(CommandContext<CommandSourceStack> ctx) {
        String input = StringArgumentType.getString(ctx, "input").trim();
        int sp = input.lastIndexOf(' ');
        if (sp < 0) {
            feedback(ctx, "Usage: /tensuraagriculture config set <key> <true|false>"
                    + " — e.g. crop:life true. Try /tensuraagriculture config list.");
            return 0;
        }
        String key = input.substring(0, sp).trim();
        String value = input.substring(sp + 1).trim();
        Boolean bool = switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> Boolean.TRUE;
            case "false" -> Boolean.FALSE;
            default -> null;
        };
        if (bool == null) {
            feedback(ctx, "Value must be true or false.");
            return 0;
        }
        return configSet(ctx, key, bool);
    }

    /**
     * Suggests "<key> true" / "<key> false" pairs for every feature key.
     * Vanilla's SharedSuggestionProvider only matches text at the start of
     * a suggestion or after '.'/'_' boundaries — ':' in keys like
     * "crop:life" is not a boundary, so "life" would never match.
     * We filter ourselves with a plain substring check instead.
     */
    private static java.util.concurrent.CompletableFuture<Suggestions> suggestSetInputs(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String k : Config.featureKeys()) {
            String kl = k.toLowerCase(Locale.ROOT);
            for (String v : List.of("true", "false")) {
                String candidate = kl + " " + v;
                if (candidate.contains(typed)) {
                    builder.suggest(k + " " + v);
                }
            }
        }
        return builder.buildFuture();
    }

    /** Substring matching for `config get` — same reason as suggestSetInputs. */
    private static java.util.concurrent.CompletableFuture<Suggestions> suggestKeys(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String k : Config.featureKeys()) {
            if (k.toLowerCase(Locale.ROOT).contains(typed)) {
                builder.suggest(k);
            }
        }
        return builder.buildFuture();
    }

    private static int configSet(CommandContext<CommandSourceStack> ctx, String key, boolean value) {
        if (!Config.setFeatureEnabled(key, value)) {
            feedback(ctx, unknownKeyMessage(key));
            return 0;
        }
        TensuraCrops.applyConfig();
        // Recipe conditions (ours and Mystical Agriculture's crop conditions)
        // are only re-evaluated on a datapack reload — trigger the same
        // reload /reload does so toggles take effect in one step.
        net.minecraft.server.commands.ReloadCommand.reloadPacks(java.util.List.of(),
                ctx.getSource());
        feedback(ctx, key + " = " + value
                + " (saved to config; datapack reload started — recipes and EMI update automatically).");
        return 1;
    }

    private static int configGet(CommandContext<CommandSourceStack> ctx, String key) {
        if (!Config.featureKeys().contains(key)) {
            feedback(ctx, unknownKeyMessage(key));
            return 0;
        }
        feedback(ctx, key + " = " + Config.isFeatureEnabled(key)
                + " (effective; dependencies may force false).");
        return 1;
    }

    private static int configList(CommandContext<CommandSourceStack> ctx) {
        for (String key : Config.featureKeys()) {
            ctx.getSource().sendSuccess(
                    () -> Component.literal(key + " = " + Config.isFeatureEnabled(key)), false);
        }
        return 1;
    }

    /** "Unknown key 'x'. Did you mean: a, b? Try config list." */
    private static String unknownKeyMessage(String key) {
        List<String> close = Config.featureKeys().stream()
                .map(k -> new String[] { k, String.valueOf(levenshtein(key, k)) })
                .filter(a -> Integer.parseInt(a[1]) <= 3
                        || a[0].startsWith(key) || key.startsWith(a[0]))
                .sorted(java.util.Comparator.comparingInt(a -> Integer.parseInt(a[1])))
                .limit(5)
                .map(a -> a[0])
                .toList();
        StringBuilder msg = new StringBuilder("Unknown config key '").append(key).append("'");
        if (!close.isEmpty()) {
            msg.append(". Did you mean: ").append(String.join(", ", close)).append('?');
        }
        return msg.append(" Try /tensuraagriculture config list.").toString();
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            }
            prev = cur;
        }
        return prev[b.length()];
    }

    private static void feedback(CommandContext<CommandSourceStack> ctx, String message) {
        ctx.getSource().sendSuccess(() -> Component.literal(message), false);
    }
}
