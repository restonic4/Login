package com.restonic4.login.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.restonic4.login.server.AuthManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ResetPasswordCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("login")
                        .then(Commands.literal("reset")
                                .requires(source -> {
                                    if (source.getEntity() instanceof ServerPlayer player) {
                                        return AuthManager.isAuthenticated(player) && player.hasPermissions(2);
                                    }
                                    return source.hasPermission(2);
                                })
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(context -> {
                                            ServerPlayer target = EntityArgument.getPlayer(context, "target");
                                            AuthManager.resetPassword(target);

                                            context.getSource().sendSuccess(
                                                    () -> Component.translatable("commands.login.reset.success", target.getDisplayName()),
                                                    true
                                            );

                                            target.connection.disconnect(Component.translatable("login.kick.password_reset"));
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("data")
                                .executes(context -> {
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Auth: " + AuthManager.isAuthenticated(context.getSource().getPlayer())),
                                            true
                                    );

                                    return 1;
                                })
                        )
        );
    }
}