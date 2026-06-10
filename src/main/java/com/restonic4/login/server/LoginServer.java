package com.restonic4.login.server;

import com.restonic4.login.Constants;
import com.restonic4.login.commands.ResetPasswordCommand;
import com.restonic4.login.network.NetworkManager;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public class LoginServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        Constants.LOG.info("LoginMod server initializing");
        ServerEvents.init();
        NetworkManager.registerServerHandlers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            ResetPasswordCommand.register(dispatcher);
        });
    }
}
