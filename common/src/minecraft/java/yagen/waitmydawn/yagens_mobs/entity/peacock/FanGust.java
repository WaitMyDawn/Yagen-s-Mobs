package yagen.waitmydawn.yagens_mobs.entity.peacock;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FanGust {
    public static final double EDGE_COSINE = .5;

    private FanGust() {}

    static boolean exposed(ServerLevel level, Player player, Vec3 origin, Vec3 look, double range, Vec3 point) {
        Vec3 ray = point.subtract(origin);
        double distance = ray.length();
        return distance <= range && ray.dot(look) >= distance * EDGE_COSINE
                && hit(level, player, origin, point).getType() == HitResult.Type.MISS;
    }

    static BlockHitResult hit(ServerLevel level, Player player, Vec3 origin, Vec3 end) {
        return level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    static void show(ServerLevel level, Vec3 origin, Vec3 look, double range, SimpleParticleType particle) {
        // With count zero the particle packet preserves the direction and range as an exact vector.
        Vec3 beam = look.scale(range);
        level.sendParticles(particle, origin.x, origin.y, origin.z, 0, beam.x, beam.y, beam.z, 1);
    }

    static void push(Vec3 origin, Vec3 look, LivingEntity target, int gale) {
        Vec3 radial = target.getBoundingBox().getCenter().subtract(origin);
        Vec3 horizontal = new Vec3(radial.x, 0, radial.z).normalize();
        if (horizontal.lengthSqr() == 0) horizontal = new Vec3(look.x, 0, look.z).normalize();
        double strength = gale * .34;
        target.push(horizontal.x * strength, gale * .08, horizontal.z * strength);
    }
}
