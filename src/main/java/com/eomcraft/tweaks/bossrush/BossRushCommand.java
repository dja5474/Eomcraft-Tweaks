package com.eomcraft.tweaks.bossrush;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "eomcraft_tweaks")
public final class BossRushCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher()
            .register(
                (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                        "bossrush"
                                    )
                                    .then(Commands.literal("leave").executes(ctx -> {
                                        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                        if (BossRushManager.get(player) == null) {
                                            return fail((CommandSourceStack)ctx.getSource(), "message.eomcraft_tweaks.bossrush.not_running");
                                        }

                                        BossRushManager.abort(player, Component.translatable("message.eomcraft_tweaks.bossrush.gave_up"));
                                        return 1;
                                    })))
                                .then(Commands.literal("next").executes(ctx -> {
                                    BossRushManager.startNow(((CommandSourceStack)ctx.getSource()).getPlayerOrException());
                                    return 1;
                                })))
                            .then(
                                ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("start").requires(s -> s.hasPermission(2)))
                                        .executes(
                                            ctx -> start((CommandSourceStack)ctx.getSource(), ((CommandSourceStack)ctx.getSource()).getPlayerOrException())
                                        ))
                                    .then(
                                        Commands.argument("player", EntityArgument.player())
                                            .executes(ctx -> start((CommandSourceStack)ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))
                                    )
                            ))
                        .then(((LiteralArgumentBuilder)Commands.literal("skip").requires(s -> s.hasPermission(2))).executes(ctx -> {
                            BossRushManager.skip(((CommandSourceStack)ctx.getSource()).getPlayerOrException());
                            return 1;
                        })))
                    .then(
                        ((LiteralArgumentBuilder)Commands.literal("time").requires(s -> s.hasPermission(2)))
                            .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 36000)).executes(ctx -> {
                                BossRushManager.setTime(
                                    ((CommandSourceStack)ctx.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "seconds")
                                );
                                return 1;
                            }))
                    )
            );
    }

    private static int start(CommandSourceStack source, ServerPlayer player) {
        Component reason = BossRushManager.cannotStart(player);
        if (reason != null) {
            source.sendFailure(reason);
            return 0;
        } else {
            return BossRushManager.start(player) ? 1 : 0;
        }
    }

    private static int fail(CommandSourceStack source, String key) {
        source.sendFailure(Component.translatable(key).withStyle(ChatFormatting.RED));
        return 0;
    }

    private BossRushCommand() {
    }
}
