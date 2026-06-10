package com.restonic4.login.server;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class ServerEvents {
    public static void init() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
            return;
        }

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            AuthManager.onPlayerLeave(handler.getPlayer());
        });

        ServerTickEvents.END_SERVER_TICK.register(AuthManager::tick);
    }
}