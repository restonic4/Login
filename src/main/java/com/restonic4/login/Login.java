package com.restonic4.login;

import com.restonic4.login.commands.ResetPasswordCommand;
import com.restonic4.login.network.NetworkManager;
import com.restonic4.login.server.ServerEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.resources.ResourceLocation;

public class Login implements ModInitializer {
    @Override
    public void onInitialize() {
        Constants.LOG.info("Login Mod initializing");
    }

    public static ResourceLocation id(String id) {
        return new ResourceLocation(Constants.MOD_ID, id);
    }
}