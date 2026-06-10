package com.restonic4.login.mixin;

import com.restonic4.login.server.AuthManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "getPermissionLevel", at = @At("HEAD"), cancellable = true)
    private void login$onGetPermissionLevel(CallbackInfoReturnable<Integer> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (!AuthManager.isAuthenticated(player)) {
            cir.setReturnValue(0);
        }
    }
}