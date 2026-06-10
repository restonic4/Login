package com.restonic4.login.mixin;

import com.restonic4.login.server.AuthManager;
import com.restonic4.login.server.ServerAuthData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLoginPacketListenerImpl.class)
public class ServerLoginPacketListenerImplMixin {

    @Inject(
            method = "placeNewPlayer",
            at = @At("HEAD")
    )
    private void login$onPlaceNewPlayerHead(ServerPlayer player, CallbackInfo ci) {
        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(player.getUUID());

        // ONLY save if we don't already have a pending return location
        if (!playerData.contains("saved_location")) {
            CompoundTag loc = new CompoundTag();
            loc.putString("dimension", player.level().dimension().location().toString());
            loc.putDouble("x", player.getX());
            loc.putDouble("y", player.getY());
            loc.putDouble("z", player.getZ());
            loc.putFloat("yaw", player.getYRot());
            loc.putFloat("pitch", player.getXRot());
            playerData.put("saved_location", loc);
            data.setPlayer(player.getUUID(), playerData);
        }

        // Force player into limbo dimension before any packets are sent
        ServerLevel limbo = player.getServer().getLevel(AuthManager.LIMBO);
        if (limbo != null) {
            ((EntityAccessor) player).setLevel(limbo);
            player.setPos(0.5, 100, 0.5);
        }
    }

    @Inject(
            method = "placeNewPlayer",
            at = @At("TAIL")
    )
    private void login$onPlaceNewPlayerTail(ServerPlayer player, CallbackInfo ci) {
        // Delay handshake to let Fabric networking finish play channel negotiation
        player.getServer().execute(() -> {
            AuthManager.onPlayerJoinPostSpawn(player);
        });
    }
}