package com.restonic4.login.network;

import com.restonic4.login.server.AuthManager;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;

public class NetworkManager {
    public static void registerServerHandlers() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
            return;
        }

        ServerPlayNetworking.registerGlobalReceiver(PacketIds.HANDSHAKE_ACK, (server, player, handler, buf, responseSender) -> {
            server.execute(() -> AuthManager.onHandshakeAck(player));
        });

        ServerPlayNetworking.registerGlobalReceiver(PacketIds.LOGIN_ATTEMPT, (server, player, handler, buf, responseSender) -> {
            String password = buf.readUtf(128);
            server.execute(() -> AuthManager.authenticate(player, password));
        });

        ServerPlayNetworking.registerGlobalReceiver(PacketIds.CREATE_PASSWORD, (server, player, handler, buf, responseSender) -> {
            String password = buf.readUtf(128);
            String confirm = buf.readUtf(128);
            server.execute(() -> AuthManager.createPassword(player, password, confirm));
        });
    }

    public static FriendlyByteBuf buf() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }
}