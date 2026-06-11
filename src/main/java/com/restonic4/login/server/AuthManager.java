package com.restonic4.login.server;

import com.restonic4.login.Constants;
import com.restonic4.login.network.PacketIds;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
    private static final int GRACE_TICKS = 200; // 10 seconds at 20 tps
    private static final int MAX_ATTEMPTS = 5;
    private static final long BAN_DURATION_MS = 5L * 60L * 1000L; // 5 minutes

    public static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, Constants.id("limbo"));

    /**
     * Called when a player finishes joining (spawn packets sent, PLAY state reached).
     * We use ServerPlayConnectionEvents.JOIN which fires after the player is fully in-game.
     */
    public static void onPlayerJoin(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.getServer();
        if (server == null) return;

        // Check ban first
        ServerAuthData data = ServerAuthData.get(server);
        CompoundTag playerData = data.getOrCreatePlayer(uuid);
        long banUntil = playerData.getLong("ban_until");
        if (System.currentTimeMillis() < banUntil) {
            long minutesLeft = (banUntil - System.currentTimeMillis()) / 60000L + 1;
            player.connection.disconnect(Component.translatable("login.kick.banned", minutesLeft));
            return;
        }

        // Set state and start grace timer
        STATES.put(uuid, AuthState.PENDING_HANDSHAKE);
        GRACE_TIMERS.put(uuid, GRACE_TICKS);

        // Send handshake packet to client
        ServerPlayNetworking.send(player, PacketIds.HANDSHAKE, buf());

        if (player.level().dimension().location().toString().equals(LimboHelper.LIMBO_DIMENSION)) {
            LimboHelper.generateStructureIfNeeded((ServerLevel) player.level());
        }
    }

    /**
     * Called when client responds to handshake.
     */
    public static void onHandshakeAck(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (STATES.get(uuid) != AuthState.PENDING_HANDSHAKE) return;

        GRACE_TIMERS.remove(uuid);
        STATES.put(uuid, AuthState.LIMBO);

        ServerAuthData data = ServerAuthData.get(player.getServer());
        CompoundTag playerData = data.getOrCreatePlayer(uuid);
        boolean hasPassword = playerData.getBoolean("has_password");

        if (hasPassword) {
           ServerPlayNetworking.send(player, PacketIds.OPEN_LOGIN, buf());
        } else {
            ServerPlayNetworking.send(player, PacketIds.OPEN_CREATE_PASSWORD, buf());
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
            LimboHelper.teleportBack(player);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4, false, false, true));
            resetState(player);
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
        LimboHelper.teleportBack(player);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4, false, false, true));
        resetState(player);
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
        AuthState state = STATES.getOrDefault(uuid, AuthState.NONE);

        // If player leaves while NOT authenticated, keep their saved location
        // so they return there next time. If authenticated, clear it.
        if (state == AuthState.AUTHENTICATED) {
            ServerAuthData data = ServerAuthData.get(player.getServer());
            CompoundTag playerData = data.getOrCreatePlayer(uuid);
            playerData.remove("saved_location");
            data.setPlayer(uuid, playerData);
        }

        STATES.remove(uuid);
        GRACE_TIMERS.remove(uuid);
    }

    public static void tick(MinecraftServer server) {
        // Process grace timers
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
                // Force into limbo dimension if not already there
                if (player.level().dimension() != LIMBO) {
                    player.connection.disconnect(Component.translatable("login.message.error"));
                }
                // Lock player in place
                player.setDeltaMovement(0, 0, 0);
                player.fallDistance = 0;
                player.setInvulnerable(true);
                player.setOnGround(true);
                // Allow flying to prevent anti-cheat kick while floating in void
                player.getAbilities().flying = true;
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
            }
        }
    }

    private static void resetState(ServerPlayer player) {
        player.setInvulnerable(false);
        player.getAbilities().flying = false;
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().invulnerable = false;
        }
        player.onUpdateAbilities();
        player.fallDistance = 0;
    }

    private static void sendAuthResult(ServerPlayer player, boolean success, Component message) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(success);
        buf.writeComponent(message);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, PacketIds.AUTH_RESULT, buf);
    }

    private static FriendlyByteBuf buf() {
        return new FriendlyByteBuf(Unpooled.buffer());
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