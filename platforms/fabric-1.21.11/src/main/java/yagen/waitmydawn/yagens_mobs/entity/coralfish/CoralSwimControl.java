package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;

final class CoralSwimControl extends SmoothSwimmingMoveControl {
    private final CoralFish fish;

    CoralSwimControl(CoralFish fish) {
        super(fish, 40, 16, .85F, .12F, false);
        this.fish = fish;
    }

    @Override
    public void tick() {
        super.tick();
        if (!fish.isInWater()) return;

        var path = fish.getNavigation().getPath();
        if (operation != Operation.MOVE_TO || path == null || path.isDone()) {
            fish.setXRot(rotlerp(fish.getXRot(), 0, 4));
            return;
        }

        double dx = wantedX - fish.getX();
        double dz = wantedZ - fish.getZ();
        double horizontal = Math.hypot(dx, dz);
        if (horizontal < .15) return;

        float heading = (float) Math.toDegrees(Mth.atan2(dz, dx)) - 90;
        float error = Math.abs(Mth.wrapDegrees(heading - fish.getYRot()));
        float thrust = 1 - Mth.clamp((error - 12) / 50, 0, 1);
        if (path.getNextNodeIndex() == path.getNodeCount() - 1) {
            thrust *= (float) Mth.clamp(horizontal / 1.5, .25, 1);
        }
        fish.setZza(fish.zza * thrust);
        if (error > 30) {
            // Shed momentum before changing heading so a close waypoint does not become an orbit.
            fish.setDeltaMovement(fish.getDeltaMovement().multiply(.6, .9, .6));
        }
    }
}
