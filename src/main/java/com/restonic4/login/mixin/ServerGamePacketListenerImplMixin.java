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

    // In MojMap 1.20.1, this field tracks how long the player has been above ground
    // without sending valid movement packets. When it exceeds 80, player gets kicked.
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

    /**
     * Reset the flying check counter for unauthenticated players in limbo.
     * The player floats at Y=100 in the void dimension with no ground below,
     * which triggers the vanilla anti-cheat after ~4 seconds (80 ticks).
     */
    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void login$onMovePlayer(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (AuthManager.isInLimbo(player)) {
            this.aboveGroundTickCount = 0;
        }
    }
}