package com.restonic4.login.mixin;

import com.restonic4.login.client.CreatePasswordScreen;
import com.restonic4.login.client.LoginScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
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
            // Allow null (screen close on auth success)
            if (newScreen == null) {
                return;
            }
            // Allow same-type screen swaps
            if (newScreen instanceof LoginScreen || newScreen instanceof CreatePasswordScreen) {
                return;
            }
            // Allow disconnect screens (connection lost, kicked, etc)
            if (newScreen instanceof DisconnectedScreen) {
                return;
            }
            // Allow returning to title screen (after disconnect)
            if (newScreen instanceof TitleScreen || newScreen instanceof JoinMultiplayerScreen) {
                return;
            }
            // Block everything else
            ci.cancel();
        }
    }
}