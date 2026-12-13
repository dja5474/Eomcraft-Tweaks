package com.eomcraft.tweaks.level;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class LevelCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
            .register(
                (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                        "eomlevel"
                                    )
                                    .requires(s -> s.hasPermission(2)))
                                .then(
                                    ((LiteralArgumentBuilder)Commands.literal("get")
                                            .executes(c -> get((CommandSourceStack)c.getSource(), ((CommandSourceStack)c.getSource()).getPlayerOrException())))
                                        .then(
                                            Commands.argument("player", EntityArgument.player())
                                                .executes(c -> get((CommandSourceStack)c.getSource(), EntityArgument.getPlayer(c, "player")))
                                        )
                                ))
                            .then(
                                Commands.literal("set")
                                    .then(
                                        Commands.argument("player", EntityArgument.player())
                                            .then(Commands.argument("level", IntegerArgumentType.integer(1)).executes(c -> {
                                                ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                                PlayerLevels.setLevel(p, IntegerArgumentType.getInteger(c, "level"));
                                                return get((CommandSourceStack)c.getSource(), p);
                                            }))
                                    )
                            ))
                        .then(
                            Commands.literal("addxp")
                                .then(
                                    Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                            PlayerLevels.addXp(p, IntegerArgumentType.getInteger(c, "amount"));
                                            return get((CommandSourceStack)c.getSource(), p);
                                        }))
                                )
                        ))
                    .then(
                        Commands.literal("resetstats")
                            .then(
                                Commands.argument("player", EntityArgument.player())
                                    .executes(
                                        c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                            PlayerLevels.resetStats(p);
                                            ((CommandSourceStack)c.getSource())
                                                .sendSuccess(
                                                    () -> Component.translatable(
                                                        "command.eomcraft_tweaks.stats_reset", new Object[]{p.getDisplayName(), PlayerLevels.unspentPoints(p)}
                                                    ),
                                                    true
                                                );
                                            return 1;
                                        }
                                    )
                            )
                    )
            );
    }

    private static int get(CommandSourceStack source, ServerPlayer player) {
        int level = PlayerLevels.getLevel(player);
        source.sendSuccess(
            () -> Component.translatable(
                "command.eomcraft_tweaks.level", new Object[]{player.getDisplayName(), level, PlayerLevels.getXp(player), PlayerLevels.xpToNext(level)}
            ),
            false
        );
        return level;
    }

    private LevelCommand() {
    }
}
