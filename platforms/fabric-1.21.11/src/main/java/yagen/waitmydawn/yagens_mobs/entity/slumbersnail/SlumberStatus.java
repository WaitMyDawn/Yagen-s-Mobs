package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.Arrays;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

public final class SlumberStatus extends MobEffect {
    private static final int RESISTANCE_TICKS = 10 * 60 * 20;
    private static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE, SlumberSnails.id("slumber_immune"));

    SlumberStatus() {
        super(MobEffectCategory.HARMFUL, 0xAB83BC);
    }

    public static boolean eligible(LivingEntity target) {
        return target.isAlive() && !target.getType().builtInRegistryHolder().is(IMMUNE)
                && (target instanceof Mob || target instanceof Player player && !player.isSpectator());
    }

    public static boolean sleeping(LivingEntity target) {
        return target.hasEffect(SlumberSnails.SLUMBER);
    }

    public static boolean isSlumber(MobEffectInstance effect) {
        return effect.getEffect().is(SlumberSnails.SLUMBER.key());
    }

    public static long[] activeMarks(LivingEntity target, ServerLevel level) {
        long[] stored = target.getAttached(SlumberSnails.RESISTANCE);
        if (stored == null) return new long[0];
        long now = level.getGameTime();
        long[] active = Arrays.stream(stored).filter(expiry -> expiry > now).toArray();
        if (active.length == 0) target.removeAttached(SlumberSnails.RESISTANCE);
        else if (active.length < stored.length) target.setAttached(SlumberSnails.RESISTANCE, active);
        return active;
    }

    public static int shorten(MobEffectInstance incoming, int marks) {
        // An explicitly infinite effect is unmodified. Commands with finite durations use the same resistance.
        return incoming.isInfiniteDuration() ? incoming.getDuration()
                : shortenFinite(incoming.getDuration(), marks);
    }

    static int shortenFinite(int duration, int marks) {
        return duration >> Math.min(31, marks);
    }

    static boolean applySprayDose(LivingEntity target, Entity source, int duration) {
        var effect = target.getEffect(SlumberSnails.SLUMBER);
        if (duration == 0 || effect != null && (effect.isInfiniteDuration() || effect.getDuration() >= duration)) {
            return false;
        }
        return target.addEffect(new SprayDose(duration), source);
    }

    public static final class SprayDose extends MobEffectInstance {
        private SprayDose(int duration) {
            super(SlumberSnails.SLUMBER, duration);
        }
    }

    public static void record(LivingEntity target, ServerLevel level, long[] marks) {
        long[] updated = Arrays.copyOf(marks, marks.length + 1);
        updated[marks.length] = level.getGameTime() + RESISTANCE_TICKS;
        target.setAttached(SlumberSnails.RESISTANCE, updated);
    }

    @Override
    public void onEffectStarted(LivingEntity target, int amplifier) {
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setAggressive(false);
            stopMovement(mob);
        }
        super.onEffectStarted(target, amplifier);
    }

    public static void stopMovement(Mob mob) {
        mob.setXxa(0);
        mob.setYya(0);
        mob.setZza(0);
        mob.setJumping(false);
    }

    public static void wakeOnHit(LivingEntity target, DamageSource source) {
        if (sleeping(target) && isAttack(source)) {
            target.removeEffect(SlumberSnails.SLUMBER);
        }
    }

    static boolean allowsDamage(DamageSource source) {
        return !(source.getDirectEntity() instanceof Mob attacker && sleeping(attacker) && isAttack(source));
    }

    private static boolean isAttack(DamageSource source) {
        return source.getDirectEntity() instanceof LivingEntity
                || source.getDirectEntity() instanceof Projectile
                || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypeTags.IS_EXPLOSION);
    }
}
