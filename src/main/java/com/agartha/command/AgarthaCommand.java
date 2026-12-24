package com.agartha.command;

import com.agartha.transition.AgarthaTransition;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class AgarthaCommand {
    private AgarthaCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("agartha")
                .then(Commands.literal("echo").executes(context ->
                    com.agartha.exploration.EchoStations.notes(context.getSource().getPlayerOrException())))
                .then(Commands.literal("quests").executes(context -> {
                    ServerPlayer player=context.getSource().getPlayerOrException();
                    int result=com.agartha.worldgen.Hearth.journal(player);
                    if(com.agartha.lower.LowerQuest.oldComplete(player)&&!com.agartha.lower.LowerQuest.allComplete(player)) com.agartha.lower.LowerQuest.journal(player);
                    if(com.agartha.lower.LowerQuest.allComplete(player)) com.agartha.sun.SunRuntime.status(player);
                    com.agartha.worldgen.ExpeditionJournal.hint(player);
                    return result;
                }))
                .then(Commands.literal("supplies").executes(context -> com.agartha.lower.LowerQuest.supplyGuide(context.getSource().getPlayerOrException())))
                .then(Commands.literal("lower").executes(context -> com.agartha.lower.LowerQuest.journal(context.getSource().getPlayerOrException())))
                .then(Commands.literal("lower_enter").executes(context -> com.agartha.lower.LowerAgartha.enter(context.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("lower_exit").executes(context -> com.agartha.lower.LowerAgartha.exit(context.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("sun").executes(context -> com.agartha.sun.SunRuntime.status(context.getSource().getPlayerOrException()))
                    .then(Commands.literal("defend").executes(context -> com.agartha.sun.SunRuntime.defend(context.getSource().getPlayerOrException())))
                    .then(Commands.literal("festival").executes(context -> com.agartha.sun.SunRuntime.festival(context.getSource().getPlayerOrException())))
                    .then(Commands.literal("skald").executes(context -> com.agartha.sun.SunRuntime.enter(context.getSource().getPlayerOrException(),com.agartha.sun.SunBoss.Kind.SKALD)))
                    .then(Commands.literal("helion").executes(context -> com.agartha.sun.SunRuntime.enter(context.getSource().getPlayerOrException(),com.agartha.sun.SunBoss.Kind.HELION)))
                    .then(Commands.literal("nameless").executes(context -> com.agartha.sun.SunRuntime.enter(context.getSource().getPlayerOrException(),com.agartha.sun.SunBoss.Kind.NAMELESS)))
                    .then(Commands.literal("challenge").executes(context -> com.agartha.sun.SunRuntime.challenge(context.getSource().getPlayerOrException())))
                    .then(Commands.literal("leave").executes(context -> com.agartha.sun.SunRuntime.leave(context.getSource().getPlayerOrException())))
                )
                .then(Commands.literal("reputation").executes(context -> {
                    com.agartha.worldgen.ResidentEconomy.showReputation(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("frontier").executes(context ->
                    com.agartha.worldgen.FrontierGuide.list(context.getSource().getPlayerOrException()))
                    .then(Commands.literal("forest").executes(context ->
                        com.agartha.worldgen.FrontierGuide.point(context.getSource().getPlayerOrException(),com.agartha.worldgen.FrontierGuide.Destination.FOREST)))
                    .then(Commands.literal("caves").executes(context ->
                        com.agartha.worldgen.FrontierGuide.point(context.getSource().getPlayerOrException(),com.agartha.worldgen.FrontierGuide.Destination.CAVES)))
                    .then(Commands.literal("lake").executes(context ->
                        com.agartha.worldgen.FrontierGuide.point(context.getSource().getPlayerOrException(),com.agartha.worldgen.FrontierGuide.Destination.LAKE)))
                    .then(Commands.literal("fields").executes(context ->
                        com.agartha.worldgen.FrontierGuide.point(context.getSource().getPlayerOrException(),com.agartha.worldgen.FrontierGuide.Destination.FIELDS)))
                    .then(Commands.literal("islands").executes(context ->
                        com.agartha.worldgen.FrontierGuide.point(context.getSource().getPlayerOrException(),com.agartha.worldgen.FrontierGuide.Destination.ISLANDS)))
                    .then(Commands.literal("city").executes(context ->
                        com.agartha.worldgen.FrontierGuide.point(context.getSource().getPlayerOrException(),com.agartha.worldgen.FrontierGuide.Destination.CITY)))
                )
                .then(Commands.literal("expedition").executes(context ->
                    com.agartha.worldgen.ExpeditionJournal.read(context.getSource().getPlayerOrException())))
                .then(Commands.literal("archive").executes(context ->
                    com.agartha.worldgen.Archive.read(context.getSource().getPlayerOrException())))
                .then(
                    Commands.literal("travel")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(context -> travel(context.getSource()))
                )
                .then(
                    Commands.literal("return")
                        .executes(context -> returnPlayer(context.getSource()))
                )
        );
    }

    private static int travel(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return AgarthaTransition.travel(player, false) ? 1 : 0;
    }

    private static int returnPlayer(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player=source.getPlayerOrException();
        if(player.level().dimension().equals(com.agartha.sun.SunArena.LEVEL))
            return com.agartha.sun.SunRuntime.leave(player);
        if(player.level().dimension().equals(com.agartha.lower.LowerAgartha.LOWER_LEVEL))
            return com.agartha.lower.LowerAgartha.exit(player) ? 1 : 0;
        return AgarthaTransition.travel(player, true) ? 1 : 0;
    }
}
