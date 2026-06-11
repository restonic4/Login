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

    @Shadow private int aboveGroundTickCount;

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

    @Inject(method = "handleInteract", at = @At("HEAD"), cancellable = true)
    private void login$onInteract(ServerboundInteractPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
    private void login$onContainerClick(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleContainerClose", at = @At("HEAD"), cancellable = true)
    private void login$onContainerClose(ServerboundContainerClosePacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
    private void login$onCreativeSlot(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        if (!AuthManager.isAuthenticated(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void login$onMovePlayer(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (AuthManager.isInLimbo(player)) {
            this.aboveGroundTickCount = 0;
        }
    }
}