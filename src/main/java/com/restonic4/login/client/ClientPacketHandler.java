package com.restonic4.login.client;

import com.restonic4.login.network.PacketIds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@Environment(EnvType.CLIENT)
public class ClientPacketHandler {
    public static void init() {
        // Respond to server handshake with ack
        ClientPlayNetworking.registerGlobalReceiver(PacketIds.HANDSHAKE, (client, handler, buf, responseSender) -> {
            client.execute(() -> {
                // Send ack back to server
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                        PacketIds.HANDSHAKE_ACK,
                        new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer())
                );
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(PacketIds.OPEN_LOGIN, (client, handler, buf, responseSender) -> {
            client.execute(() -> {
                if (!(client.screen instanceof LoginScreen)) {
                    client.setScreen(new LoginScreen());
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(PacketIds.OPEN_CREATE_PASSWORD, (client, handler, buf, responseSender) -> {
            client.execute(() -> {
                if (!(client.screen instanceof CreatePasswordScreen)) {
                    client.setScreen(new CreatePasswordScreen());
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(PacketIds.AUTH_RESULT, (client, handler, buf, responseSender) -> {
            boolean success = buf.readBoolean();
            Component message = buf.readComponent();
            client.execute(() -> {
                if (success) {
                    client.setScreen(null);
                } else {
                    Screen screen = client.screen;
                    if (screen instanceof LoginScreen login) {
                        login.showError(message);
                    } else if (screen instanceof CreatePasswordScreen create) {
                        create.showError(message);
                    }
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(PacketIds.KICK, (client, handler, buf, responseSender) -> {
            Component reason = buf.readComponent();
            client.execute(() -> {
                if (client.getConnection() != null && client.getConnection().getConnection() != null) {
                    client.getConnection().getConnection().disconnect(reason);
                }
            });
        });
    }
}