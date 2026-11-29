package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CoralReefCruiseGoal extends Goal {
    private static final int REEF_SEARCH_RADIUS = 8;
    private static final int HABITAT_SAMPLES = 12;
    private static final List<Direction> SHELTER_DIRECTIONS = List.of(Direction.NORTH, Direction.SOUTH,
            Direction.EAST, Direction.WEST, Direction.DOWN, Direction.UP);
    private final CoralFish fish;
    private @Nullable BlockPos reef;
    private @Nullable BlockPos lastDestination;
    private @Nullable Path route;
    private int nextSearch;
    private int nextDeparture;
    private int nextProgressCheck;
    private Vec3 lastPosition = Vec3.ZERO;

    CoralReefCruiseGoal(CoralFish fish) {
        this.fish = fish;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!fish.isInWater() || !fish.getNavigation().isDone() || fish.tickCount < nextDeparture) return false;
        deferDeparture();
        var anchor = preferredReef();
        if (anchor != null) {
            var candidates = reefDestinations(anchor);
            for (int index = 0; index < Math.min(2, candidates.size()); index++) {
                if (plan(candidates.get(index).pos())) return true;
            }
        }
        Vec3 open = BehaviorUtils.getRandomSwimmablePos(fish, 8, 3);
        return open != null && farEnough(open) && plan(BlockPos.containing(open));
    }

    @Override
    public void start() {
        if (route != null && fish.getNavigation().moveTo(route, .76)) {
            lastDestination = route.getTarget();
        }
        lastPosition = fish.position();
        nextProgressCheck = fish.tickCount + 35;
    }

    @Override
    public boolean canContinueToUse() {
        return fish.isInWater() && !fish.getNavigation().isDone();
    }

    @Override
    public void tick() {
        if (fish.tickCount < nextProgressCheck) return;
        if (fish.distanceToSqr(lastPosition) < .45 * .45) fish.getNavigation().stop();
        lastPosition = fish.position();
        nextProgressCheck = fish.tickCount + 35;
    }

    @Override
    public void stop() {
        fish.getNavigation().stop();
        route = null;
        deferDeparture();
    }

    private void deferDeparture() {
        nextDeparture = fish.tickCount + 24 + fish.getRandom().nextInt(32);
    }

    private @Nullable BlockPos preferredReef() {
        var level = fish.level();
        var matchingCoral = fish.variant().reefBlock();
        if (reef != null && fish.distanceToSqr(Vec3.atCenterOf(reef)) <= 12 * 12
                && level.hasChunkAt(reef) && level.getBlockState(reef).is(matchingCoral)) {
            return reef;
        }
        reef = null;
        if (fish.tickCount < nextSearch) return null;
        nextSearch = fish.tickCount + 120 + fish.getRandom().nextInt(81);
        var origin = fish.blockPosition();
        for (BlockPos pos : BlockPos.withinManhattan(origin, REEF_SEARCH_RADIUS, REEF_SEARCH_RADIUS, REEF_SEARCH_RADIUS)) {
            if (pos.distManhattan(origin) > REEF_SEARCH_RADIUS) break;
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(matchingCoral)) {
                reef = pos.immutable();
                break;
            }
        }
        return reef;
    }

    private List<Destination> reefDestinations(BlockPos anchor) {
        var level = fish.level();
        var random = fish.getRandom();
        var matchingCoral = fish.variant().reefBlock();
        var candidates = new ArrayList<Destination>(HABITAT_SAMPLES);
        for (int index = 0; index < HABITAT_SAMPLES; index++) {
            var pos = anchor.offset(random.nextInt(9) - 4, random.nextInt(5) - 2, random.nextInt(9) - 4);
            if (!level.hasChunkAt(pos) || !level.getFluidState(pos).is(FluidTags.WATER)
                    || !farEnough(Vec3.atBottomCenterOf(pos))) continue;

            int walls = 0;
            int score = 0;
            for (Direction direction : SHELTER_DIRECTIONS) {
                for (int step = 1; step <= 3; step++) {
                    var neighbor = pos.relative(direction, step);
                    if (!level.hasChunkAt(neighbor)) break;
                    var state = level.getBlockState(neighbor);
                    if (state.is(matchingCoral)) {
                        walls++;
                        score += 4 - step;
                        break;
                    }
                    if (!state.getFluidState().is(FluidTags.WATER)) break;
                }
            }
            // Several matching sides identify a pocket, even when a single closer block has a higher proximity score.
            score += Math.max(0, walls - 1) * 5;
            if (lastDestination != null && lastDestination.distSqr(pos) < 4) score -= 4;
            candidates.add(new Destination(pos, score));
        }
        candidates.sort(Comparator.comparingInt(Destination::score).reversed());
        return candidates;
    }

    private boolean farEnough(Vec3 point) {
        return point.subtract(fish.position()).horizontalDistanceSqr() >= 9;
    }

    private boolean plan(BlockPos destination) {
        Path path = fish.getNavigation().createPath(destination, 0);
        if (path == null || !path.canReach() || path.isDone()) return false;
        route = path;
        return true;
    }

    private record Destination(BlockPos pos, int score) {}
}
