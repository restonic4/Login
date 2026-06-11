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

    private static final Map<UUID, SavedData> dataMap = new HashMap<>();
    public record SavedData(String dimension, double x, double y, double z, float yaw, float pitch) { }

    public static void saveData(Player player, CompoundTag tag) {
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

        dataMap.put(player.getUUID(), new SavedData(dim, x, y, z, yaw, pitch));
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
        if (data == null) return;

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