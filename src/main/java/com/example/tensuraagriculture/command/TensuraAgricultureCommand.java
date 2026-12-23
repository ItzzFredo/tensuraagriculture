package com.example.tensuraagriculture.command;

import java.util.List;
import java.util.Locale;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.TensuraCrops;
import com.example.tensuraagriculture.ore.OreSenseData;
import com.example.tensuraagriculture.prodigy.ProdigyData;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /tensuraagriculture — admin & testing commands for the mod's own systems.
 * Skill granting/learning is covered by Tensura's /tensura edit ability
 * grant|revoke, and stat editing by /tensura edit stat, so those are not
 * duplicated here. Requires permission level 2 (ops / cheats enabled).
 *
 *   config set|get|list|all <true|false|default>
 *   prodigy reset|xp <n>|level <n>|points <n> [player]
 *   oresense reset|unlock [player]
 */
public final class TensuraAgricultureCommand {
    private TensuraAgricultureCommand() {}

    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("tensuraagriculture")
                .requires(src -> src.hasPermission(2))
                .executes(TensuraAgricultureCommand::usage);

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

        root.then(Commands.literal("race")
                .then(Commands.literal("trial")
                        .executes(ctx -> raceTrial(ctx,
                                (ServerPlayer) ctx.getSource().getEntityOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> raceTrial(ctx,
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.argument("stage", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            for (com.example.tensuraagriculture.race.PlantStage s
                                    : com.example.tensuraagriculture.race.PlantStage.values()) {
                                if (s.path().startsWith(b.getRemaining().toLowerCase(Locale.ROOT))) {
                                    b.suggest(s.path());
                                }
                            }
                            return b.buildFuture();
                        })
                        .executes(ctx -> raceSet(ctx,
                                StringArgumentType.getString(ctx, "stage"),
                                (ServerPlayer) ctx.getSource().getEntityOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> raceSet(ctx,
                                        StringArgumentType.getString(ctx, "stage"),
                                        EntityArgument.getPlayer(ctx, "player"))))));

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
                        .executes(TensuraAgricultureCommand::configList))
                .then(Commands.literal("all")
                        .then(Commands.argument("value", StringArgumentType.word())
                                .suggests((ctx, b) -> {
                                    for (String v : List.of("true", "false", "default")) {
                                        if (v.startsWith(b.getRemaining().toLowerCase(Locale.ROOT))) {
                                            b.suggest(v);
                                        }
                                    }
                                    return b.buildFuture();
                                })
                                .executes(ctx -> configAll(ctx,
                                        StringArgumentType.getString(ctx, "value"))))));

        event.getDispatcher().register(root);
    }

    private static int usage(CommandContext<CommandSourceStack> ctx) {
        feedback(ctx, "Subcommands: config set|get|list|all <true|false|default> | "
                + "prodigy reset|xp|level|points [player] | "
                + "oresense reset|unlock [player] | "
                + "race <stage|trial> [player]");
        return 0;
    }

    private static int raceSet(CommandContext<CommandSourceStack> ctx, String stageName,
            Player player) {
        var stage = com.example.tensuraagriculture.race.PlantStage
                .byPath(stageName.toLowerCase(Locale.ROOT));
        if (stage == null) {
            ctx.getSource().sendFailure(Component.literal(
                    "Unknown plant stage '" + stageName + "' (sproutling|saplingkin|treant|elder_treant|yggdrasilian)"));
            return 0;
        }
        var race = com.example.tensuraagriculture.race.PlantRaces.race(stage);
        if (race == null) {
            ctx.getSource().sendFailure(Component.literal("Plant race not registered"));
            return 0;
        }
        io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(player).setRace(race, false);
        if (race instanceof io.github.manasmods.tensura.race.TensuraRace tensuraRace) {
            tensuraRace.resetExistenceData(player);
        }
        feedback(ctx, player.getName().getString() + " is now " + race.getName().getString());
        return 1;
    }

    private static int raceTrial(CommandContext<CommandSourceStack> ctx, Player player) {
        com.example.tensuraagriculture.race.PlantRaceData.setSoloTrial(player, true);
        feedback(ctx, "Solo trial flag set for " + player.getName().getString()
                + " (consumed on Yggdrasilian evolution)");
        return 1;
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
        com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(player, false);
        feedback(ctx, player.getName().getString()
                + "'s Prodigy data was reset (Hard Lessons, XP, levels, tree progress).");
        return 1;
    }

    private static int prodigyXp(CommandContext<CommandSourceStack> ctx, int amount, Player player) {
        ProdigyData.addXp(player, amount);
        com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(player, false);
        feedback(ctx, player.getName().getString() + " gained " + amount
                + " Prodigy XP (total " + (long) ProdigyData.getXp(player) + ").");
        return 1;
    }

    private static int prodigyLevel(CommandContext<CommandSourceStack> ctx, int level, Player player) {
        ProdigyData.setLevel(player, level);
        ProdigyData.setXp(player, level * (double) Config.prodigyXpPerLevel());
        com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(player, false);
        feedback(ctx, player.getName().getString() + "'s Prodigy level set to " + level
                + " (" + ProdigyData.pointsAvailable(player) + " points available).");
        return 1;
    }

    private static int prodigyPoints(CommandContext<CommandSourceStack> ctx, int points,
            Player player) {
        // Points are derived (level - spent); adjust the level to yield the
        // requested available points, capped at the level ceiling. XP must
        // be set too — addXp() recomputes level from XP and would undo this.
        int spent = ProdigyData.spentPoints(player);
        int level = Math.min(com.example.tensuraagriculture.skill.prodigy.ProdigyTree.maxLevel(),
                points + spent);
        ProdigyData.setLevel(player, level);
        ProdigyData.setXp(player, level * (double) Config.prodigyXpPerLevel());
        com.example.tensuraagriculture.network.ProdigyNetwork.sendXpHud(player, false);
        feedback(ctx, player.getName().getString() + " now has " + points
                + " Prodigy skill points available.");
        return 1;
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
        Config.saveConfig();
        // Recipe conditions (ours and Mystical Agriculture's crop conditions)
        // are only re-evaluated on a datapack reload — trigger the same
        // reload /reload does so toggles take effect in one step. Pass the
        // currently selected packs or every optional datapack gets disabled.
        net.minecraft.server.commands.ReloadCommand.reloadPacks(
                new java.util.ArrayList<>(ctx.getSource().getServer()
                        .getPackRepository().getSelectedIds()),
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

    /**
     * Sets every feature toggle at once — "true"/"false" force a state,
     * "default" restores each key's spec default. Applies the crop config
     * and reloads packs once either way.
     */
    private static int configAll(CommandContext<CommandSourceStack> ctx, String value) {
        String mode = value.toLowerCase(Locale.ROOT);
        if (!mode.equals("true") && !mode.equals("false") && !mode.equals("default")) {
            feedback(ctx, "Value must be true, false or default.");
            return 0;
        }
        int count = 0;
        for (String key : Config.featureKeys()) {
            boolean target = mode.equals("default")
                    ? Boolean.TRUE.equals(Config.featureDefault(key))
                    : Boolean.parseBoolean(mode);
            if (Config.setFeatureEnabled(key, target)) {
                count++;
            }
        }
        TensuraCrops.applyConfig();
        Config.saveConfig();
        net.minecraft.server.commands.ReloadCommand.reloadPacks(
                new java.util.ArrayList<>(ctx.getSource().getServer()
                        .getPackRepository().getSelectedIds()),
                ctx.getSource());
        feedback(ctx, "All " + count + " features set to " + mode
                + (mode.equals("default") ? " (spec defaults)" : "")
                + " — saved to config; datapack reload started.");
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
