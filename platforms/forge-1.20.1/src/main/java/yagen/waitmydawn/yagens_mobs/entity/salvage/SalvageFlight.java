package yagen.waitmydawn.yagens_mobs.entity.salvage;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

final class SalvageFlight {
    private static final double MAX_INTERCEPT_SPEED = 8;
    private static final int LEAD_TICKS = 32;

    private SalvageFlight() {}

    static Vec3 intercept(SalvageRay ray, SalvageNavigation navigation, Entity target, Vec3 point, Vec3 motion, double cruise) {
        double gravity = target.isNoGravity() ? 0 : target instanceof ItemEntity ? .04 : .08;
        double bottom = ray.level().getMinBuildHeight() - 62;
        double surface = ray.level() instanceof ServerLevel level ? surfaceBelow(level, target.position(), 192) : bottom;
        double floor = Math.max(bottom, surface) + point.y - target.getY();
        double fallTicks = Math.max(1, (point.y - floor) / Math.max(.1, -motion.y));
        double timeBudget = net.minecraft.util.Mth.clamp(fallTicks * .65, 1, 24);
        Vec3 beforeVoid = point.add(motion.scale(timeBudget));
        double needed = beforeVoid.distanceTo(ray.position()) / timeBudget;
        double speed = Math.min(MAX_INTERCEPT_SPEED, Math.max(cruise, Math.max(motion.length() + .75, needed)));
        // Pick the earliest point the ray can reach while the falling entity is still above the void.
        Vec3 aim = point;
        for (int tick = 1; tick <= LEAD_TICKS; tick++) {
            Vec3 next = aim.add(motion);
            if (next.y < floor) {
                break;
            }
            aim = next;
            motion = motion.add(0, -gravity, 0).multiply(.98, .98, .98);
            if (ray.position().distanceToSqr(aim) <= speed * speed * tick * tick) {
                break;
            }
        }
        return navigation.steer(ray, aim, speed, false, null);
    }

    static boolean sweptContact(Vec3 rayBefore, Vec3 rayNow, Vec3 targetBefore, Vec3 targetNow, double reach) {
        Vec3 separation = targetBefore.subtract(rayBefore);
        Vec3 relativeMotion = targetNow.subtract(rayNow).subtract(separation);
        double moving = relativeMotion.lengthSqr();
        double time = moving < 1.e-8 ? 0 : net.minecraft.util.Mth.clamp(-separation.dot(relativeMotion) / moving, 0, 1);
        return separation.add(relativeMotion.scale(time)).lengthSqr() <= reach * reach;
    }

    static Vec3 climbApproach(SalvageRay ray, double height, boolean carryingPlayer) {
        Vec3 rise = new Vec3(0, height - ray.getY(), 0);
        AABB hull = hull(ray, carryingPlayer);
        if (clear(ray, hull, rise)) {
            return ray.position().add(rise);
        }
        // Leave overhangs laterally before climbing. Checking only the current column strands rays under shelves.
        for (int distance = 3; distance <= 12; distance += 3) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) {
                        continue;
                    }
                    Vec3 side = new Vec3(x * distance, 0, z * distance);
                    if (clear(ray, hull, side) && clear(ray, hull.move(side), rise)) {
                        return ray.position().add(side);
                    }
                }
            }
        }
        return ray.position().add(rise);
    }

    static boolean clear(SalvageRay ray, Vec3 offset, boolean carryingPlayer) {
        return clear(ray, hull(ray, carryingPlayer), offset);
    }

    static AABB hull(SalvageRay ray, boolean carryingPlayer) {
        AABB box = ray.getBoundingBox();
        return carryingPlayer ? box.expandTowards(0, -SalvageRay.RIDER_DROP, 0) : box;
    }

    static boolean clear(SalvageRay ray, AABB hull, Vec3 offset) {
        AABB swept = hull.expandTowards(offset);
        // The loaded column can still be traversed below build height until the void kills the entity.
        if (!ray.level().hasChunksAt(Mth.floor(swept.minX), Mth.floor(swept.minZ), Mth.floor(swept.maxX), Mth.floor(swept.maxZ))
                || !ray.level().getWorldBorder().isWithinBounds(swept)) {
            return false;
        }
        Vec3 center = hull.getCenter();
        Vec3 end = center.add(offset);
        for (var shape : ray.level().getBlockCollisions(ray, swept)) {
            for (AABB obstacle : shape.toAabbs()) {
                // Expanding the obstacle lets the center sweep account for the full hull without blocking empty corners.
                AABB expanded = obstacle.inflate(hull.getXsize() * .5, hull.getYsize() * .5, hull.getZsize() * .5).deflate(1.e-7);
                if (expanded.contains(center) ? !movingOut(expanded, center, offset)
                        : expanded.contains(end) || expanded.clip(center, end).isPresent()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean movingOut(AABB box, Vec3 center, Vec3 offset) {
        // A block placed against the ray can overlap its hull. Permit motion toward the nearest exit face.
        double x = Math.min(center.x - box.minX, box.maxX - center.x);
        double y = Math.min(center.y - box.minY, box.maxY - center.y);
        double z = Math.min(center.z - box.minZ, box.maxZ - center.z);
        double depth = Math.min(x, Math.min(y, z));
        return (offset.x < 0 ? center.x - box.minX : box.maxX - center.x) <= depth && offset.x != 0
                || (offset.y < 0 ? center.y - box.minY : box.maxY - center.y) <= depth && offset.y != 0
                || (offset.z < 0 ? center.z - box.minZ : box.maxZ - center.z) <= depth && offset.z != 0;
    }

    static boolean overVoid(ServerLevel level, Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        int bottom = level.getMinBuildHeight();
        if (pos.getY() <= bottom || level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= bottom) {
            return true;
        }
        return surfaceBelow(level, point, point.y - bottom + .01) == Double.NEGATIVE_INFINITY;
    }

    static boolean clearBelow(ServerLevel level, Vec3 point, double depth) {
        return surfaceBelow(level, point, depth) == Double.NEGATIVE_INFINITY;
    }

    private static double surfaceBelow(ServerLevel level, Vec3 point, double depth) {
        if (point.y <= level.getMinBuildHeight()) {
            return Double.NEGATIVE_INFINITY;
        }
        Vec3 end = new Vec3(point.x, Math.max(level.getMinBuildHeight() - .01, point.y - depth), point.z);
        BlockHitResult hit = BlockGetter.traverseBlocks(point, end, level, (world, pos) ->
                world.getBlockState(pos).getCollisionShape(world, pos, CollisionContext.empty()).clip(point, end, pos),
                world -> null);
        return hit == null ? Double.NEGATIVE_INFINITY : hit.getLocation().y;
    }

    static @Nullable Vec3 landing(ServerLevel level, BlockPos around) {
        return BlockPos.betweenClosedStream(around.offset(-5, -2, -5), around.offset(5, 1, 5))
                .filter(level::hasChunkAt)
                .filter(pos -> level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))
                .map(Vec3::atBottomCenterOf)
                .filter(pos -> level.getWorldBorder().isWithinBounds(BlockPos.containing(pos))
                        && level.noCollision(new AABB(pos.x - .42, pos.y + .02, pos.z - .42, pos.x + .42, pos.y + 3.5, pos.z + .42)))
                .min(Comparator.comparingDouble(pos -> pos.distanceToSqr(Vec3.atCenterOf(around)))).orElse(null);
    }

    static boolean lineOfSight(SalvageRay ray, Vec3 target) {
        return lineOfSight(ray, ray.getEyePosition(), target);
    }

    static boolean canPickUpAt(SalvageRay ray, ItemEntity item, Vec3 point) {
        Vec3 offset = point.subtract(ray.position());
        return ray.getBoundingBox().move(offset).inflate(.65).intersects(item.getBoundingBox())
                && lineOfSight(ray, ray.getEyePosition().add(offset), item.position());
    }

    private static boolean lineOfSight(SalvageRay ray, Vec3 from, Vec3 target) {
        return ray.level().clip(new ClipContext(from, target,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ray)).getType() == HitResult.Type.MISS;
    }
}
