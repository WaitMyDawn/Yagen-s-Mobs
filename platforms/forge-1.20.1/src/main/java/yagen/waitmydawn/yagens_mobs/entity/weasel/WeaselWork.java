package yagen.waitmydawn.yagens_mobs.entity.weasel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenSupplyCredits;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenStock;

final class WeaselWork {
    private static final int FULL_SCAN_INTERVAL = 100;
    private static final int IDLE_INTERVAL = 20;
    private static final int CONTACT_TICKS = 22;
    private static final int ACTION_TIMEOUT = 200;
    private static final double INTERACTION_DISTANCE_SQUARED = 7.3;
    private static final int RECIPE_RETRY_LIMIT = 600;
    private final SnowcacheWeasel mob;
    private final Map<BlockPos, Long> unreachable = new HashMap<>();
    private List<BlockPos> positions = List.of();
    private long nextPlan;
    private long nextDiscovery;
    private long lastRevision = -1;
    private ItemStack checkedMail = ItemStack.EMPTY;
    private long timeout;
    private int interaction;
    private BlockPos lastWorkbench;
    private long nextBenchSearch;
    private long benchRetryDeadline;
    private long materialsRetryDeadline;
    private long nextSupplyPoll;
    private long supplyDeadline;
    private boolean labelledStorage;
    private Action action;

    private enum Operation { SORT_PICK, PACKAGE_PICK, SUPPLY_PICK, SORT_STORE, UNLOAD, MATERIALS, CRAFT }

    private record Action(BlockPos pos, Operation op, @Nullable ResourceLocation tab, boolean fallback,
                          @Nullable WeaselChests.Endpoint endpoint) {
        private Action(WeaselChests.Site site, Operation op, @Nullable ResourceLocation tab, boolean fallback) {
            this(site.pos(), op, tab, fallback, site.endpoint());
        }
    }

    private record WorkbenchSearch(@Nullable BlockPos ready, long retryAt) {}

    WeaselWork(SnowcacheWeasel mob) {
        this.mob = mob;
    }

    void reset() {
        nextPlan = 0;
        nextDiscovery = 0;
        lastRevision = -1;
        checkedMail = ItemStack.EMPTY;
        lastWorkbench = null;
        nextBenchSearch = 0;
        benchRetryDeadline = 0;
        materialsRetryDeadline = 0;
        nextSupplyPoll = 0;
        supplyDeadline = 0;
        action = null;
        interaction = 0;
        unreachable.clear();
        mob.getNavigation().stop();
        mob.setWorkPose(SnowcacheWeasel.Pose.NORMAL);
    }

    boolean active() {
        return action != null || mob.postRun().active();
    }

    void cancel(ServerLevel level) {
        if (action != null && interaction > 0 && action.op() != Operation.CRAFT) {
            lid(level, action.pos(), false);
        }
        mob.postRun().stop(level);
        reset();
    }

    void tick(ServerLevel level, ServerPlayer owner) {
        if (action != null) {
            advance(level, owner);
            return;
        }
        if (mob.postRun().tick(level, owner)) return;
        long now = level.getGameTime();
        if (now < nextPlan || now % 5 != mob.getId() % 5) {
            return;
        }
        WeaselTabs.prepare(level);
        BlockPos center = mob.workCenter();
        boolean rediscover = now >= nextDiscovery;
        if (rediscover) {
            positions = WeaselChests.discover(level, center, owner);
            nextDiscovery = now + FULL_SCAN_INTERVAL;
            unreachable.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
        long revision = WeaselChestRevisions.since(level, center, WeaselChests.RANGE);
        var mail = mob.postRun().carriedMail();
        if (!rediscover && mob.recipeJob() == null && mob.cargo().isEmpty()
                && mail == checkedMail && revision == lastRevision) {
            mob.postRun().poll(level, owner);
            nextPlan = now + IDLE_INTERVAL;
            return;
        }
        List<WeaselChests.Site> sites = WeaselChests.resolve(level, positions, owner).stream()
                .sorted(Comparator.comparingInt((WeaselChests.Site site) -> site.priority(mob))
                        .thenComparingDouble(site -> mob.distanceToSqr(Vec3.atCenterOf(site.pos()))))
                .toList();
        lastRevision = revision;
        checkedMail = mail;
        Action next = choose(sites, level, owner, now);
        if (next == null) {
            mob.postRun().poll(level, owner);
            nextPlan = Math.max(nextPlan, now + IDLE_INTERVAL);
            return;
        }
        if (next.op() != Operation.CRAFT || !atWorkbench(next.pos())) {
            if (!mob.onGround() && !mob.isInWater() && !mob.isInLava()) {
                // Ground navigation cannot build a path while the weasel is airborne.
                nextPlan = now + 5;
                return;
            }
            Set<BlockPos> approaches = new HashSet<>();
            Direction front = next.endpoint() == null ? null : next.endpoint().face();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (front != null && front.getAxis().isHorizontal() && front != side) continue;
                BlockPos adjacent = next.pos().relative(side);
                for (int vertical = -1; vertical <= 1; vertical++) {
                    BlockPos foot = adjacent.offset(0, vertical, 0);
                    if (level.hasChunkAt(foot) && level.getBlockState(foot).getCollisionShape(level, foot).isEmpty()) {
                        approaches.add(foot);
                    }
                }
            }
            if (!approaches.contains(mob.blockPosition())) {
                var navigation = mob.getNavigation();
                if (navigation.isDone()) {
                    // A completed path with identical nodes would be retained by moveTo.
                    navigation.stop();
                }
                var path = navigation.createPath(approaches, 0);
                if (path == null || !path.canReach() || !navigation.moveTo(path, 1.2)) {
                    backOff(next, now, FULL_SCAN_INTERVAL);
                    nextPlan = now + 5;
                    return;
                }
            }
        }
        action = next;
        timeout = now + ACTION_TIMEOUT;
    }

    private boolean reachable(BlockPos pos, long time) {
        return unreachable.getOrDefault(pos, 0L) <= time;
    }

    private @Nullable Action choose(List<WeaselChests.Site> sites, ServerLevel level, ServerPlayer owner, long now) {
        if (mob.recipeJob() != null) {
            return recipeAction(sites, level, owner, now);
        }
        var reachableSites = sites.stream().filter(site -> reachable(site.pos(), now)).toList();
        labelledStorage = reachableSites.stream().anyMatch(site -> site.label() != null);
        var supplies = supplyTargets(level, owner, reachableSites);
        var destinations = new Destinations(reachableSites, routingRanks(sites));
        mob.postRun().openBatch(level, stack -> packageRoom(destinations, stack));
        if (!mob.cargo().isEmpty()) {
            for (var target : supplies) {
                if (mob.cargo().stream().anyMatch(stack -> target.room(stack) > 0))
                    return new Action(target.site(), Operation.SORT_STORE, null, true);
            }
            BlockPos sourcePos = mob.lastPickup();
            var source = sourcePos == null ? null : WeaselChests.at(level, sourcePos, owner);
            if (mob.routedPickup() && source != null && source.endpoint().kind() != WeaselChests.Kind.OUTLET) source = null;
            return storage(reachableSites, mob.cargo(), false, source, destinations.ranks);
        }
        if (!supplies.isEmpty()) {
            for (var source : reachableSites) {
                if (ingredientPickup(source, supplies, true)) return new Action(source, Operation.SUPPLY_PICK, null, false);
            }
        }
        if (!destinations.all.isEmpty() && !mob.lootPackage().isEmpty()) {
            List<ItemStack> batch = WeaselPackUp.takeBatch(mob.lootPackage(), level.registryAccess(),
                    stack -> destination(destinations, null, stack, WeaselTabs.of(stack)) ? stack.getCount() : 0);
            if (!batch.isEmpty()) {
                mob.cargo().addAll(batch);
                mob.setLastPickup(null, false);
                mob.postRun().discardCargoOrigin();
                mob.refreshCarried();
                return storage(reachableSites, mob.cargo(), false, null, destinations.ranks);
            }
        }
        for (var source : reachableSites) {
            var mode = source.mode(mob);
            if (!mode.take() || source.endpoint().kind() == WeaselChests.Kind.GRID) continue;
            if (source.first() < 0) continue;
            var sourceTab = source.category();
            int firstSortable = source.firstSortableSlot(mode);
            boolean physical = source.endpoint().kind() == WeaselChests.Kind.BOX;
            for (int slot = physical ? 0 : firstSortable; slot < source.items().size(); slot++) {
                var stack = source.items().peek(slot);
                if (physical && WeaselPackUp.isPackage(stack)) {
                    var edit = WeaselPackUp.unpack(stack, level.registryAccess(), item -> packageRoom(destinations, item));
                    if (edit != null && source.items().replace(slot, stack, edit.packageStack(), true)) {
                        return new Action(source, Operation.PACKAGE_PICK, null, false);
                    }
                    continue;
                }
                if (slot < firstSortable) continue;
                if (stack.isEmpty() || source.items().take(slot, stack.getCount(), true).isEmpty()) continue;
                var tab = WeaselTabs.of(stack);
                if (mode != WeaselChests.Mode.TAKE && source.matchesPrimary(stack, sourceTab)) continue;
                if (destination(destinations, source, stack, tab)) {
                    return new Action(source, Operation.SORT_PICK, tab, false);
                }
            }
        }
        return null;
    }

    private static int packageRoom(Destinations targets, ItemStack stack) {
        var batch = stack.copyWithCount(WeaselPackUp.BATCH_SIZE * stack.getMaxStackSize());
        int room = 0;
        for (var site : targets.all) {
            room = Math.max(room, site.room(batch, true));
            if (room >= batch.getCount()) break;
        }
        return room;
    }

    private boolean unpackAt(ServerLevel level, ServerPlayer owner, WeaselChests.Site source) {
        if (!source.mode(mob).take() || source.endpoint().kind() != WeaselChests.Kind.BOX || !mob.cargo().isEmpty()) {
            return false;
        }
        var sites = WeaselChests.resolve(level, positions, owner);
        var available = sites.stream().filter(site -> reachable(site.pos(), level.getGameTime())).toList();
        var targets = new Destinations(available, routingRanks(sites));
        for (int slot = 0; slot < source.items().size(); slot++) {
            var stack = source.items().peek(slot);
            var edit = WeaselPackUp.unpack(stack, level.registryAccess(), item -> packageRoom(targets, item));
            if (edit == null || !source.items().replace(slot, stack, edit.packageStack(), false)) continue;
            mob.cargo().addAll(edit.cargo());
            mob.setLastPickup(null, false);
            mob.postRun().discardCargoOrigin();
            mob.refreshCarried();
            WeaselChests.worked(mob, source);
            return true;
        }
        return false;
    }

    private record SupplyTarget(WeaselChests.Site site, ToIntFunction<ItemStack> need) {
        int room(ItemStack stack) {
            int amount = need.applyAsInt(stack);
            return amount <= 0 ? 0 : site.items().insert(stack.copyWithCount(amount), true);
        }
    }

    private static List<SupplyTarget> supplyTargets(ServerLevel level, ServerPlayer owner, List<WeaselChests.Site> sites) {
        var requests = KitchenStock.supplyRequests(level, owner);
        var targets = new ArrayList<SupplyTarget>();
        for (var site : sites) {
            var cabinet = site.cabinet();
            if (cabinet == null) continue;
            var need = requests.apply(cabinet);
            if (need != null) targets.add(new SupplyTarget(site, need));
        }
        return targets;
    }

    private boolean ingredientPickup(WeaselChests.Site source, List<SupplyTarget> targets, boolean simulate) {
        if (!source.mode(mob).take() || source.endpoint().kind() == WeaselChests.Kind.GRID) return false;
        for (int slot = 0; slot < source.items().size(); slot++) {
            var stack = source.items().peek(slot);
            if (stack.isEmpty()) continue;
            for (var target : targets) {
                int amount = target.room(stack);
                if (amount == 0) continue;
                var taken = source.items().take(slot, amount, simulate);
                if (taken.isEmpty()) continue;
                if (!simulate) {
                    mob.cargo().add(taken);
                    mob.setLastPickup(source.pos(), source.routed());
                    mob.refreshCarried();
                    WeaselChests.worked(mob, source);
                }
                return true;
            }
        }
        return false;
    }

    private boolean supplyCabinet(ServerLevel level, ServerPlayer owner, WeaselChests.Site site) {
        var cabinet = site.cabinet();
        if (cabinet == null) return false;
        boolean changed = false;
        for (var stack : mob.cargo()) {
            // Re-evaluate after every insertion: stock and the selected recipe can change while a weasel travels.
            var need = KitchenStock.supplyRequests(level, owner).apply(cabinet);
            if (need == null) break;
            int amount = need.applyAsInt(stack);
            if (amount <= 0) continue;
            int moved = 0;
            var credits = KitchenSupplyCredits.of(cabinet);
            for (int slot = 0; slot < site.items().size() && moved < amount; slot++) {
                int accepted = site.items().insert(slot, stack, amount - moved, false);
                if (accepted > 0 && credits != null)
                    credits.add(cabinet, slot, owner.getUUID(), accepted);
                moved += accepted;
            }
            if (moved <= 0) continue;
            stack.shrink(moved);
            changed = true;
        }
        if (changed) {
            mob.cargo().removeIf(ItemStack::isEmpty);
            mob.refreshCarried();
            cabinet.openForStockAccess();
            mob.postRun().sortedMail(owner);
        }
        return changed;
    }

    private @Nullable Action recipeAction(List<WeaselChests.Site> sites, ServerLevel level, ServerPlayer owner, long now) {
        var recipe = mob.recipeJob();
        if (!recipe.started()) {
            if (!mob.pendingUnload().isEmpty()) {
                // Check one stack beyond double-chest capacity so oversized loads cannot appear to fit.
                var reachableSites = sites.stream().filter(site -> reachable(site.pos(), now)).toList();
                return storage(reachableSites, mob.pendingUnload().preview(55), true, null, Map.of());
            }
            recipe.prepare(level, sites, mob);
            nextSupplyPoll = now + 20;
        }
        boolean awaitingSupply = recipe.needsMaterials() && sites.stream().anyMatch(
                site -> site.endpoint().kind() == WeaselChests.Kind.OUTLET && site.items().awaitsSupply());
        if (awaitingSupply && supplyDeadline == 0) supplyDeadline = now + 100;
        if (awaitingSupply && now >= nextSupplyPoll && now <= supplyDeadline) {
            recipe.refreshMaterials(level, sites, mob);
            nextSupplyPoll = now + 20;
        }
        long retryMaterialsAt = Long.MAX_VALUE;
        for (var site : sites) {
            if (!site.mode(mob).take() || !recipe.canCollect(site)) {
                continue;
            }
            if (reachable(site.pos(), now)) {
                return new Action(site, Operation.MATERIALS, null, false);
            }
            retryMaterialsAt = Math.min(retryMaterialsAt, unreachable.get(site.pos()));
        }
        boolean materialsBlocked = retryMaterialsAt != Long.MAX_VALUE;
        if (materialsBlocked) {
            if (materialsRetryDeadline == 0) {
                materialsRetryDeadline = now + RECIPE_RETRY_LIMIT;
            }
            if (now < materialsRetryDeadline) {
                // The stock is present. Keep the pull plan while the affected path is in backoff.
                nextPlan = Math.min(retryMaterialsAt, materialsRetryDeadline);
                return null;
            }
        }
        if (awaitingSupply && recipe.needsMaterials() && now < supplyDeadline) {
            nextPlan = Math.min(nextSupplyPoll, supplyDeadline);
            return null;
        }
        if (recipe.canCraft(level)) {
            WorkbenchSearch bench = findWorkbench(level, mob.workCenter(), owner, now);
            if (bench.ready() != null) {
                return new Action(bench.ready(), Operation.CRAFT, null, false, null);
            }
            if (bench.retryAt() != Long.MAX_VALUE) {
                startWorkbenchRetry(now);
                if (now < benchRetryDeadline) {
                    nextPlan = Math.min(bench.retryAt(), benchRetryDeadline);
                    return null;
                }
            }
            mob.tell("no_workbench");
        }
        mob.finishRecipe(materialsBlocked);
        benchRetryDeadline = 0;
        materialsRetryDeadline = 0;
        supplyDeadline = 0;
        return null;
    }

    private WorkbenchSearch findWorkbench(ServerLevel level, BlockPos center, ServerPlayer owner, long now) {
        if (lastWorkbench != null && usableWorkbench(level, owner, lastWorkbench) && reachable(lastWorkbench, now)) {
            return new WorkbenchSearch(lastWorkbench, now);
        }
        if (now < nextBenchSearch) return new WorkbenchSearch(null, nextBenchSearch);
        nextBenchSearch = now + IDLE_INTERVAL;

        long retryAt = lastWorkbench != null && !level.hasChunkAt(lastWorkbench)
                ? now + FULL_SCAN_INTERVAL : Long.MAX_VALUE;
        BlockPos nearest = null;
        int range = WeaselChests.RANGE;
        double best = range * range + .5;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -range, -range), center.offset(range, range, range))) {
            double distance = pos.distSqr(center);
            if (distance >= best || !usableWorkbench(level, owner, pos)) continue;
            if (reachable(pos, now)) {
                nearest = pos.immutable();
                best = distance;
            } else {
                retryAt = Math.min(retryAt, unreachable.get(pos));
            }
        }
        if (nearest != null) lastWorkbench = nearest;
        return new WorkbenchSearch(nearest, retryAt);
    }

    private static boolean usableWorkbench(ServerLevel level, ServerPlayer owner, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.CRAFTING_TABLE) && level.mayInteract(owner, pos);
    }

    private boolean atWorkbench(BlockPos pos) {
        return mob.blockPosition().equals(pos.above());
    }

    private boolean withinInteractionRange(BlockPos pos) {
        return mob.distanceToSqr(Vec3.atCenterOf(pos)) <= INTERACTION_DISTANCE_SQUARED;
    }

    private void startWorkbenchRetry(long now) {
        if (benchRetryDeadline == 0) benchRetryDeadline = now + RECIPE_RETRY_LIMIT;
    }

    private void backOff(Action task, long now, int duration) {
        unreachable.put(task.pos(), now + duration);
        if (task.op() == Operation.CRAFT) {
            startWorkbenchRetry(now);
            nextBenchSearch = 0;
        }
    }

    private final class Destinations {
        final Map<ResourceLocation, List<WeaselChests.Site>> boxes = new HashMap<>();
        final Map<Item, List<WeaselChests.Site>> exact = new HashMap<>();
        final List<WeaselChests.Site> routed = new ArrayList<>();
        final List<WeaselChests.Site> all;
        final Map<Object, Integer> ranks;

        Destinations(List<WeaselChests.Site> sites, Map<Object, Integer> ranks) {
            this.ranks = ranks;
            all = sites.stream().filter(site -> site.cabinet() == null && site.mode(mob).deposit()).toList();
            for (var site : all) {
                if (site.routed()) routed.add(site);
                else if (site.label() != null && site.label().item() != null) {
                    exact.computeIfAbsent(site.label().item(), ignored -> new ArrayList<>()).add(site);
                } else {
                    boxes.computeIfAbsent(site.category(), ignored -> new ArrayList<>()).add(site);
                }
            }
        }
    }

    private boolean destination(Destinations targets, @Nullable WeaselChests.Site source, ItemStack stack,
                                ResourceLocation tab) {
        boolean outlet = source != null && source.endpoint().kind() == WeaselChests.Kind.OUTLET;
        for (var target : targets.routed) {
            if ((!outlet || canForward(source, target, targets.ranks)) && !sameStorage(source, target)
                    && target.room(stack, true) > 0) return true;
        }
        if (matching(targets.exact.get(stack.getItem()), source, stack)
                || matching(targets.boxes.get(tab), source, stack)
                || matching(targets.boxes.get(null), source, stack)) return true;
        return !outlet && (source == null || source.mode(mob) == WeaselChests.Mode.TAKE) && targets.all.stream()
                .anyMatch(target -> !sameStorage(source, target) && target.room(stack, true) > 0);
    }

    private static boolean matching(@Nullable List<WeaselChests.Site> targets, @Nullable WeaselChests.Site source, ItemStack stack) {
        return targets != null && targets.stream().anyMatch(target -> !sameStorage(source, target) && target.room(stack, false) > 0);
    }

    private Map<Object, Integer> routingRanks(List<WeaselChests.Site> sites) {
        var ranks = new HashMap<Object, Integer>();
        for (var site : sites) {
            if (site.routed() && site.mode(mob).deposit()) ranks.merge(site.endpoint().group(), site.priority(mob), Math::min);
        }
        return ranks;
    }

    private boolean canForward(WeaselChests.Site source, WeaselChests.Site target, Map<Object, Integer> ranks) {
        // Order whole inventories as well as ports. Separate outlet priorities cannot reverse a route.
        return target.priority(mob) < source.priority(mob)
                && ranks.getOrDefault(target.endpoint().group(), 1000)
                < ranks.getOrDefault(source.endpoint().group(), 1000);
    }

    private static boolean sameStorage(@Nullable WeaselChests.Site source, WeaselChests.Site target) {
        if (source == null) return false;
        return source.pos().equals(target.pos()) || source.endpoint().group().equals(target.endpoint().group())
                || source.endpoint().buffer() != null && source.endpoint().buffer().equals(target.endpoint().buffer());
    }

    private @Nullable Action storage(List<WeaselChests.Site> sites, List<ItemStack> cargo, boolean unload,
                                     @Nullable WeaselChests.Site source, Map<Object, Integer> ranks) {
        Operation op = unload ? Operation.UNLOAD : Operation.SORT_STORE;
        ResourceLocation desired = WeaselTabs.of(cargo.get(0));
        boolean fromOutlet = !unload && mob.routedPickup();
        WeaselChests.Site best = null;
        int priority = Integer.MAX_VALUE;
        int rank = Integer.MAX_VALUE;
        for (var site : sites) {
            int candidatePriority = site.priority(mob);
            if (candidatePriority > priority || site.cabinet() != null || !site.mode(mob).deposit()) continue;
            if (!unload && (site.pos().equals(mob.lastPickup()) || source != null && sameStorage(source, site))) continue;
            if (fromOutlet && site.routed() && (source == null || !canForward(source, site, ranks))) continue;
            var tab = site.category();
            int candidateRank;
            if (site.routed()) {
                candidateRank = cargo.stream().anyMatch(stack -> site.room(stack, true) > 0) ? 0 : Integer.MAX_VALUE;
            } else if (!unload && cargo.stream().anyMatch(stack -> site.matchesPrimary(stack, tab) && site.room(stack, false) > 0)) {
                candidateRank = site.label() != null && site.label().item() != null ? 1 : tab != null ? 2 : 3;
            } else if (fromOutlet) {
                continue;
            } else if (site.fitsAtEnd(cargo)) {
                candidateRank = 4;
            } else {
                candidateRank = cargo.stream().anyMatch(stack -> site.room(stack, true) > 0) ? 5 : Integer.MAX_VALUE;
            }
            if (candidateRank != Integer.MAX_VALUE && (candidatePriority < priority || candidateRank < rank)) {
                priority = candidatePriority;
                rank = candidateRank;
                best = site;
            }
        }
        if (best != null) return new Action(best, op, desired, rank == 0 || rank >= 4);
        if (!fromOutlet && source != null && source.mode(mob).deposit()
                && sites.stream().anyMatch(site -> source.pos().equals(site.pos())) && source.fitsAtEnd(cargo)) {
            return new Action(source, op, desired, true);
        }
        return null;
    }

    private void advance(ServerLevel level, ServerPlayer owner) {
        var task = action;
        boolean crafting = task.op() == Operation.CRAFT;
        if (level.getGameTime() >= timeout || !level.hasChunkAt(task.pos())
                || crafting && !usableWorkbench(level, owner, task.pos())) {
            abandon(level, task);
            return;
        }
        if (interaction == 0) {
            if (!mob.getNavigation().isDone()) {
                return;
            }
            Vec3 center = Vec3.atCenterOf(task.pos());
            if (!withinInteractionRange(task.pos())) {
                abandon(level, task);
                return;
            }
            double face = Math.atan2(center.z - mob.getZ(), center.x - mob.getX());
            mob.setYRot((float) (Math.toDegrees(face) - 90));
            mob.setYHeadRot(mob.getYRot());
            mob.setYBodyRot(mob.getYRot());
            if (crafting) {
                BlockPos above = task.pos().above();
                Vec3 standing = Vec3.atBottomCenterOf(above);
                if (!level.noCollision(mob, mob.getBoundingBox().move(standing.subtract(mob.position())))) {
                    abandon(level, task);
                    return;
                }
                mob.moveTo(standing.x, standing.y, standing.z, mob.getYRot(), 0);
            } else {
                lid(level, task.pos(), true);
            }
            mob.setWorkPose(switch (task.op()) {
                case CRAFT -> SnowcacheWeasel.Pose.CRAFT;
                // The downward reach is authored for a grounded approach at least one block above the container base.
                case SORT_PICK, PACKAGE_PICK, SUPPLY_PICK, MATERIALS -> mob.onGround() && mob.getY() >= task.pos().getY() + 1
                        ? SnowcacheWeasel.Pose.SEARCH_DOWN : SnowcacheWeasel.Pose.SEARCH;
                default -> SnowcacheWeasel.Pose.STORE;
            });
            interaction = 1;
            return;
        }
        interaction++;
        if (interaction == switch (task.op()) {
            case SORT_PICK, PACKAGE_PICK, SUPPLY_PICK, MATERIALS -> 37;
            case CRAFT, UNLOAD, SORT_STORE -> CONTACT_TICKS;
        }) {
            if (!transfer(level, owner, task)) {
                if (crafting) {
                    abandon(level, task);
                    return;
                }
                backOff(task, level.getGameTime(), IDLE_INTERVAL);
            }
        }
        int length = switch (task.op()) {
            case SORT_PICK, PACKAGE_PICK, SUPPLY_PICK, MATERIALS -> 61;
            case CRAFT -> 38;
            default -> 42;
        };
        if (interaction >= length) {
            if (crafting) {
                var job = mob.recipeJob();
                // Keep the station and animation while actual crafting work is ready at this table.
                if (withinInteractionRange(task.pos()) && job != null && job.canCraft(level)) {
                    interaction = 1;
                    timeout = level.getGameTime() + ACTION_TIMEOUT;
                    return;
                }
            } else {
                lid(level, task.pos(), false);
            }
            action = null;
            interaction = 0;
            nextPlan = level.getGameTime() + 5;
            mob.setWorkPose(SnowcacheWeasel.Pose.NORMAL);
        }
    }

    private boolean transfer(ServerLevel level, ServerPlayer owner, Action task) {
        if (task.op() == Operation.CRAFT) {
            var job = mob.recipeJob();
            if (job == null || !withinInteractionRange(task.pos()) || !usableWorkbench(level, owner, task.pos())) {
                return false;
            }
            job.craft(level);
            benchRetryDeadline = 0;
            return true;
        }
        var site = WeaselChests.at(level, task.pos(), owner);
        if (site == null || !site.pos().equals(task.pos()) || !Objects.equals(task.endpoint(), site.endpoint())
                || !withinInteractionRange(task.pos())) {
            return false;
        }
        var mode = site.mode(mob);
        switch (task.op()) {
            case PACKAGE_PICK -> {
                return unpackAt(level, owner, site);
            }
            case SUPPLY_PICK -> {
                if (!mob.cargo().isEmpty()) return false;
                var sites = WeaselChests.resolve(level, positions, owner).stream()
                        .filter(target -> reachable(target.pos(), level.getGameTime())).toList();
                return ingredientPickup(site, supplyTargets(level, owner, sites), false);
            }
            case SORT_PICK -> {
                if (mode.take() && mob.cargo().isEmpty()) {
                    var sourceTab = site.category();
                    Destinations targets = null;
                    if (site.routed() || site.label() != null || labelledStorage) {
                        var sites = WeaselChests.resolve(level, positions, owner);
                        var available = sites.stream().filter(target -> reachable(target.pos(), level.getGameTime())).toList();
                        targets = new Destinations(available, routingRanks(sites));
                    }
                    for (int slot = site.firstSortableSlot(mode);
                         slot < site.items().size() && mob.cargo().size() < 9; slot++) {
                        var stack = site.items().peek(slot);
                        if (!stack.isEmpty() && (site.endpoint().kind() != WeaselChests.Kind.BOX || !WeaselPackUp.isPackage(stack))
                                && WeaselTabs.of(stack).equals(task.tab())
                                && (mode == WeaselChests.Mode.TAKE || !site.matchesPrimary(stack, sourceTab))
                                && (targets == null || destination(targets, site, stack, task.tab()))) {
                            var taken = site.items().take(slot, stack.getCount(), false);
                            if (!taken.isEmpty()) mob.cargo().add(taken);
                        }
                    }
                    if (!mob.cargo().isEmpty()) {
                        mob.setLastPickup(site.pos(), site.routed());
                        mob.refreshCarried();
                        WeaselChests.worked(mob, site);
                        return true;
                    }
                }
            }
            case SORT_STORE, UNLOAD -> {
                if (site.cabinet() != null) return task.op() == Operation.SORT_STORE && supplyCabinet(level, owner, site);
                if (mode.deposit()) {
                    boolean unloading = task.op() == Operation.UNLOAD;
                    var cargo = unloading ? mob.pendingUnload().preview(Math.max(9, Math.min(55, site.items().size()))) : mob.cargo();
                    boolean changed = false;
                    for (var stack : cargo) {
                        if (!task.fallback() && !site.matchesPrimary(stack)) continue;
                        boolean labeled = !unloading && site.label() != null && site.label().matches(stack);
                        var key = unloading ? stack.copyWithCount(1) : ItemStack.EMPTY;
                        int inserted = site.deposit(stack, task.fallback());
                        if (inserted > 0) {
                            if (unloading) {
                                mob.pendingUnload().remove(key, inserted);
                            } else {
                                if (labeled) CreatureAdvancements.WEASEL_SORT.award(owner);
                                mob.postRun().sortedMail(owner);
                            }
                        }
                        changed |= inserted > 0;
                    }
                    if (!unloading) cargo.removeIf(ItemStack::isEmpty);
                    mob.refreshCarried();
                    if (changed) WeaselChests.worked(mob, site);
                    return changed;
                }
            }
            case MATERIALS -> {
                if (mode.take() && mob.recipeJob() != null) {
                    boolean changed = mob.recipeJob().collect(site);
                    mob.refreshCarried();
                    if (changed) WeaselChests.worked(mob, site);
                    return changed;
                }
            }
            default -> { }
        }
        return false;
    }

    private void abandon(ServerLevel level, Action task) {
        if (interaction > 0 && task.op() != Operation.CRAFT) {
            lid(level, task.pos(), false);
        }
        backOff(task, level.getGameTime(), FULL_SCAN_INTERVAL);
        mob.getNavigation().stop();
        action = null;
        interaction = 0;
        nextPlan = level.getGameTime() + 10;
        mob.setWorkPose(SnowcacheWeasel.Pose.NORMAL);
    }

    private void lid(ServerLevel level, BlockPos pos, boolean open) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock chest)) {
            if (mob.getOwner() instanceof ServerPlayer owner) WeaselPorts.lid(level, pos, owner, open);
            return;
        }
        if (open || ChestBlockEntity.getOpenCount(level, pos) == 0) {
            level.blockEvent(pos, chest, 1, open ? 1 : 0);
        }
        if (state.getValue(ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE) {
            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
            if (level.hasChunkAt(other) && level.getBlockState(other).is(chest)
                    && (open || ChestBlockEntity.getOpenCount(level, other) == 0)) {
                level.blockEvent(other, chest, 1, open ? 1 : 0);
            }
        }
    }
}

