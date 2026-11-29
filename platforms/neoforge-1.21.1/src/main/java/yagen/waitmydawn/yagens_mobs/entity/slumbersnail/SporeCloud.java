package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.registries.ModSounds;

public final class SporeCloud extends Entity {
    static final int STAGES = 8;
    static final double MAX_RADIUS = 2.5;
    private static final double MAX_HEIGHT_RADIUS = 1.4;
    private static final EntityDataAccessor<Integer> STAGE =
            SynchedEntityData.defineId(SporeCloud.class, EntityDataSerializers.INT);
    private static final DustParticleOptions LILAC = new DustParticleOptions(new Vector3f(.71F, .46F, .83F), .92F);
    private static final DustParticleOptions LIGHT = new DustParticleOptions(new Vector3f(.91F, .75F, .89F), .62F);

    private final Set<UUID> exposed = new HashSet<>();
    private long born = Long.MIN_VALUE;
    private int bottled;
    private @Nullable UUID sourceId;

    public SporeCloud(EntityType<? extends SporeCloud> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    static void emit(ServerLevel level, SlumberSnail source, Vec3 origin, Vec3 aim) {
        Vec3 end = level.clip(new ClipContext(origin, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source))
                .getLocation();
        var cloud = SlumberSnails.CLOUD.get().create(level);
        if (cloud == null) return;
        // Back off from a hit face so the center is on the visible side of the obstacle.
        Vec3 ray = end.subtract(origin);
        Vec3 center = end.subtract(ray.normalize().scale(Math.min(.08, ray.length())));
        cloud.setPos(center);
        cloud.born = level.getGameTime();
        cloud.sourceId = source.getUUID();
        if (!level.addFreshEntity(cloud)) return;
        SporeFire.extinguish(level, source, center);
        level.playSound(null, origin.x, origin.y, origin.z, ModSounds.SLUMBER_SNAIL_SPORE_SPRAY.get(),
                source.getSoundSource(), 1.0F, 1.0F);
        for (int i = 0; i < 13; i++) {
            double t = i / 13.0;
            Vec3 point = origin.add(ray.scale(t));
            double spread = .05 + .15 * t;
            level.sendParticles(i % 3 == 0 ? LIGHT : LILAC, point.x, point.y, point.z, 2, spread, spread, spread, .018);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STAGE, STAGES);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            emitMotes();
            return;
        }
        var server = (ServerLevel) level();
        if (born == Long.MIN_VALUE) born = server.getGameTime();
        int stage = remainingStages();
        if (stage <= 0) {
            discard();
            return;
        }
        entityData.set(STAGE, stage);
        if (tickCount % 3 == 1) expose(server, stage);
    }

    private void expose(ServerLevel level, int stage) {
        double radius = radius(stage);
        double height = heightRadius(stage);
        var bounds = new AABB(position(), position()).inflate(radius, height, radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity.isAlive()
                && !entity.getUUID().equals(sourceId) && !exposed.contains(entity.getUUID())
                && (entity.isOnFire() || SlumberStatus.eligible(entity)))) {
            AABB box = target.getBoundingBox();
            Vec3 contact = new Vec3(Mth.clamp(getX(), box.minX, box.maxX), Mth.clamp(getY(), box.minY, box.maxY),
                    Mth.clamp(getZ(), box.minZ, box.maxZ));
            Vec3 delta = contact.subtract(position());
            if (delta.multiply(1 / radius, 1 / height, 1 / radius).lengthSqr() > 1) continue;
            if (level.clip(new ClipContext(position(), contact, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    .getType() != HitResult.Type.MISS) continue;
            exposed.add(target.getUUID());
            if (target.isOnFire()) target.extinguishFire();
            if (SlumberStatus.eligible(target)) {
                target.addEffect(new MobEffectInstance(SlumberSnails.SLUMBER.getDelegate(), SlumberSnails.SLUMBER_TICKS), this);
            }
        }
    }

    private void emitMotes() {
        int stage = remainingStages();
        if (stage <= 0) return;
        double radius = radius(stage);
        double height = heightRadius(stage);
        for (int i = 0; i < 2 + stage / 2; i++) {
            double azimuth = random.nextDouble() * Math.PI * 2;
            double y = random.nextDouble() * 2 - 1;
            double distance = Math.cbrt(random.nextDouble());
            double horizontal = Math.sqrt(1 - y * y) * radius * distance;
            level().addParticle(i % 3 == 0 ? LIGHT : LILAC, getX() + Math.cos(azimuth) * horizontal,
                    getY() + y * height * distance, getZ() + Math.sin(azimuth) * horizontal, 0, 0, 0);
        }
    }

    public int remainingStages() {
        if (level().isClientSide) return entityData.get(STAGE);
        long elapsed = born == Long.MIN_VALUE ? 0 : Math.max(0L, level().getGameTime() - born) / 20;
        return Math.max(0, STAGES - (int) Math.min(STAGES, elapsed) - bottled);
    }

    boolean bottle() {
        if (level().isClientSide || !isAlive() || remainingStages() == 0) return false;
        bottled++;
        int stage = remainingStages();
        entityData.set(STAGE, stage);
        if (stage == 0) discard();
        return true;
    }

    double rayFraction(Vec3 eye, Vec3 ray, int stage) {
        // Scale the ellipsoid to a unit sphere before finding the first ray intersection.
        double radius = radius(stage);
        double height = heightRadius(stage);
        Vec3 from = eye.subtract(position()).multiply(1 / radius, 1 / height, 1 / radius);
        Vec3 direction = ray.multiply(1 / radius, 1 / height, 1 / radius);
        double c = from.lengthSqr() - 1;
        if (c <= 0) return 0;
        double a = direction.lengthSqr();
        double b = from.dot(direction);
        double discriminant = b * b - a * c;
        if (a < 1.e-9 || discriminant < 0) return Double.POSITIVE_INFINITY;
        double t = (-b - Math.sqrt(discriminant)) / a;
        return t >= 0 && t <= 1 ? t : Double.POSITIVE_INFINITY;
    }

    private static double radius(int stage) {
        return MAX_RADIUS * stage / STAGES;
    }

    private static double heightRadius(int stage) {
        return MAX_HEIGHT_RADIUS * stage / STAGES;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        born = tag.contains("BornAt", Tag.TAG_LONG) ? tag.getLong("BornAt") : level().getGameTime();
        bottled = Mth.clamp(tag.getInt("Bottled"), 0, STAGES);
        sourceId = tag.hasUUID("Source") ? tag.getUUID("Source") : null;
        exposed.clear();
        for (Tag entry : tag.getList("Exposed", Tag.TAG_INT_ARRAY)) {
            if (entry instanceof net.minecraft.nbt.IntArrayTag id && id.size() == 4) exposed.add(NbtUtils.loadUUID(entry));
        }
        entityData.set(STAGE, remainingStages());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putLong("BornAt", born == Long.MIN_VALUE ? level().getGameTime() : born);
        tag.putInt("Bottled", bottled);
        if (sourceId != null) tag.putUUID("Source", sourceId);
        var entries = new ListTag();
        exposed.forEach(uuid -> entries.add(NbtUtils.createUUID(uuid)));
        tag.put("Exposed", entries);
    }
}
