package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.entity.PetHazards;

final class SporeDefenseGoal extends Goal {
    static final int DETECTION_RANGE = 8;
    private static final int MAX_APPROACH_TICKS = 30 * 20;
    private static final int WINDUP_TICKS = 11;
    private static final int SPRAY_TICKS = 41;

    private final SlumberSnail snail;
    private @Nullable LivingEntity threat;
    private @Nullable SporeFire.Target fire;
    private boolean approaching;
    private Vec3 danger = Vec3.ZERO;
    private long nextScan;
    private long nextFireScan;
    private int ticks;
    private SlumberSnail.Reaction reaction = SlumberSnail.Reaction.CALM;

    SporeDefenseGoal(SlumberSnail snail) {
        this.snail = snail;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(snail.level() instanceof ServerLevel level)) return false;
        long now = level.getGameTime();
        if (now < nextScan || !snail.onGround()) return false;
        nextScan = now + 10;
        threat = nearestThreat(now);
        fire = null;
        if (threat == null && snail.shotReady(now) && now >= nextFireScan) {
            nextFireScan = now + 30;
            fire = SporeFire.findTarget(level, snail);
        }
        return threat != null || fire != null;
    }

    private @Nullable LivingEntity nearestThreat(long now) {
        return snail.level().getEntitiesOfClass(LivingEntity.class, snail.getBoundingBox().inflate(DETECTION_RANGE),
                entity -> threatening(entity) && snail.distanceToSqr(entity) <= DETECTION_RANGE * DETECTION_RANGE
                        && (snail.shotReady(now) || snail.distanceToSqr(entity) < 9)
                        && snail.hasLineOfSight(entity))
                .stream().min(Comparator.comparingDouble(snail::distanceToSqr)).orElse(null);
    }

    private boolean threatening(LivingEntity entity) {
        return entity != snail && entity.isAlive() && entity.isOnFire()
                && !(entity instanceof Player player && player.isSpectator());
    }

    @Override
    public void start() {
        if (fire != null && fire.approach() != null) {
            change(SlumberSnail.Reaction.CALM);
            approaching = snail.getNavigation().moveTo(fire.approach(), 1.2);
            return;
        }
        danger = threat != null ? threat.position() : Vec3.atCenterOf(fire.fire());
        snail.getNavigation().stop();
        change(snail.shotReady(snail.level().getGameTime())
                ? SlumberSnail.Reaction.SPRAY : SlumberSnail.Reaction.RETREAT);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return approaching || reaction != SlumberSnail.Reaction.CALM;
    }

    @Override
    public void tick() {
        ticks++;
        if (approaching && snail.level() instanceof ServerLevel level) {
            approachFire(level);
            return;
        }
        switch (reaction) {
            case SPRAY -> spray();
            case RETREAT -> retreat();
            case TUCK -> {
                if (ticks >= 24) change(SlumberSnail.Reaction.EMERGE);
            }
            case EMERGE -> {
                if (ticks >= 23) change(SlumberSnail.Reaction.CALM);
            }
            case CALM -> { }
        }
    }

    private void approachFire(ServerLevel level) {
        if (ticks % 10 == 0) threat = nearestThreat(level.getGameTime());
        if (threat != null) {
            endApproach();
            fire = null;
            danger = threat.position();
            change(SlumberSnail.Reaction.SPRAY);
        } else if (fire == null || !SporeFire.burning(level, fire.fire()) || ticks >= MAX_APPROACH_TICKS) {
            endApproach();
        } else if (snail.onGround() && SporeFire.aim(level, snail, fire.fire()) != null) {
            endApproach();
            danger = Vec3.atCenterOf(fire.fire());
            change(SlumberSnail.Reaction.SPRAY);
        } else if (snail.getNavigation().isDone()) {
            endApproach();
        }
    }

    private void endApproach() {
        approaching = false;
        snail.getNavigation().stop();
    }

    private void spray() {
        if (ticks <= WINDUP_TICKS && snail.level() instanceof ServerLevel level) {
            Vec3 aim = currentAim(level);
            if (aim == null) {
                change(SlumberSnail.Reaction.RETREAT);
                return;
            }
            snail.face(danger);
            if (ticks == WINDUP_TICKS) {
                snail.spray(level, aim);
                snail.startShotCooldown(level.getGameTime());
            }
        }
        if (ticks >= SPRAY_TICKS) change(SlumberSnail.Reaction.RETREAT);
    }

    private @Nullable Vec3 currentAim(ServerLevel level) {
        if (threat != null) {
            if (!threatening(threat) || !snail.hasLineOfSight(threat)
                    || snail.distanceToSqr(threat) > DETECTION_RANGE * DETECTION_RANGE) return null;
            danger = threat.position();
            return danger.add(0, threat.getBbHeight() * .55, 0);
        }
        return fire == null ? null : SporeFire.aim(level, snail, fire.fire());
    }

    private void retreat() {
        if (ticks >= 26) {
            change(SlumberSnail.Reaction.CALM);
            return;
        }
        Vec3 backward = snail.position().subtract(danger).multiply(1, 0, 1).normalize().scale(.58);
        var level = snail.level();
        var step = snail.getBoundingBox().move(backward);
        BlockPos support = BlockPos.containing(snail.position().add(backward)).below();
        if (backward.lengthSqr() == 0 || !PetHazards.safe(level, step, false) || !level.noCollision(snail, step)
                || !level.getBlockState(support).isFaceSturdy(level, support, Direction.UP)) {
            change(SlumberSnail.Reaction.TUCK);
            return;
        }
        snail.face(danger);
        snail.getMoveControl().strafe(-.85F, 0);
    }

    private void change(SlumberSnail.Reaction state) {
        reaction = state;
        ticks = 0;
        snail.react(state);
    }

    @Override
    public void stop() {
        if (approaching) endApproach();
        threat = null;
        fire = null;
        change(SlumberSnail.Reaction.CALM);
    }
}
