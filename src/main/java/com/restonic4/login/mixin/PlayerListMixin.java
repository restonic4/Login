package com.restonic4.login.mixin;

import com.restonic4.login.server.LimboHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlayerList.class)
public class PlayerListMixin {
    @Redirect(
            method = "load",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/PlayerDataStorage;load(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/nbt/CompoundTag;"
            )
    )
    private CompoundTag redirectLoadPlayerData(PlayerDataStorage storage, Player player) {
        CompoundTag tag = storage.load(player);
        if (tag == null) {
            tag = new CompoundTag();
        }

        String currentDim = tag.contains("Dimension") ? tag.getString("Dimension") : "minecraft:overworld";

        if (!currentDim.equals(LimboHelper.LIMBO_DIMENSION)) {
            // Normal login: player is coming from a regular dimension.
            // Save their current position as the "original" position for later restoration.
            LimboHelper.saveData(player, tag);
        } else {
            // Crash recovery: player is already in limbo (server crashed or they disconnected
            // while unauthenticated). Their original position was persisted in ServerAuthData.
            // Load it back into memory so teleportBack() works after authentication.
            LimboHelper.loadDataFromAuthData(player);
        }

        // Always apply limbo tag so the player spawns in limbo for authentication.
        // The original position is safely stored in ServerAuthData for restoration.
        LimboHelper.applyLimboTag(tag, player);

        return tag;
    }
}