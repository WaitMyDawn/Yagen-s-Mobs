package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class WeaverSurfacePath {
    private static final int PURSUIT_LIMIT = 640;
    private static final int ROAM_LIMIT = 120;
    private static final double CONTACT_GAP = .014;
    private final WeaverSpider spider;
    private final Level level;
    private final Vec3 origin;
    private final double halfWidth;
    private final double halfHeight;
    private final Map<Face, Optional<Contact>> contacts = new HashMap<>();

    record Face(BlockPos air, Direction support) {
        BlockPos block() {
            return air.relative(support);
        }

        Vec3 normal() {
            return Vec3.atLowerCornerOf(support.getOpposite().getNormal());
        }
    }

    record Contact(Face face, Vec3 feet) {}

    record Step(Contact from, Contact to, Vec3 corner) {
        double length() {
            return corner == null ? from.feet.distanceTo(to.feet)
                    : from.feet.distanceTo(corner) + corner.distanceTo(to.feet);
        }

        Step reversed() {
            return new Step(to, from, corner);
        }
    }

    record Route(Contact start, List<Step> steps) {}

    private record Visit(Contact contact, double cost, double priority) {}

    private WeaverSurfacePath(WeaverSpider spider) {
        this.spider = spider;
        this.level = spider.level();
        this.origin = spider.position();
        this.halfWidth = spider.getBbWidth() * .5;
        this.halfHeight = spider.getBbHeight() * .5;
    }

    static Route pursue(WeaverSpider spider, Contact mounted, LivingEntity target) {
        return new WeaverSurfacePath(spider).find(mounted, target);
    }

    static Route roam(WeaverSpider spider) {
        return new WeaverSurfacePath(spider).find(null, null);
    }

    private Route find(Contact mounted, LivingEntity target) {
        Contact start = start(mounted);
        if (start == null || target == null && !nearWall(start.face.air)) return null;
        boolean roaming = target == null;
        Vec3 destination = roaming ? origin : target.getBoundingBox().getCenter();
        var queue = new PriorityQueue<>(Comparator.comparingDouble(Visit::priority));
        var costs = new HashMap<Contact, Double>();
        var parents = new HashMap<Contact, Step>();
        queue.add(new Visit(start, 0, estimate(start, destination, roaming)));
        costs.put(start, 0.0);
        Contact bestRoam = null;
        double bestRoamScore = 0;
        int limit = roaming ? ROAM_LIMIT : PURSUIT_LIMIT;
        int expanded = 0;
        while (!queue.isEmpty() && expanded < limit) {
            Visit visit = queue.remove();
            Contact current = visit.contact;
            if (visit.cost > costs.get(current)) continue;
            expanded++;
            if (!roaming && canBiteFrom(current.feet, target)) return route(start, current, parents);
            if (roaming && current.face.support != Direction.DOWN && visit.cost > 1.25) {
                double score = (current.face.support == Direction.UP ? 5 : 2)
                        + visit.cost * .25 + spider.getRandom().nextDouble() * .9;
                if (score > bestRoamScore) {
                    bestRoamScore = score;
                    bestRoam = current;
                }
            }
            for (Direction tangent : Direction.values()) {
                Direction support = current.face.support;
                if (tangent.getAxis() == support.getAxis()) continue;
                BlockPos air = current.face.air;
                consider(current, new Face(air.relative(tangent), support), false,
                        visit.cost, roaming, destination, queue, costs, parents);
                // Interior corners switch support in the same air cell. Exterior edges wrap around the same block.
                consider(current, new Face(air, tangent), true,
                        visit.cost, roaming, destination, queue, costs, parents);
                consider(current, new Face(air.relative(support).relative(tangent), tangent.getOpposite()), true,
                        visit.cost, roaming, destination, queue, costs, parents);
            }
        }
        return bestRoam == null ? null : route(start, bestRoam, parents);
    }

    private void consider(Contact from, Face face, boolean turns, double spent, boolean roaming, Vec3 destination,
                          PriorityQueue<Visit> queue, Map<Contact, Double> costs, Map<Contact, Step> parents) {
        double radius = roaming ? 6 : 23;
        if (Vec3.atCenterOf(face.air).distanceToSqr(origin) > radius * radius) return;
        Contact to = contact(face);
        if (to == null) return;
        Vec3 corner = turns ? corner(from, to) : null;
        var step = new Step(from, to, corner);
        double total = spent + step.length() + (turns ? .28 : 0);
        if (total >= costs.getOrDefault(to, Double.POSITIVE_INFINITY) || roaming && total > 7.5) return;
        if (corner == null ? !clear(from.feet, to.feet) : !clear(from.feet, corner) || !clear(corner, to.feet)) return;
        parents.put(to, step);
        costs.put(to, total);
        queue.add(new Visit(to, total, total + estimate(to, destination, roaming)));
    }

    private static double estimate(Contact contact, Vec3 destination, boolean roaming) {
        return roaming ? 0 : Math.max(0, contact.feet.distanceTo(destination) - 1.25);
    }

    private static Vec3 corner(Contact from, Contact to) {
        return switch (to.face.support.getAxis()) {
            case X -> new Vec3(to.feet.x, from.feet.y, from.feet.z);
            case Y -> new Vec3(from.feet.x, to.feet.y, from.feet.z);
            case Z -> new Vec3(from.feet.x, from.feet.y, to.feet.z);
        };
    }

    private static Route route(Contact start, Contact end, Map<Contact, Step> parents) {
        var steps = new ArrayList<Step>();
        for (Contact at = end; !at.equals(start); ) {
            Step edge = parents.get(at);
            steps.add(edge);
            at = edge.from;
        }
        Collections.reverse(steps);
        return new Route(start, List.copyOf(steps));
    }

    private Contact start(Contact mounted) {
        if (mounted != null) {
            Contact current = contact(mounted.face);
            if (current != null && current.feet.distanceToSqr(origin) < 1.8 && clear(origin, current.feet)) return current;
        }
        if (!spider.onGround()) return null;
        BlockPos base = spider.blockPosition();
        Contact best = null;
        double nearest = 1.7;
        for (BlockPos air : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(1, 1, 1))) {
            Contact floor = contact(new Face(air.immutable(), Direction.DOWN));
            if (floor == null) continue;
            double distance = floor.feet.distanceToSqr(origin);
            if (distance < nearest && clear(origin, floor.feet)) {
                nearest = distance;
                best = floor;
            }
        }
        return best;
    }

    private boolean nearWall(BlockPos origin) {
        for (BlockPos air : BlockPos.betweenClosed(origin.offset(-2, 0, -2), origin.offset(2, 2, 2))) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (sturdy(level, air.relative(side), side) && level.hasChunkAt(air) && level.isEmptyBlock(air)) return true;
            }
        }
        return false;
    }

    private Contact contact(Face face) {
        return contacts.computeIfAbsent(face, key -> Optional.ofNullable(place(key))).orElse(null);
    }

    private Contact place(Face face) {
        if (!supports(level, face)) return null;
        Vec3 center = Vec3.atCenterOf(face.air);
        double radius = face.support.getAxis().isVertical() ? halfHeight : halfWidth;
        center = center.relative(face.support, .5 - radius - CONTACT_GAP);
        // A wide body also needs clearance from the adjacent wall at an inside corner.
        if (halfWidth + CONTACT_GAP > .5) {
            for (Direction wall : Direction.Plane.HORIZONTAL) {
                if (wall.getAxis() != face.support.getAxis() && sturdy(level, face.air.relative(wall), wall)) {
                    center = center.relative(wall, .5 - halfWidth - CONTACT_GAP);
                }
            }
        }
        Vec3 feet = center.add(0, -halfHeight, 0);
        return clear(feet, feet) ? new Contact(face, feet) : null;
    }

    static boolean supports(Level level, Face face) {
        return level.hasChunkAt(face.air) && level.getFluidState(face.air).isEmpty()
                && sturdy(level, face.block(), face.support);
    }

    private static boolean sturdy(Level level, BlockPos pos, Direction towardBlock) {
        return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos)
                && level.getBlockState(pos).isFaceSturdy(level, pos, towardBlock.getOpposite());
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return clear(level, bodyAt(from), to.subtract(from));
    }

    static boolean clear(Level level, AABB body, Vec3 delta) {
        AABB sweep = body.expandTowards(delta).deflate(1e-6);
        return sweep.minY >= level.getMinBuildHeight() && sweep.maxY <= level.getMaxBuildHeight()
                && level.getWorldBorder().isWithinBounds(sweep)
                && level.hasChunksAt(BlockPos.containing(sweep.minX, sweep.minY, sweep.minZ),
                    BlockPos.containing(sweep.maxX, sweep.maxY, sweep.maxZ))
                && !level.getBlockCollisions(null, sweep).iterator().hasNext();
    }

    private AABB bodyAt(Vec3 feet) {
        return spider.getBoundingBox().move(feet.subtract(origin));
    }

    static boolean canBite(WeaverSpider spider, LivingEntity target) {
        return canBite(spider, spider.getBoundingBox(), target);
    }

    private boolean canBiteFrom(Vec3 feet, LivingEntity target) {
        return canBite(spider, bodyAt(feet), target);
    }

    private static boolean canBite(WeaverSpider spider, AABB body, LivingEntity target) {
        if (!body.inflate(.72).intersects(target.getBoundingBox())) return false;
        Vec3 mouth = body.getCenter();
        AABB hitbox = target.getBoundingBox();
        Vec3 near = new Vec3(Mth.clamp(mouth.x, hitbox.minX, hitbox.maxX),
                Mth.clamp(mouth.y, hitbox.minY, hitbox.maxY), Mth.clamp(mouth.z, hitbox.minZ, hitbox.maxZ));
        if (mouth.distanceToSqr(near) > 1.85) return false;
        return spider.level().clip(new ClipContext(mouth, near, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, spider)).getType() == HitResult.Type.MISS;
    }
}
