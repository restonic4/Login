package com.restonic4.login.mixin;

import com.restonic4.login.server.AuthManager;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleChatCommand", at = @At("HEAD"), cancellable = true)
    private void login$onChatCommand(ServerboundChatCommandPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleChat", at = @At("HEAD"), cancellable = true)
    private void login$onChat(ServerboundChatPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void login$onPlayerAction(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleUseItemOn", at = @At("HEAD"), cancellable = true)
    private void login$onUseItemOn(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleUseItem", at = @At("HEAD"), cancellable = true)
    private void login$onUseItem(ServerboundUseItemPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }
}