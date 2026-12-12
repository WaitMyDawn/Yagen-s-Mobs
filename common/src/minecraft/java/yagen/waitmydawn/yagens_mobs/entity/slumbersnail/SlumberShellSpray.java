package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yagen.waitmydawn.yagens_mobs.registries.ModSounds;

final class SlumberShellSpray {
    static final int USE_TICKS = 4 * 20;
    private static final int PULSE_INTERVAL = 4;
    private static final double MIN_RANGE = 8;
    private static final double MAX_RANGE = 16;
    private static final int SLEEP_PER_CONTACT_TICK = 10;
    private static final double MAX_RADIUS = 1.5;
    private final Map<UUID, Exposure> exposures = new HashMap<>();
    private int ticks;

    int elapsed() {
        return ticks;
    }

    void tick(ServerLevel level, ServerPlayer player, boolean living, ParticleOptions spores, Predicate<BlockPos> canEdit) {
        ticks++;
        boolean pulse = (ticks - 1) % PULSE_INTERVAL == 0 || ticks == USE_TICKS;
        if (!living && !pulse) return;
        double range = Mth.lerp((double) (ticks - 1) / (USE_TICKS - 1), MIN_RANGE, MAX_RANGE);
        Vec3 eye = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        Vec3 end = level.clip(new ClipContext(eye, eye.add(direction.scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
        SprayVolume volume = new SprayVolume(eye, direction, eye.distanceTo(end), range);
        AABB bounds = new AABB(eye, end).inflate(MAX_RADIUS);
        if (pulse) {
            showSpray(level, player, living, spores, volume);
            extinguishBlocks(level, player, volume, bounds, canEdit);
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds, candidate ->
                candidate != player && candidate.isAlive() && (candidate.isOnFire() || living && SlumberStatus.eligible(candidate)))) {
            Vec3 contact = volume.contact(target.getBoundingBox());
            if (!volume.visible(level, player, contact)) continue;
            if (target.isOnFire()) target.extinguishFire();
            if (living && SlumberStatus.eligible(target)) {
                exposures.computeIfAbsent(target.getUUID(), id ->
                        new Exposure(SlumberStatus.activeMarks(target, level).length)).apply(level, player, target);
            }
        }
    }

    private void showSpray(ServerLevel level, ServerPlayer player, boolean living, ParticleOptions spores, SprayVolume volume) {
        if (ticks % 12 == 1) {
            level.playSound(null, player, living ? ModSounds.SLUMBER_SNAIL_SPORE_SPRAY.get() : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS, living ? .55F : .35F, living ? 1.15F : 1.5F);
        }
        ParticleOptions particles = living ? spores : ParticleTypes.CLOUD;
        for (double distance = .5; distance < volume.length(); distance += 1) {
            Vec3 point = volume.start().add(volume.direction().scale(distance));
            double spread = volume.radius(distance) * .32;
            level.sendParticles(particles, point.x, point.y - .12, point.z, 5, spread, spread, spread, .025);
        }
    }

    private static void extinguishBlocks(ServerLevel level, ServerPlayer player, SprayVolume volume, AABB bounds, Predicate<BlockPos> canEdit) {
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (level.isOutsideBuildHeight(pos) || !SporeFire.burning(level, pos)) continue;
            Vec3 flame = Vec3.atCenterOf(pos);
            if ((volume.visible(level, player, flame) || volume.visible(level, player, flame.add(0, .36, 0)))
                    && canEdit.test(pos)) {
                SporeFire.extinguishBlock(level, pos);
            }
        }
    }

    private static final class Exposure {
        private final int existingMarks;
        private int contactTicks;
        private boolean marked;

        private Exposure(int existingMarks) {
            this.existingMarks = existingMarks;
        }

        private void apply(ServerLevel level, ServerPlayer player, LivingEntity target) {
            int duration = SlumberStatus.shortenFinite(++contactTicks * SLEEP_PER_CONTACT_TICK, existingMarks);
            if (SlumberStatus.applySprayDose(target, player, duration) && !marked) {
                SlumberStatus.record(target, level, SlumberStatus.activeMarks(target, level));
                marked = true;
            }
        }
    }

    private record SprayVolume(Vec3 start, Vec3 direction, double length, double range) {
        private double radius(double distance) {
            return Mth.lerp(distance / range, .35, MAX_RADIUS);
        }

        private Vec3 contact(AABB box) {
            double along = Math.max(0, Math.min(length, box.getCenter().subtract(start).dot(direction)));
            Vec3 axis = start.add(direction.scale(along));
            return new Vec3(Math.max(box.minX, Math.min(box.maxX, axis.x)),
                    Math.max(box.minY, Math.min(box.maxY, axis.y)),
                    Math.max(box.minZ, Math.min(box.maxZ, axis.z)));
        }

        private boolean contains(Vec3 point) {
            Vec3 delta = point.subtract(start);
            double distance = delta.dot(direction);
            if (distance < 0 || distance > length) return false;
            double radius = radius(distance);
            return delta.subtract(direction.scale(distance)).lengthSqr() <= radius * radius;
        }

        private boolean visible(ServerLevel level, ServerPlayer player, Vec3 point) {
            return contains(point) && SporeFire.unobstructed(level, player, start, point);
        }
    }
}
