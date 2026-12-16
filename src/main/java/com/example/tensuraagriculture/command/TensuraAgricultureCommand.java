package com.example.tensuraagriculture.command;

import java.util.List;
import java.util.Locale;

import com.example.tensuraagriculture.Config;
import com.example.tensuraagriculture.LifeBottleItem;
import com.example.tensuraagriculture.ModItems;
import com.example.tensuraagriculture.TensuraCrops;
import com.example.tensuraagriculture.ore.OreSenseData;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /tensuraagriculture — admin/testing commands for the mod's systems.
 * Requires permission level 2 (ops / cheats enabled).
 */
public final class TensuraAgricultureCommand {
    private TensuraAgricultureCommand() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tensuraagriculture")
                .requires(src -> src.hasPermission(2))
                .executes(TensuraAgricultureCommand::usage)

                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            TensuraCrops.applyConfig();
                            feedback(ctx, "Tensura Agriculture config re-applied.");
                            return 1;
                        }))

                .then(Commands.literal("boost")
                        .then(Commands.argument("stat", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        List.of("ep", "magicule", "aura"), b))
                                .executes(ctx -> boost(ctx,
                                        StringArgumentType.getString(ctx, "stat"),
                                        (ServerPlayer) ctx.getSource().getEntityOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> boost(ctx,
                                                StringArgumentType.getString(ctx, "stat"),
                                                EntityArgument.getPlayer(ctx, "player"))))))

                .then(Commands.literal("bottle")
                        .then(Commands.literal("fill")
                                .executes(ctx -> fillBottle(ctx,
                                        (ServerPlayer) ctx.getSource().getEntityOrException()))))

                .then(Commands.literal("oresense")
                        .then(Commands.literal("reset")
                                .executes(ctx -> oreSense(ctx,
                                        (ServerPlayer) ctx.getSource().getEntityOrException(),
                                        true))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> oreSense(ctx,
                                                EntityArgument.getPlayer(ctx, "player"), true))))
                        .then(Commands.literal("unlock")
                                .executes(ctx -> oreSense(ctx,
                                        (ServerPlayer) ctx.getSource().getEntityOrException(),
                                        false))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> oreSense(ctx,
                                                EntityArgument.getPlayer(ctx, "player"), false)))))

                .then(Commands.literal("prodigy")
                        .then(Commands.literal("reset")
                                .executes(ctx -> prodigy(ctx,
                                        (ServerPlayer) ctx.getSource().getEntityOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> prodigy(ctx,
                                                EntityArgument.getPlayer(ctx, "player")))))));
    }

    private static int usage(CommandContext<CommandSourceStack> ctx) {
        feedback(ctx, "Subcommands: reload | boost <ep|magicule|aura> [player] | "
                + "bottle fill | oresense reset|unlock [player] | prodigy reset [player]");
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

    private static int fillBottle(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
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
                feedback(ctx, "Bottle filled (free — no EP cost).");
                return 1;
            }
        }
        feedback(ctx, "Hold an empty Hihi'Irokane Bottle in either hand.");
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

    private static int prodigy(CommandContext<CommandSourceStack> ctx, Player player) {
        com.example.tensuraagriculture.prodigy.ProdigyData.reset(player);
        feedback(ctx, player.getName().getString()
                + "'s Prodigy data was reset (Hard Lessons, tree progress).");
        return 1;
    }

    private static void feedback(CommandContext<CommandSourceStack> ctx, String message) {
        ctx.getSource().sendSuccess(() -> Component.literal(message), false);
    }
}
