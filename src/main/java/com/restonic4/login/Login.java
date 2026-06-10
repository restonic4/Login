package com.restonic4.login;

import com.restonic4.login.commands.ResetPasswordCommand;
import com.restonic4.login.network.NetworkManager;
import com.restonic4.login.server.ServerEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public class Login implements ModInitializer {
    @Override
    public void onInitialize() {
        Constants.LOG.info("Login Mod initializing");
    }
}