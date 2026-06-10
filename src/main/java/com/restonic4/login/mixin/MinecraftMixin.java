package com.restonic4.login.mixin;

import com.restonic4.login.client.CreatePasswordScreen;
import com.restonic4.login.client.LoginScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow @Nullable
    public Screen screen;

    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void login$onHandleKeybinds(CallbackInfo ci) {
        if (screen instanceof LoginScreen || screen instanceof CreatePasswordScreen) {
            ci.cancel();
        }
    }

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void login$onSetScreen(@Nullable Screen newScreen, CallbackInfo ci) {
        if (this.screen instanceof LoginScreen || this.screen instanceof CreatePasswordScreen) {
            if (newScreen == null || newScreen instanceof LoginScreen || newScreen instanceof CreatePasswordScreen) {
                return;
            }
            // Allow disconnect screen
            String className = newScreen.getClass().getName();
            if (className.contains("Disconnect") || className.contains("Error")) {
                return;
            }
            ci.cancel();
        }
    }
}