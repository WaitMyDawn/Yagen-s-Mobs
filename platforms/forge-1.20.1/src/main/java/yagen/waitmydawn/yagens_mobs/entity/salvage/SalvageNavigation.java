package yagen.waitmydawn.yagens_mobs.entity.salvage;

import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.FlightPath;

final class SalvageNavigation {
    private static final double LOCAL_RANGE = 12;
    private static final int SEARCH_BUDGET = 768;
    private static final double GOAL_DRIFT_SQUARED = 2 * 2;

    private final ArrayDeque<Vec3> waypoints = new ArrayDeque<>();
    private Vec3 routeGoal = Vec3.ZERO;
    private ItemEntity routePickup;
    private boolean routeHasRider;
    private long nextSearch;

    boolean canStartPickup(SalvageRay ray, ItemEntity pickup) {
        Vec3 goal = pickup.position().add(0, .12, 0);
        Vec3 offset = goal.subtract(ray.position());
        if (offset.lengthSqr() > LOCAL_RANGE * LOCAL_RANGE
                || SalvageFlight.canPickUpAt(ray, pickup, ray.position())
                || SalvageFlight.clear(ray, offset, false)) {
            return true;
        }
        return plan(ray, goal, false, pickup);
    }

    Vec3 steer(SalvageRay ray, Vec3 goal, double speed, boolean rider, @Nullable ItemEntity pickup) {
        Vec3 origin = ray.position();
        Vec3 delta = goal.subtract(origin);
        if (routeHasRider != rider || routePickup != pickup || routeGoal.distanceToSqr(goal) > GOAL_DRIFT_SQUARED) {
            waypoints.clear();
            routePickup = null;
        }

        var next = waypoints.peekFirst();
        if (next != null && origin.distanceToSqr(next) < 1.e-8) {
            waypoints.removeFirst();
            next = waypoints.peekFirst();
        }
        if (next != null && !SalvageFlight.clear(ray, next.subtract(origin), rider)) {
            waypoints.clear();
            routePickup = null;
            next = null;
        }

        double distance = delta.length();
        if (next == null && SalvageFlight.clear(ray, delta.normalize().scale(Math.min(distance, Math.max(2.5, speed))), rider)) {
            return delta.normalize().scale(Math.min(distance, speed));
        }

        if (next == null && ray.level().getGameTime() >= nextSearch) {
            nextSearch = ray.level().getGameTime() + 16;
            plan(ray, goal, rider, pickup);
            next = waypoints.peekFirst();
        }

        if (next == null) {
            return Vec3.ZERO;
        }
        Vec3 step = next.subtract(origin);
        return step.lengthSqr() <= speed * speed ? step : step.normalize().scale(speed);
    }

    private boolean plan(SalvageRay ray, Vec3 goal, boolean rider, @Nullable ItemEntity pickup) {
        Vec3 origin = ray.position();
        var hull = SalvageFlight.hull(ray, rider);
        BlockPos start = gridPoint(origin);
        double distance = origin.distanceTo(goal);
        boolean local = distance <= LOCAL_RANGE;

        // Half-block samples allow a hull wider than one block to line up with a two-block passage.
        List<BlockPos> route = FlightPath.find(start, (int) (LOCAL_RANGE * 2), SEARCH_BUDGET, node -> {
            Vec3 point = position(node, start, origin);
            if (local && pickup != null) {
                return SalvageFlight.canPickUpAt(ray, pickup, point);
            }
            Vec3 remainder = goal.subtract(point);
            double remaining = remainder.length();
            if (local) {
                return remaining <= 1.5 && SalvageFlight.clear(ray, hull.move(point.subtract(origin)), remainder);
            }
            return remaining <= distance - 2.5
                    && SalvageFlight.clear(ray, hull.move(point.subtract(origin)), remainder.normalize().scale(3));
        }, node -> position(node, start, origin).distanceTo(goal) * 2,
                (from, to) -> Math.abs(to.getY() - start.getY()) <= LOCAL_RANGE * 2
                        && SalvageFlight.clear(ray, hull.move(position(from, start, origin).subtract(origin)),
                                position(to, start, origin).subtract(position(from, start, origin))));

        if (route == null) {
            return false;
        }
        waypoints.clear();
        routeGoal = goal;
        routePickup = pickup;
        routeHasRider = rider;
        Vec3 from = origin;
        int index = 1;
        while (index < route.size()) {
            Vec3 next = position(route.get(index++), start, origin);
            // Only smooth corners when the full swept hull fits the shortcut.
            while (index < route.size()) {
                Vec3 farther = position(route.get(index), start, origin);
                if (from.distanceToSqr(farther) > 9
                        || !SalvageFlight.clear(ray, hull.move(from.subtract(origin)), farther.subtract(from))) {
                    break;
                }
                next = farther;
                index++;
            }
            waypoints.addLast(next);
            from = next;
        }
        if (local && pickup == null && from.distanceToSqr(goal) > 1.e-8) {
            waypoints.addLast(goal);
        }
        return true;
    }

    private static BlockPos gridPoint(Vec3 point) {
        return new BlockPos(Mth.floor(point.x * 2 + .5), Mth.floor(point.y * 2 + .5), Mth.floor(point.z * 2 + .5));
    }

    private static Vec3 position(BlockPos node, BlockPos start, Vec3 origin) {
        return node.equals(start) ? origin : new Vec3(node.getX() * .5, node.getY() * .5, node.getZ() * .5);
    }
}
