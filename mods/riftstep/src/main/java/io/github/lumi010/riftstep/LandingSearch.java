package io.github.lumi010.riftstep;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class LandingSearch {
    private static final int MAX_BLOCKS = 8;
    private static final int SAMPLES_PER_BLOCK = 4;
    private static final int MIN_SAMPLES = SAMPLES_PER_BLOCK;

    private LandingSearch() {}

    static Vec3 find(ServerPlayer player) {
        ServerLevel world = player.level();
        Vec3 start = player.position();
        Vec3 step = Vec3.directionFromRotation(0, player.getYRot()).scale(1.0 / SAMPLES_PER_BLOCK);
        var dimensions = player.getDimensions(Pose.STANDING);
        Vec3 lastSafe = null;

        for (int i = 1; i <= MAX_BLOCKS * SAMPLES_PER_BLOCK; i++) {
            Vec3 candidate = start.add(step.scale(i));
            AABB body = dimensions.makeBoundingBox(candidate);
            AABB swept = body.expandTowards(step.scale(-1));
            if (!isLoaded(world, swept) || !world.getWorldBorder().isWithinBounds(swept)
                    || !world.noCollision(player, swept)) {
                break;
            }

            if (i >= MIN_SAMPLES && hasSafeFloor(world, candidate, body)) {
                lastSafe = candidate;
            }
        }
        return lastSafe;
    }

    private static boolean isLoaded(ServerLevel world, AABB box) {
        int minX = Mth.floor(box.minX) >> 4;
        int maxX = Mth.floor(box.maxX) >> 4;
        int minZ = Mth.floor(box.minZ) >> 4;
        int maxZ = Mth.floor(box.maxZ) >> 4;
        var chunks = world.getChunkSource();
        return chunks.hasChunk(minX, minZ) && chunks.hasChunk(minX, maxZ)
                && chunks.hasChunk(maxX, minZ) && chunks.hasChunk(maxX, maxZ);
    }

    private static boolean hasSafeFloor(ServerLevel world, Vec3 position, AABB body) {
        BlockPos floor = BlockPos.containing(position.x, position.y - 0.01, position.z);
        var state = world.getBlockState(floor);
        if (!state.isFaceSturdy(world, floor, Direction.UP) || !state.getFluidState().isEmpty()
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
            return false;
        }
        // The floor must meet the player's feet at full block height.
        if (Math.abs(position.y - (floor.getY() + 1.0)) > 0.05 || world.containsAnyLiquid(body)) {
            return false;
        }
        BlockPos feet = BlockPos.containing(position);
        var atFeet = world.getBlockState(feet);
        return !atFeet.is(Blocks.FIRE) && !atFeet.is(Blocks.SOUL_FIRE) && !atFeet.is(Blocks.POWDER_SNOW);
    }
}
