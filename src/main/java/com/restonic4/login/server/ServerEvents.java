package com.restonic4.login.server;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class ServerEvents {
    public static void init() {

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            server.execute(() -> AuthManager.onPlayerJoin(handler.getPlayer()));
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            AuthManager.onPlayerLeave(handler.getPlayer());
        });

        ServerTickEvents.END_SERVER_TICK.register(AuthManager::tick);
    }
}