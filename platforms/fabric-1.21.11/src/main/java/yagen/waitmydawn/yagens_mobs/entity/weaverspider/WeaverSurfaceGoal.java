package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.ArrayList;
import java.util.EnumSet;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class WeaverSurfaceGoal extends Goal {
    private static final double ARRIVAL = .018;
    private final WeaverSpider spider;
    private final boolean hunting;
    private WeaverSurfacePath.Route route;
    private LivingEntity target;
    private Vec3 targetPosition;
    private int index;
    private int turnTick;
    private int linger;
    private boolean returning;
    private long nextSearch;
    private long nextAttempt;
    private long nextBite;

    WeaverSurfaceGoal(WeaverSpider spider, boolean hunting) {
        this.spider = spider;
        this.hunting = hunting;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        long now = spider.level().getGameTime();
        if (now < nextAttempt || spider.isInWater() || spider.isInLava()) return false;
        target = spider.getTarget();
        if (!hunting) {
            if (target != null || !spider.onGround()) return false;
            nextAttempt = now + 160 + spider.getRandom().nextInt(101);
            route = WeaverSurfacePath.roam(spider);
            return route != null;
        }
        var mounted = spider.surfaceContact();
        if (!validTarget() || mounted == null && target.getY() - spider.getY() < .95) return false;
        nextAttempt = now + 28 + spider.getRandom().nextInt(13);
        return plan(now, mounted);
    }

    @Override
    public boolean canContinueToUse() {
        return route != null && !spider.isInWater() && !spider.isInLava()
                && (hunting ? validTarget() : spider.getTarget() == null);
    }

    private boolean validTarget() {
        double range = spider.getAttributeValue(Attributes.FOLLOW_RANGE);
        return target != null && target == spider.getTarget() && target.isAlive() && spider.canAttack(target)
                && spider.distanceToSqr(target) <= range * range;
    }

    private boolean plan(long now, WeaverSurfacePath.Contact mounted) {
        nextSearch = now + 24 + spider.getRandom().nextInt(9);
        targetPosition = target.position();
        route = WeaverSurfacePath.pursue(spider, mounted, target);
        index = -1;
        turnTick = 0;
        return route != null;
    }

    @Override
    public void start() {
        spider.getNavigation().stop();
        spider.setAggressive(hunting);
        index = -1;
        turnTick = 0;
        returning = false;
        linger = 26 + spider.getRandom().nextInt(25);
    }

    @Override
    public void stop() {
        route = null;
        spider.setAggressive(false);
        spider.releaseSurface();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (route == null || !(spider.level() instanceof ServerLevel level)) return;
        var mounted = spider.surfaceContact();
        if (mounted != null && !WeaverSurfacePath.supports(level, mounted.face())) {
            stop();
            return;
        }
        long now = level.getGameTime();
        if (hunting) {
            if (!validTarget()) {
                stop();
                return;
            }
            if (WeaverSurfacePath.canBite(spider, target)) {
                spider.faceSurfaceTarget(target.getEyePosition().subtract(spider.getBoundingBox().getCenter()));
                if (now >= nextBite) {
                    nextBite = now + 20;
                    spider.swing(InteractionHand.MAIN_HAND);
                    spider.doHurtTarget(level, target);
                }
                return;
            }
            if (now >= nextSearch && (index >= route.steps().size() || targetPosition.distanceToSqr(target.position()) > 2.25)
                    && !plan(now, mounted)) {
                stop();
                return;
            }
        }
        if (index < 0) {
            var start = route.start();
            if (moveOnFace(start, start.feet().subtract(spider.position()), false)) index = 0;
        } else if (index < route.steps().size()) {
            follow(route.steps().get(index));
        } else if (!hunting) {
            restOrReturn();
        } else {
            spider.faceSurfaceTarget(target.getEyePosition().subtract(spider.getBoundingBox().getCenter()));
        }
    }

    private void restOrReturn() {
        spider.faceSurfaceTarget(Vec3.ZERO);
        if (returning) {
            stop();
            return;
        }
        if (linger-- > 0) return;
        var outward = route.steps();
        var steps = new ArrayList<WeaverSurfacePath.Step>(outward.size());
        for (int i = outward.size() - 1; i >= 0; i--) steps.add(outward.get(i).reversed());
        route = new WeaverSurfacePath.Route(steps.getFirst().from(), steps);
        index = 0;
        returning = true;
    }

    private void follow(WeaverSurfacePath.Step step) {
        var from = step.from();
        var to = step.to();
        if (!WeaverSurfacePath.supports(spider.level(), from.face())
                || !WeaverSurfacePath.supports(spider.level(), to.face())) {
            stop();
            return;
        }
        if (step.corner() == null) {
            if (moveOnFace(to, to.feet().subtract(spider.position()), true)) index++;
            return;
        }

        Vec3 corner = step.corner();
        double initialLeg = from.feet().distanceTo(corner);
        double length = step.length();
        double finalLeg = length - initialLeg;
        double speed = spider.isBaby() ? .087 : .126;
        // Even coincident contact points need time for the front legs to transfer to the new face.
        int duration = Math.max(10, Mth.ceil(initialLeg / speed) + Mth.ceil(finalLeg / speed));
        int initialTicks = initialLeg < 1e-5 ? 0 : finalLeg < 1e-5 ? duration
                : Math.clamp((int) Math.round(duration * initialLeg / length), 1, duration - 1);
        int nextTick = turnTick + 1;
        double progress = (double) turnTick / duration;
        // Separate the two legs of the turn so a tick cannot cut diagonally through the solid corner.
        Vec3 destination = nextTick <= initialTicks
                ? from.feet().lerp(corner, (double) nextTick / initialTicks)
                : corner.lerp(to.feet(), (double) (nextTick - initialTicks) / (duration - initialTicks));
        boolean outside = from.face().block().equals(to.face().block());
        Vec3 oldNormal = from.face().normal();
        Vec3 newNormal = to.face().normal();
        Vec3 early = initialLeg < ARRIVAL ? newNormal.scale(outside ? 1 : -1)
                : corner.subtract(from.feet()).normalize();
        Vec3 late = length - initialLeg < ARRIVAL ? oldNormal.scale(outside ? -1 : 1)
                : to.feet().subtract(corner).normalize();
        Vec3 delta = destination.subtract(spider.position());
        if (!advance(delta)) return;
        if (nextTick >= duration) {
            spider.driveSurface(to, newNormal, late, false, true);
            turnTick = 0;
            index++;
        } else {
            var normal = oldNormal.lerp(newNormal, progress).normalize();
            spider.driveSurface(progress < .5 ? from : to, normal, early.lerp(late, progress), true, true);
            turnTick = nextTick;
        }
    }

    private boolean moveOnFace(WeaverSurfacePath.Contact contact, Vec3 remaining, boolean continuing) {
        if (!WeaverSurfacePath.supports(spider.level(), contact.face())) {
            stop();
            return false;
        }
        double distance = remaining.length();
        double speed = contact.face().support() == Direction.DOWN ? .19
                : (hunting ? .122 : .106) * (spider.isBaby() ? .73 : 1);
        Vec3 delta = distance > speed ? remaining.scale(speed / distance) : remaining;
        if (!advance(delta)) return false;
        spider.driveSurface(contact, contact.face().normal(), remaining, false, continuing || distance > ARRIVAL);
        return distance <= speed;
    }

    private boolean advance(Vec3 delta) {
        if (!WeaverSurfacePath.clear(spider.level(), spider.getBoundingBox(), delta)) {
            stop();
            return false;
        }
        Vec3 expected = spider.position().add(delta);
        spider.advanceOnSurface(delta);
        if (spider.position().distanceToSqr(expected) <= .04 * .04) return true;
        stop();
        return false;
    }
}
