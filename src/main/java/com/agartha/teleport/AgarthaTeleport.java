package com.agartha.teleport;

import com.agartha.Agartha;
import com.agartha.worldgen.CityStructure;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AgarthaTeleport {
    public static final ResourceKey<Level> AGARTHA_LEVEL = ResourceKey.create(
        Registries.DIMENSION,
        Identifier.fromNamespaceAndPath(Agartha.MODID, "agartha")
    );
    private static final String RETURN_DATA = "agartha_return";
    private static final String RETURN_DIMENSION = "dimension";
    private static final String RETURN_X = "x";
    private static final String RETURN_Y = "y";
    private static final String RETURN_Z = "z";

    private AgarthaTeleport() {
    }

    public static boolean internalAgarthaDimension(ResourceKey<Level> dimension) {
        return dimension.equals(AGARTHA_LEVEL) || dimension.equals(com.agartha.lower.LowerAgartha.LOWER_LEVEL) || dimension.equals(com.agartha.sun.SunArena.LEVEL);
    }

    public static boolean travelToAgartha(ServerPlayer player) {
        ServerLevel targetLevel = player.level().getServer().getLevel(AGARTHA_LEVEL);
        if (targetLevel == null || internalAgarthaDimension(player.level().dimension())) {
            return false;
        }

        Vec3 arrival = findArrival(targetLevel, player);
        if (arrival == null) {
            return false;
        }

        CompoundTag playerData = player.getPersistentData();
        CompoundTag returnData = new CompoundTag();
        returnData.putString(RETURN_DIMENSION, player.level().dimension().identifier().toString());
        returnData.putDouble(RETURN_X, player.position().x());
        returnData.putDouble(RETURN_Y, player.position().y());
        returnData.putDouble(RETURN_Z, player.position().z());
        returnData.putFloat("yaw", player.getYRot());
        returnData.putFloat("pitch", player.getXRot());
        if (!player.teleportTo(
            targetLevel,
            arrival.x(),
            arrival.y(),
            arrival.z(),
            Set.of(),
            180.0F,
            -6.0F,
            true
        )) {
            return false;
        }
        playerData.put(RETURN_DATA, returnData);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();

        return true;
    }

    private static Vec3 findArrival(ServerLevel level, ServerPlayer player) {
        BlockPos origin = CityStructure.ARRIVAL;
        if (!level.hasChunkAt(origin)) return null;
        for (int radius = 0; radius <= 10; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) {
                        continue;
                    }
                    BlockPos pos = origin.offset(x, 0, z);
                    if (safeArrival(level, player, pos)) {
                        return Vec3.atBottomCenterOf(pos);
                    }
                }
            }
        }
        for (int radius = 0; radius <= 10; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) {
                        continue;
                    }
                    int bx = origin.getX() + x;
                    int bz = origin.getZ() + z;
                    int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                    for (int y = top; y >= top - 2; y--) {
                        BlockPos pos = new BlockPos(bx, y, bz);
                        if (safeArrival(level, player, pos)) {
                            return Vec3.atBottomCenterOf(pos);
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean safeArrival(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!level.isInWorldBounds(pos.below()) || !level.isInWorldBounds(pos.above(2))
            || !level.getWorldBorder().isWithinBounds(pos)) {
            return false;
        }
        BlockState ground = level.getBlockState(pos.below());
        // Leaves support players even though they cannot support attached blocks.
        if (!Block.isFaceFull(ground.getCollisionShape(level, pos.below()), Direction.UP) || !ground.getFluidState().isEmpty()
            || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS) || ground.is(Blocks.CAMPFIRE)
            || ground.is(Blocks.SOUL_CAMPFIRE) || ground.is(Blocks.POWDER_SNOW) || ground.is(Blocks.WITHER_ROSE)) {
            return false;
        }
        double halfWidth = Math.max(0.3, player.getBbWidth() / 2.0);
        AABB box = new AABB(pos.getX() + 0.5 - halfWidth, pos.getY(), pos.getZ() + 0.5 - halfWidth,
            pos.getX() + 0.5 + halfWidth, pos.getY() + Math.max(1.8, player.getBbHeight()), pos.getZ() + 0.5 + halfWidth);
        return level.noCollision(player, box) && !level.containsAnyLiquid(box)
            && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    public static void copyReturnPoint(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone event) {
        event.getOriginal().getPersistentData().getCompound(RETURN_DATA).ifPresent(tag ->
            event.getEntity().getPersistentData().put(RETURN_DATA, tag.copy()));
    }

    public record Destination(ServerLevel level, BlockPos pos, boolean fallback) {}

    public static Destination home(ServerPlayer player, boolean fallback) {
        var server = player.level().getServer();
        var tag = player.getPersistentData().getCompound(RETURN_DATA).orElse(null);
        if (!fallback && tag != null) {
            var id = Identifier.tryParse(tag.getString(RETURN_DIMENSION).orElse(""));
            var level = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
            double x = tag.getDouble(RETURN_X).orElse(Double.NaN);
            double y = tag.getDouble(RETURN_Y).orElse(Double.NaN);
            double z = tag.getDouble(RETURN_Z).orElse(Double.NaN);
            if (level != null && level != player.level() && !internalAgarthaDimension(level.dimension()) && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                BlockPos pos = BlockPos.containing(x, y, z);
                if (level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)) {
                    return new Destination(level, pos, false);
                }
            }
        }
        var spawn = server.getRespawnData();
        var level = server.getLevel(spawn.globalPos().dimension());
        return level == null || level == player.level() || internalAgarthaDimension(level.dimension()) ? null : new Destination(level, spawn.pos(), true);
    }

    public static ReturnResult returnFromAgartha(ServerPlayer player, Destination home) {
        Vec3 pos = findReturn(home.level(), player, home.pos());
        if (pos == null) return ReturnResult.INVALID_LOCATION;
        float yaw = player.getYRot(), pitch = player.getXRot();
        var saved = player.getPersistentData().getCompound(RETURN_DATA).orElse(null);
        if (!home.fallback() && saved != null) {
            float y = saved.getFloat("yaw").orElse(yaw), p = saved.getFloat("pitch").orElse(pitch);
            if (Float.isFinite(y)) yaw = y;
            if (Float.isFinite(p)) pitch = Math.clamp(p, -90F, 90F);
        }
        if (!player.teleportTo(home.level(), pos.x(), pos.y(), pos.z(), Set.of(), yaw, pitch, true)) {
            return ReturnResult.CANCELLED;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.getPersistentData().remove(RETURN_DATA);
        return ReturnResult.SUCCESS;
    }
    private static Vec3 findReturn(ServerLevel level, ServerPlayer player, BlockPos origin) {
        for (BlockPos pos : BlockPos.withinManhattan(origin, 5, 6, 5)) {
            if (safeArrival(level, player, pos)) {
                return Vec3.atBottomCenterOf(pos);
            }
        }
        // A drink can be finished in midair or while swimming.
        for (BlockPos pos : BlockPos.withinManhattan(origin, 8, 0, 8)) {
            if (!level.getWorldBorder().isWithinBounds(pos)) {
                continue;
            }
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
            if (Math.abs(surface.getY() - origin.getY()) <= 24 && safeArrival(level, player, surface)) {
                return Vec3.atBottomCenterOf(surface);
            }
        }
        return null;
    }

    public enum ReturnResult {
        SUCCESS,



        INVALID_LOCATION,
        CANCELLED
    }
}


