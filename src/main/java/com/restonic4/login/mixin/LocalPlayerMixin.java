package com.restonic4.login.mixin;

import com.restonic4.login.client.CreatePasswordScreen;
import com.restonic4.login.client.LoginScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void login$onTick(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof LoginScreen || mc.screen instanceof CreatePasswordScreen) {
            player.input.up = false;
            player.input.down = false;
            player.input.left = false;
            player.input.right = false;
            player.input.jumping = false;
            player.input.shiftKeyDown = false;
            player.input.forwardImpulse = 0;
            player.input.leftImpulse = 0;
            player.setDeltaMovement(0, 0, 0);
        }
    }
}