package com.restonic4.login.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

public class ServerAuthData extends SavedData {
    private CompoundTag players = new CompoundTag();

    public static ServerAuthData load(CompoundTag tag) {
        ServerAuthData data = new ServerAuthData();
        data.players = tag.getCompound("players");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("players", players);
        return tag;
    }

    public CompoundTag getOrCreatePlayer(UUID uuid) {
        String key = uuid.toString();
        if (!players.contains(key)) {
            players.put(key, new CompoundTag());
        }
        return players.getCompound(key);
    }

    public void setPlayer(UUID uuid, CompoundTag tag) {
        players.put(uuid.toString(), tag);
        setDirty();
    }

    public static ServerAuthData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                ServerAuthData::load, ServerAuthData::new, "login_auth_data"
        );
    }
}