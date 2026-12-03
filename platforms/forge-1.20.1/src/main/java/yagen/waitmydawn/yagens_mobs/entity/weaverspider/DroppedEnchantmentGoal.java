package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class DroppedEnchantmentGoal extends Goal {
    private static final int RANGE = 12;
    private static final int VERTICAL_RANGE = 4;
    private static final int SEARCH_INTERVAL = 40;
    private static final int PURSUIT_LIMIT = 160;
    private static final double REACH_SQUARED = 1.75 * 1.75;
    private final WeaverSpider spider;
    private final Map<UUID, Long> unreachable = new HashMap<>();
    private ItemEntity target;
    private Vec3 destination;
    private Path path;
    private long nextSearch;
    private long timeout;
    private long repathAt;

    DroppedEnchantmentGoal(WeaverSpider spider) {
        this.spider = spider;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        long now = spider.level().getGameTime();
        if (now < nextSearch || !spider.onGround() || !spider.readyToForage()) return false;
        nextSearch = now + SEARCH_INTERVAL + spider.getRandom().nextInt(20);
        unreachable.values().removeIf(expiry -> expiry <= now);
        var candidates = spider.level().getEntitiesOfClass(ItemEntity.class,
                spider.getBoundingBox().inflate(RANGE, VERTICAL_RANGE, RANGE),
                item -> item.onGround() && item.isAlive() && spider.distanceToSqr(item) <= RANGE * RANGE
                        && Math.abs(item.getY() - spider.getY()) <= VERTICAL_RANGE
                        && !unreachable.containsKey(item.getUUID()) && spider.canEat(item.getItem()));
        candidates.sort(Comparator.comparingDouble(spider::distanceToSqr));
        for (int i = 0; i < Math.min(6, candidates.size()); i++) {
            var item = candidates.get(i);
            if (inReach(item) || findPath(item)) {
                target = item;
                return true;
            }
            unreachable.put(item.getUUID(), now + 200);
        }
        return false;
    }

    private boolean findPath(ItemEntity item) {
        var candidate = spider.getNavigation().createPath(item, 1);
        path = candidate != null && candidate.canReach() ? candidate : null;
        destination = item.position();
        return path != null;
    }

    @Override
    public void start() {
        long now = spider.level().getGameTime();
        timeout = now + PURSUIT_LIMIT;
        repathAt = now + 12;
        if (path != null) spider.getNavigation().moveTo(path, 1.08);
    }

    @Override
    public boolean canContinueToUse() {
        if (target == null || !target.isAlive() || !spider.readyToForage() || !spider.canEat(target.getItem())) return false;
        long now = spider.level().getGameTime();
        if (now < timeout && spider.distanceToSqr(target) <= RANGE * RANGE) return true;
        unreachable.put(target.getUUID(), now + 200);
        return false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (target == null) return;
        if (target.onGround() && inReach(target)) {
            spider.getLookControl().setLookAt(target);
            spider.eatDropped(target);
            stop();
            return;
        }
        long now = spider.level().getGameTime();
        if (now < repathAt || !target.onGround()) return;
        repathAt = now + 12;
        if (destination == null || target.distanceToSqr(destination) > 1 || spider.getNavigation().isDone()) {
            if (!findPath(target) || !spider.getNavigation().moveTo(path, 1.08)) {
                unreachable.put(target.getUUID(), now + 200);
                stop();
            }
        }
    }

    private boolean inReach(ItemEntity item) {
        if (spider.distanceToSqr(item) > REACH_SQUARED) return false;
        return spider.level().clip(new ClipContext(spider.getEyePosition(), item.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spider)).getType() == HitResult.Type.MISS;
    }

    @Override
    public void stop() {
        spider.getNavigation().stop();
        target = null;
        destination = null;
        path = null;
    }
}
