package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.entity.PetHazards;

final class SporeFire {
    static final int SEARCH_RANGE = 32;
    private static final int SHOT_RANGE = 8;
    private static final int SHOT_ELEVATION = 12;
    private static final int MAX_CANDIDATES = 6;
    private static final double SUPPRESSION_RADIUS = 4;
    private static final double SUPPRESSION_HEIGHT = 3;
    private static final Predicate<BlockState> IS_FIRE = state -> state.is(BlockTags.FIRE);

    private SporeFire() {}

    record Target(BlockPos fire, @Nullable Path approach) {}

    private record Candidate(BlockPos pos, double distance) {}

    static @Nullable Target findTarget(ServerLevel level, SlumberSnail snail) {
        if (!SlumberSnails.canExtinguishBlocks(level, snail)) return null;
        for (Candidate candidate : nearbyFires(level, snail.position())
                .stream().sorted(Comparator.comparingDouble(Candidate::distance)).toList()) {
            BlockPos fire = candidate.pos();
            if (aim(level, snail, fire) != null) return new Target(fire, null);
            Path path = findApproach(level, snail, fire);
            if (path != null) return new Target(fire, path);
        }
        return null;
    }

    private static PriorityQueue<Candidate> nearbyFires(ServerLevel level, Vec3 center) {
        int range = SEARCH_RANGE;
        BlockPos min = BlockPos.containing(center.add(-range, -range, -range));
        BlockPos max = BlockPos.containing(center.add(range, range, range));
        int firstSection = Math.max(0, level.getSectionIndex(min.getY()));
        var nearby = new PriorityQueue<>(Comparator.comparingDouble(Candidate::distance).reversed());
        double limit = range * range;
        for (int chunkX = min.getX() >> 4; chunkX <= max.getX() >> 4; chunkX++) {
            for (int chunkZ = min.getZ() >> 4; chunkZ <= max.getZ() >> 4; chunkZ++) {
                var chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;
                var sections = chunk.getSections();
                int lastSection = Math.min(sections.length - 1, level.getSectionIndex(max.getY()));
                int x = SectionPos.sectionToBlockCoord(chunkX);
                int z = SectionPos.sectionToBlockCoord(chunkZ);
                for (int index = firstSection; index <= lastSection; index++) {
                    var section = sections[index];
                    // The palette avoids reading every cell in sections that cannot contain fire.
                    if (!section.maybeHas(IS_FIRE)) continue;
                    int y = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(index));
                    for (BlockPos pos : BlockPos.betweenClosed(Math.max(x, min.getX()), Math.max(y, min.getY()),
                            Math.max(z, min.getZ()), Math.min(x + 15, max.getX()), Math.min(y + 15, max.getY()),
                            Math.min(z + 15, max.getZ()))) {
                        if (!IS_FIRE.test(section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15))) continue;
                        double distance = center.distanceToSqr(Vec3.atCenterOf(pos));
                        if (distance > limit) continue;
                        if (nearby.size() == MAX_CANDIDATES) nearby.remove();
                        nearby.add(new Candidate(pos.immutable(), distance));
                        if (nearby.size() == MAX_CANDIDATES) limit = nearby.element().distance();
                    }
                }
            }
        }
        return nearby;
    }

    private static @Nullable Path findApproach(ServerLevel level, SlumberSnail snail, BlockPos fire) {
        var navigation = snail.getNavigation();
        var positions = new HashSet<BlockPos>();
        addApproaches(level, snail, fire, positions, 7, 16);
        var path = positions.isEmpty() ? null : navigation.createPath(positions, 0);
        if (path != null && path.canReach()) return path;

        positions.clear();
        addApproaches(level, snail, fire, positions, 4, 8);
        path = positions.isEmpty() ? null : navigation.createPath(positions, 0);
        return path != null && path.canReach() ? path : null;
    }

    private static void addApproaches(ServerLevel level, SlumberSnail snail, BlockPos fire,
                                      Set<BlockPos> positions, int radius, int samples) {
        var stand = new BlockPos.MutableBlockPos();
        for (int i = 0; i < samples; i++) {
            double angle = 2 * Math.PI * i / samples;
            int x = fire.getX() + (int) Math.round(radius * Math.cos(angle));
            int z = fire.getZ() + (int) Math.round(radius * Math.sin(angle));
            if (!level.hasChunkAt(stand.set(x, fire.getY(), z))) continue;
            for (int y = fire.getY() - SHOT_ELEVATION + 1; y <= fire.getY() + SHOT_ELEVATION; y++) {
                stand.set(x, y, z);
                BlockPos support = stand.below();
                if (level.isOutsideBuildHeight(stand) || level.isOutsideBuildHeight(support)
                        || !level.getBlockState(support).isFaceSturdy(level, support, Direction.UP)
                        || !level.getFluidState(stand).isEmpty()) continue;
                Vec3 feet = Vec3.atBottomCenterOf(stand);
                var box = snail.getBoundingBox().move(feet.subtract(snail.position()));
                if (PetHazards.safe(level, box, false) && level.noCollision(snail, box)
                        && firingAim(level, snail, fire, feet) != null) {
                    positions.add(stand.immutable());
                }
            }
        }
    }

    static boolean burning(ServerLevel level, BlockPos fire) {
        return level.hasChunkAt(fire) && IS_FIRE.test(level.getBlockState(fire));
    }

    static @Nullable Vec3 aim(ServerLevel level, SlumberSnail snail, BlockPos fire) {
        return burning(level, fire) ? firingAim(level, snail, fire, snail.position()) : null;
    }

    private static @Nullable Vec3 firingAim(ServerLevel level, SlumberSnail snail, BlockPos fire, Vec3 feet) {
        Vec3 center = Vec3.atCenterOf(fire);
        Vec3 offset = center.subtract(feet);
        if (offset.horizontalDistanceSqr() > SHOT_RANGE * SHOT_RANGE || Math.abs(offset.y) > SHOT_ELEVATION) return null;
        if (unobstructed(level, snail, SlumberSnail.sporeOrigin(feet, center), center)) return center;
        // The upper flame can be exposed above the ledge even when its center is hidden by the support.
        Vec3 tip = center.add(0, .36, 0);
        return unobstructed(level, snail, SlumberSnail.sporeOrigin(feet, tip), tip) ? tip : null;
    }

    static void extinguish(ServerLevel level, SlumberSnail snail, Vec3 center) {
        if (!SlumberSnails.canExtinguishBlocks(level, snail)) return;
        double radius = SUPPRESSION_RADIUS;
        double height = SUPPRESSION_HEIGHT;
        var min = BlockPos.containing(center.add(-radius, -height, -radius));
        var max = BlockPos.containing(center.add(radius, height, radius));
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (level.isOutsideBuildHeight(pos) || !burning(level, pos)) continue;
            Vec3 flame = Vec3.atCenterOf(pos);
            if (flame.subtract(center).multiply(1 / radius, 1 / height, 1 / radius).lengthSqr() > 1) continue;
            if (unobstructed(level, snail, center, flame) || unobstructed(level, snail, center, flame.add(0, .36, 0))) {
                extinguishBlock(level, pos);
            }
        }
    }

    static void extinguishBlock(ServerLevel level, BlockPos pos) {
        if (level.removeBlock(pos, false)) {
            Vec3 flame = Vec3.atCenterOf(pos);
            level.sendParticles(ParticleTypes.SMOKE, flame.x, flame.y, flame.z, 3, .18, .16, .18, .01);
        }
    }

    static boolean unobstructed(ServerLevel level, Entity context, Vec3 start, Vec3 end) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context))
                .getType() == HitResult.Type.MISS;
    }
}
