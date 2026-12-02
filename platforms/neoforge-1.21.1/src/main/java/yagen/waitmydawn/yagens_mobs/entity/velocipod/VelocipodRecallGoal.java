package yagen.waitmydawn.yagens_mobs.entity.velocipod;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

final class VelocipodRecallGoal extends VelocipodGoals.FlightGoal {
    VelocipodRecallGoal(Velocipod pod) {
        super(pod);
    }

    @Override
    public boolean canUse() {
        return pod.recallOwner() != null || pod.hasWhistleHover() && !pod.hasRider();
    }

    @Override
    public void tick() {
        var owner = pod.recallOwner();
        if (owner == null || owner.level() != pod.level()) return;
        var destination = owner.position().add(0, .65, 0);
        double distanceSquared = pod.distanceToSqr(owner);
        if (distanceSquared <= 3.5 * 3.5 && visible(destination)) {
            pod.finishRecall();
            return;
        }
        var offset = destination.subtract(pod.position());
        // Limit steering and line-of-sight checks to the current loaded part of the route.
        var waypoint = offset.lengthSqr() <= 16 * 16 ? destination : pod.position().add(offset.normalize().scale(16));
        int x = pod.getBlockX(), z = pod.getBlockZ();
        var target = BlockPos.containing(waypoint);
        if (pod.level().hasChunksAt(Math.min(x, target.getX()), Math.min(z, target.getZ()),
                Math.max(x, target.getX()), Math.max(z, target.getZ()))) {
            double distanceFactor = Mth.clamp((Math.sqrt(distanceSquared) - 8) / 32, 0, 1);
            flyTo(waypoint, Mth.lerp(distanceFactor, .78, 1.60));
        }
    }
}
