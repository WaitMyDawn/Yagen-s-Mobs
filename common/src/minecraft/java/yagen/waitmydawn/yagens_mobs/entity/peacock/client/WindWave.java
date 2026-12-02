package yagen.waitmydawn.yagens_mobs.entity.peacock.client;

import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.entity.peacock.FanGust;

final class WindWave {
    static final int LIFETIME = 18;
    private static final int STREAK_COUNT = 19;
    private final Vec3 origin;
    private final Streak[] streaks;

    WindWave(Vec3 origin, Vec3 beam, Function<Vec3, BlockHitResult> trace) {
        this.origin = origin;
        double range = Math.min(10, beam.length());
        if (range < .05) {
            streaks = new Streak[0];
            return;
        }

        Vec3 forward = beam.normalize();
        Vec3 right = forward.cross(Math.abs(forward.y) > .98 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(forward);
        RandomSource random = RandomSource.create();
        streaks = new Streak[STREAK_COUNT];
        for (int index = 0; index < streaks.length; index++) {
            double pitch = Math.toRadians(-18 + 28 * random.nextDouble());
            double halfAngle = Math.acos(FanGust.EDGE_COSINE / Math.cos(pitch));
            double angle = ((index + .20 + .60 * random.nextDouble()) * 2 / streaks.length - 1) * halfAngle;
            Vec3 direction = forward.scale(Math.cos(angle) * Math.cos(pitch))
                    .add(right.scale(Math.sin(angle) * Math.cos(pitch))).add(up.scale(Math.sin(pitch)));
            // Early central streaks stay ahead of a walking or sprinting caster's camera.
            boolean leading = Math.abs(index - streaks.length / 2) <= 1;
            boolean extendsToEdge = leading || index == 0 || index == streaks.length - 1;
            double distance = range * (extendsToEdge ? 1 : .61 + .35 * random.nextDouble());
            BlockHitResult hit = trace.apply(origin.add(direction.scale(distance)));
            double limit = hit.getType() == HitResult.Type.MISS ? distance + .4 : hit.getLocation().distanceTo(origin) - .10;
            int delay = random.nextInt(leading ? 2 : 5);
            int travelTicks = leading ? 7 + random.nextInt(2) : 9 + random.nextInt(4);
            streaks[index] = new Streak(direction, distance, limit, delay, travelTicks,
                    .14F + .08F * random.nextFloat(), .54F + .20F * random.nextFloat());
        }
    }

    void draw(float time, Vec3 camera, Quaternionf view, TileRenderer renderer) {
        Vec3 relative = origin.subtract(camera);
        Vector3f screenX = new Vector3f(1, 0, 0).rotate(view);
        Vector3f screenY = new Vector3f(0, 1, 0).rotate(view);
        for (Streak streak : streaks) {
            float age = time - streak.delay;
            if (age <= 0 || age >= streak.travelTicks + 2) continue;
            double distance = streak.distance * Math.min(1, age / streak.travelTicks);
            if (distance < .32 || distance >= streak.limit) continue;

            float fade = Math.min(1, (streak.travelTicks + 2 - age) / 4);
            float visibility = streak.opacity * fade * (float) Math.min(1, (streak.limit - distance) / .4);
            Vec3 path = streak.direction;
            float motionX = (float) (path.x * screenX.x + path.y * screenX.y + path.z * screenX.z);
            float motionY = (float) (path.x * screenY.x + path.y * screenY.y + path.z * screenY.z);
            float roll = (float) Mth.atan2(motionY, motionX);
            renderer.draw(relative.add(path.scale(distance)), new Quaternionf(view).rotateZ(roll), streak.scale, visibility);
        }
    }

    @FunctionalInterface
    interface TileRenderer {
        void draw(Vec3 center, Quaternionf rotation, float scale, float opacity);
    }

    private record Streak(Vec3 direction, double distance, double limit, int delay, int travelTicks,
                          float scale, float opacity) {}
}
