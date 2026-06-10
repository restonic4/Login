package com.restonic4.login.client;

import net.fabricmc.api.ClientModInitializer;

public class LoginClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPacketHandler.init();
    }
}
