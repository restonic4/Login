package com.restonic4.login.server;

import com.restonic4.login.Constants;
import com.restonic4.login.network.NetworkManager;
import com.restonic4.login.network.PacketIds;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class AuthManager {
    public enum AuthState { NONE, PENDING_HANDSHAKE, LIMBO, AUTHENTICATED }

    private static final Map<UUID, AuthState> STATES = new HashMap<>();
    private static final Map<UUID, Integer> GRACE_TIMERS = new HashMap<>();
    private static final int GRACE_TICKS = 200; // 10 seconds
    private static final int MAX_ATTEMPTS = 5;
    private static final long BAN_DURATION_MS = 5L * 60L * 1000L; // 5 minutes

    public static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, Constants.id("limbo"));

    public static void onPlayerJoinPostSpawn(ServerPlayer player) {
        UUID uuid = player.getUUID();

        // Check ban
        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(uuid);
        long banUntil = playerData.getLong("ban_until");
        if (System.currentTimeMillis() < banUntil) {
            long minutesLeft = (banUntil - System.currentTimeMillis()) / 60000L + 1;
            player.connection.disconnect(Component.translatable("login.kick.banned", minutesLeft));
            return;
        }

        STATES.put(uuid, AuthState.PENDING_HANDSHAKE);
        GRACE_TIMERS.put(uuid, GRACE_TICKS);

        // Send handshake
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, PacketIds.HANDSHAKE, NetworkManager.buf());
    }

    public static void onHandshakeAck(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (STATES.get(uuid) != AuthState.PENDING_HANDSHAKE) return;

        GRACE_TIMERS.remove(uuid);
        STATES.put(uuid, AuthState.LIMBO);

        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(uuid);
        boolean hasPassword = playerData.getBoolean("has_password");

        if (hasPassword) {
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, PacketIds.OPEN_LOGIN, NetworkManager.buf());
        } else {
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, PacketIds.OPEN_CREATE_PASSWORD, NetworkManager.buf());
        }
    }

    public static void authenticate(ServerPlayer player, String password) {
        UUID uuid = player.getUUID();
        if (STATES.get(uuid) != AuthState.LIMBO) return;

        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(uuid);

        if (!playerData.getBoolean("has_password")) {
            sendAuthResult(player, false, Component.translatable("login.message.error"));
            return;
        }

        String salt = playerData.getString("salt");
        String hash = playerData.getString("password_hash");
        String inputHash = hashPassword(password, salt);

        if (inputHash.equals(hash)) {
            playerData.putInt("failed_attempts", 0);
            data.setPlayer(uuid, playerData);

            STATES.put(uuid, AuthState.AUTHENTICATED);
            sendAuthResult(player, true, Component.translatable("login.message.success"));
            returnToOriginalLocation(player);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4, false, false, true));
        } else {
            int attempts = playerData.getInt("failed_attempts") + 1;
            playerData.putInt("failed_attempts", attempts);

            if (attempts >= MAX_ATTEMPTS) {
                long banUntil = System.currentTimeMillis() + BAN_DURATION_MS;
                playerData.putLong("ban_until", banUntil);
                data.setPlayer(uuid, playerData);
                sendAuthResult(player, false, Component.translatable("login.kick.banned", 5));
                player.connection.disconnect(Component.translatable("login.kick.banned", 5));
            } else {
                data.setPlayer(uuid, playerData);
                sendAuthResult(player, false, Component.translatable("login.message.fail", MAX_ATTEMPTS - attempts));
            }
        }
    }

    public static void createPassword(ServerPlayer player, String password, String confirm) {
        UUID uuid = player.getUUID();
        if (STATES.get(uuid) != AuthState.LIMBO) return;

        if (!password.equals(confirm)) {
            sendAuthResult(player, false, Component.translatable("login.message.mismatch"));
            return;
        }

        if (password.length() < 4) {
            sendAuthResult(player, false, Component.translatable("login.message.too_short"));
            return;
        }

        String salt = generateSalt();
        String hash = hashPassword(password, salt);

        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(uuid);
        playerData.putString("salt", salt);
        playerData.putString("password_hash", hash);
        playerData.putBoolean("has_password", true);
        playerData.putInt("failed_attempts", 0);
        data.setPlayer(uuid, playerData);

        STATES.put(uuid, AuthState.AUTHENTICATED);
        sendAuthResult(player, true, Component.translatable("login.message.success"));
        returnToOriginalLocation(player);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4, false, false, true));
    }

    public static void resetPassword(ServerPlayer target) {
        ServerAuthData data = ServerAuthData.get(target.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(target.getUUID());
        playerData.putBoolean("has_password", false);
        playerData.putString("password_hash", "");
        playerData.putString("salt", "");
        playerData.putInt("failed_attempts", 0);
        playerData.putLong("ban_until", 0);
        data.setPlayer(target.getUUID(), playerData);

        STATES.remove(target.getUUID());
    }

    public static boolean isAuthenticated(ServerPlayer player) {
        return STATES.getOrDefault(player.getUUID(), AuthState.NONE) == AuthState.AUTHENTICATED;
    }

    public static boolean isInLimbo(ServerPlayer player) {
        AuthState state = STATES.getOrDefault(player.getUUID(), AuthState.NONE);
        return state == AuthState.LIMBO || state == AuthState.PENDING_HANDSHAKE;
    }

    public static boolean isPending(ServerPlayer player) {
        return STATES.getOrDefault(player.getUUID(), AuthState.NONE) == AuthState.PENDING_HANDSHAKE;
    }

    public static void onPlayerLeave(ServerPlayer player) {
        UUID uuid = player.getUUID();
        STATES.remove(uuid);
        GRACE_TIMERS.remove(uuid);
    }

    public static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> it = GRACE_TIMERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            entry.setValue(entry.getValue() - 1);
            if (entry.getValue() <= 0) {
                UUID uuid = entry.getKey();
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player != null) {
                    player.connection.disconnect(Component.translatable("login.kick.grace_expired"));
                }
                it.remove();
                STATES.remove(uuid);
            }
        }

        // Enforce limbo containment
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (isInLimbo(player)) {
                if (player.level().dimension() != LIMBO) {
                    teleportToLimbo(player);
                }
                player.setDeltaMovement(0, 0, 0);
                player.fallDistance = 0;
                player.setInvulnerable(true);
            }
        }
    }

    private static void saveLocation(ServerPlayer player) {
        CompoundTag loc = new CompoundTag();
        loc.putString("dimension", player.level().dimension().location().toString());
        loc.putDouble("x", player.getX());
        loc.putDouble("y", player.getY());
        loc.putDouble("z", player.getZ());
        loc.putFloat("yaw", player.getYRot());
        loc.putFloat("pitch", player.getXRot());

        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(player.getUUID());
        playerData.put("saved_location", loc);
        data.setPlayer(player.getUUID(), playerData);
    }

    private static void returnToOriginalLocation(ServerPlayer player) {
        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(player.getUUID());

        if (playerData.contains("saved_location")) {
            CompoundTag loc = playerData.getCompound("saved_location");
            ResourceLocation dimId = new ResourceLocation(loc.getString("dimension"));
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimId);
            ServerLevel targetLevel = player.getServer().getLevel(dimension);
            if (targetLevel == null) targetLevel = player.getServer().overworld();

            double x = loc.getDouble("x");
            double y = loc.getDouble("y");
            double z = loc.getDouble("z");
            float yaw = loc.getFloat("yaw");
            float pitch = loc.getFloat("pitch");

            player.teleportTo(targetLevel, x, y, z, yaw, pitch);

            // CLEAR saved location only after successful return
            playerData.remove("saved_location");
            data.setPlayer(player.getUUID(), playerData);
        }
    }

    private static void teleportToLimbo(ServerPlayer player) {
        ServerLevel limbo = player.getServer().getLevel(LIMBO);
        if (limbo == null) return;
        player.teleportTo(limbo, 0.5, 100, 0.5, 0, 0);
    }

    private static void sendAuthResult(ServerPlayer player, boolean success, Component message) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(success);
        buf.writeComponent(message);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, PacketIds.AUTH_RESULT, buf);
    }

    private static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] bytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}