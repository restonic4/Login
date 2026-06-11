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
            LimboHelper.saveData(player, tag);
        } else {
            LimboHelper.loadDataFromAuthData(player);
        }

        LimboHelper.applyLimboTag(tag, player);

        return tag;
    }
}