package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CoralSchoolGoal extends Goal {
    private static final int JOIN_RADIUS = 10;
    private static final int LEAVE_RADIUS = 14;
    private static final int ROUTE_INTERVAL = 10;
    private static final int STALL_TICKS = 40;
    private final CoralFish fish;
    private @Nullable CoralFish leader;
    private int nextSearch;
    private int nextRoute;
    private int excludedId = -1;
    private int excludedUntil;
    private int lastProgress;
    private Vec3 progressPosition = Vec3.ZERO;

    CoralSchoolGoal(CoralFish fish) {
        this.fish = fish;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!fish.isInWater() || fish.tickCount < nextSearch) return false;
        nextSearch = fish.tickCount + 20 + fish.getRandom().nextInt(20);
        // Ordering by runtime ID gives every follow link the same direction and rules out cycles.
        leader = fish.level().getEntitiesOfClass(CoralFish.class, fish.getBoundingBox().inflate(JOIN_RADIUS),
                        candidate -> candidate.getId() < fish.getId() && canFollow(candidate, JOIN_RADIUS)
                                && (candidate.getId() != excludedId || fish.tickCount >= excludedUntil))
                .stream().filter(fish::hasLineOfSight).min(Comparator.comparingInt(CoralFish::getId)).orElse(null);
        return leader != null;
    }

    @Override
    public boolean canContinueToUse() {
        return fish.isInWater() && leader != null && canFollow(leader, LEAVE_RADIUS);
    }

    private boolean canFollow(CoralFish candidate, int radius) {
        return candidate.isAlive() && candidate.isInWater() && candidate.variant() == fish.variant()
                && fish.distanceToSqr(candidate) <= radius * radius;
    }

    @Override
    public void start() {
        nextRoute = fish.tickCount;
        markProgress();
    }

    @Override
    public void stop() {
        leader = null;
        fish.getNavigation().stop();
    }

    @Override
    public void tick() {
        var guide = leader;
        if (guide == null || fish.tickCount < nextRoute) return;
        nextRoute = fish.tickCount + ROUTE_INTERVAL;

        Vec3 target = formationPosition(guide);
        double guideDistance = fish.distanceToSqr(guide);
        boolean seesGuide = fish.hasLineOfSight(guide);
        if (seesGuide && fish.position().distanceToSqr(target) <= 1) {
            holdPosition(guide);
            return;
        }
        var navigation = fish.getNavigation();
        Path path = seesGuide ? waterPath(BlockPos.containing(target)) : null;
        if (path == null) {
            // Narrow passages can fit the leader without leaving room for the preferred flank.
            if (seesGuide && guideDistance < 2.25 * 2.25) {
                holdPosition(guide);
                return;
            }
            path = waterPath(guide.blockPosition());
        }
        if (fish.position().distanceToSqr(progressPosition) >= .3 * .3) markProgress();
        if (path == null || fish.tickCount - lastProgress >= STALL_TICKS
                || !navigation.moveTo(path, guideDistance > 16 ? 1.12 : .91)) {
            excludedId = guide.getId();
            excludedUntil = fish.tickCount + 60;
            leader = null;
            navigation.stop();
        }
    }

    private Vec3 formationPosition(CoralFish guide) {
        int lane = Math.floorMod(fish.getId(), 9);
        double trail = 1.7 + (lane / 3) * .8;
        double flank = (lane % 3 - 1) * 1.05;
        Vec3 forward = Vec3.directionFromRotation(0, guide.getYRot());
        return guide.position().subtract(forward.scale(trail))
                .add(forward.z * flank, (lane % 2 == 0 ? .26 : -.26), -forward.x * flank);
    }

    private @Nullable Path waterPath(BlockPos pos) {
        if (!fish.level().getFluidState(pos).is(FluidTags.WATER)) return null;
        var path = fish.getNavigation().createPath(pos, 0);
        return path != null && path.canReach() ? path : null;
    }

    private void holdPosition(CoralFish guide) {
        fish.getNavigation().stop();
        fish.setDeltaMovement(fish.getDeltaMovement().scale(.5));
        fish.setYRot(Mth.approachDegrees(fish.getYRot(), guide.getYRot(), 12));
        markProgress();
    }

    private void markProgress() {
        lastProgress = fish.tickCount;
        progressPosition = fish.position();
    }
}
