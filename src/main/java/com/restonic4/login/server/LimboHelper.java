package com.restonic4.login.server;

import com.restonic4.login.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class LimboHelper {
    public static final String LIMBO_DIMENSION = Constants.MOD_ID + ":limbo";
    public static final double LIMBO_X = 0.5;
    public static final double LIMBO_Y = 101;
    public static final double LIMBO_Z = -23.5;
    public static final float LIMBO_YAW = 0.0f;
    public static final float LIMBO_PITCH = 0.0f;

    // NBT keys for persisting original position in ServerAuthData
    private static final String SAVED_DIM_KEY = "saved_dim";
    private static final String SAVED_X_KEY = "saved_x";
    private static final String SAVED_Y_KEY = "saved_y";
    private static final String SAVED_Z_KEY = "saved_z";
    private static final String SAVED_YAW_KEY = "saved_yaw";
    private static final String SAVED_PITCH_KEY = "saved_pitch";
    private static final String HAS_SAVED_POS_KEY = "has_saved_pos";

    private static final Map<UUID, SavedData> dataMap = new HashMap<>();
    public record SavedData(String dimension, double x, double y, double z, float yaw, float pitch) { }

    /**
     * Saves the player's original (non-limbo) position so they can be restored later.
     * The position is saved both in-memory and in ServerAuthData for crash recovery.
     * If the player already has a saved position (e.g., from a previous limbo session),
     * it is preserved rather than overwritten with limbo coordinates.
     */
    public static void saveData(Player player, CompoundTag tag) {
        // If we already have a saved position from ServerAuthData, preserve it.
        // This prevents overwriting the original position with limbo coordinates.
        ServerAuthData authData = ServerAuthData.get(player.getServer());
        CompoundTag playerData = authData.getOrCreatePlayer(player.getUUID());
        if (playerData.getBoolean(HAS_SAVED_POS_KEY)) {
            loadDataFromAuthData(player);
            return;
        }

        String dim;
        double x, y, z;
        float yaw, pitch;

        // Check if the tag actually contains saved position data (returning player)
        // 9 is the NBT type ID for List
        if (tag.contains("Pos", 9) && tag.contains("Dimension")) {
            dim = tag.getString("Dimension");

            // 6 is the NBT type ID for Double
            ListTag posList = tag.getList("Pos", 6);
            x = posList.getDouble(0);
            y = posList.getDouble(1);
            z = posList.getDouble(2);

            // 5 is the NBT type ID for Float
            ListTag rotList = tag.getList("Rotation", 5);
            yaw = rotList.getFloat(0);
            pitch = rotList.getFloat(1);
        } else {
            // BRAND NEW PLAYER: Execute vanilla logic to find the world spawn
            ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
            BlockPos spawnPos = overworld.getSharedSpawnPos();

            dim = Level.OVERWORLD.location().toString(); // "minecraft:overworld"

            // Add 0.5 to X and Z to center the player on the block
            x = spawnPos.getX() + 0.5D;
            y = spawnPos.getY();
            z = spawnPos.getZ() + 0.5D;

            yaw = overworld.getSharedSpawnAngle();
            pitch = 0.0f;
        }

        SavedData data = new SavedData(dim, x, y, z, yaw, pitch);
        dataMap.put(player.getUUID(), data);

        // Persist to ServerAuthData so it survives server crashes
        playerData.putString(SAVED_DIM_KEY, dim);
        playerData.putDouble(SAVED_X_KEY, x);
        playerData.putDouble(SAVED_Y_KEY, y);
        playerData.putDouble(SAVED_Z_KEY, z);
        playerData.putFloat(SAVED_YAW_KEY, yaw);
        playerData.putFloat(SAVED_PITCH_KEY, pitch);
        playerData.putBoolean(HAS_SAVED_POS_KEY, true);
        authData.setPlayer(player.getUUID(), playerData);
    }

    /**
     * Loads the player's original position from ServerAuthData into memory.
     * This is used for crash recovery when the player rejoins while already in limbo.
     */
    public static void loadDataFromAuthData(Player player) {
        ServerAuthData authData = ServerAuthData.get(player.getServer());
        CompoundTag playerData = authData.getOrCreatePlayer(player.getUUID());

        if (!playerData.getBoolean(HAS_SAVED_POS_KEY)) return;

        String dim = playerData.getString(SAVED_DIM_KEY);
        double x = playerData.getDouble(SAVED_X_KEY);
        double y = playerData.getDouble(SAVED_Y_KEY);
        double z = playerData.getDouble(SAVED_Z_KEY);
        float yaw = playerData.getFloat(SAVED_YAW_KEY);
        float pitch = playerData.getFloat(SAVED_PITCH_KEY);

        dataMap.put(player.getUUID(), new SavedData(dim, x, y, z, yaw, pitch));
    }

    /**
     * Clears the saved position data. Call this after successful teleport back.
     */
    public static void clearSavedData(Player player) {
        dataMap.remove(player.getUUID());

        ServerAuthData authData = ServerAuthData.get(player.getServer());
        CompoundTag playerData = authData.getOrCreatePlayer(player.getUUID());
        playerData.putBoolean(HAS_SAVED_POS_KEY, false);
        authData.setPlayer(player.getUUID(), playerData);
    }

    public static void applyLimboTag(CompoundTag tag, Player player) {
        tag.putString("Dimension", LIMBO_DIMENSION);

        ListTag posList = new ListTag();
        posList.add(DoubleTag.valueOf(LIMBO_X));
        posList.add(DoubleTag.valueOf(LIMBO_Y));
        posList.add(DoubleTag.valueOf(LIMBO_Z));
        tag.put("Pos", posList);

        ListTag rotList = new ListTag();
        rotList.add(FloatTag.valueOf(LIMBO_YAW));
        rotList.add(FloatTag.valueOf(LIMBO_PITCH));
        tag.put("Rotation", rotList);

        player.setPos(LimboHelper.LIMBO_X, LimboHelper.LIMBO_Y, LimboHelper.LIMBO_Z);
        player.setYRot(LimboHelper.LIMBO_YAW);
        player.setXRot(LimboHelper.LIMBO_PITCH);
        player.setYHeadRot(LimboHelper.LIMBO_YAW);
        player.setDeltaMovement(0, 0, 0);
    }

    public static void teleportBack(ServerPlayer player) {
        SavedData data = dataMap.get(player.getUUID());
        if (data == null) {
            // Fallback: try to load from auth data if not in memory
            loadDataFromAuthData(player);
            data = dataMap.get(player.getUUID());
            if (data == null) return;
        }

        ResourceKey<Level> levelKey = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(data.dimension));
        ServerLevel targetLevel = player.getServer().getLevel(levelKey);

        if (targetLevel == null) {
            targetLevel = player.getServer().overworld(); // Fallback safety
        }

        player.teleportTo(targetLevel, data.x, data.y, data.z, data.yaw, data.pitch);
    }

    public static void generateStructureIfNeeded(ServerLevel limboLevel) {
        // We check the block exactly below the spawn point.
        // If it's air, we assume the structure hasn't been generated yet.
        BlockPos centerPos = new BlockPos(0, 100, 0);

        if (!limboLevel.getBlockState(centerPos.below()).isAir()) {
            //return; // Structure likely already exists
        }

        ResourceLocation structureId = new ResourceLocation(Constants.MOD_ID, "limbo_spawn");
        Optional<StructureTemplate> optionalTemplate = limboLevel.getServer().getStructureManager().get(structureId);

        optionalTemplate.ifPresent(template -> {

            BlockPos placePos = centerPos.offset(
                    -template.getSize().getX() / 2,
                    -template.getSize().getY() / 2,
                    -template.getSize().getZ() / 2
            );

            template.placeInWorld(
                    limboLevel,
                    placePos,
                    placePos,
                    new StructurePlaceSettings(),
                    limboLevel.random,
                    Block.UPDATE_ALL
            );
        });
    }
}