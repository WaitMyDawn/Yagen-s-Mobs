package yagen.waitmydawn.yagens_mobs.entity.weasel;

import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

import java.util.ArrayList;
import java.util.function.ToIntFunction;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.MailBag;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.MailBagMenu;
import yagen.waitmydawn.yagens_mobs.entity.vulture.transport.StationData;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

final class WeaselPostRun {
    private static final TicketType TRAVEL = ticket("weasel_post_travel", 60);
    private static final TicketType PROBE = ticket("weasel_post_probe", 40);
    private static final int POLL_INTERVAL = 100;
    private static final int PROBE_INTERVAL = 600;
    private static final int CARRY_LIMIT = 9;
    private static final double REACH_SQUARED = 6.25;
    // Navigation can finish short of the node's center. Keep its final node inside the interaction radius.
    private static final double APPROACH_SQUARED = 3.0625;
    private final SnowcacheWeasel mob;
    private boolean holdsTravelWindow;
    private @Nullable WeaselPostLinks.Link activeLink;
    private @Nullable BlockPos mailColumn;
    private @Nullable BlockPos featherPickup;
    private ItemStack mail = ItemStack.EMPTY;
    private boolean mailCargo;

    void discardCargoOrigin() { mailCargo = false; }

    void sortedMail(ServerPlayer owner) {
        if (!mailCargo) return;
        CreatureAdvancements.WEASEL_MAIL.award(owner);
        mailCargo = false;
    }
    private boolean returning;
    private long nextPoll;
    private long nextProbe;
    private long nextPath;
    private long pathTimeout;
    private long nextTickets;
    private int failedPaths;
    private double lastDistance = Double.POSITIVE_INFINITY;

    WeaselPostRun(SnowcacheWeasel mob) {
        this.mob = mob;
    }

    static void registerTickets() {}

    private static TicketType ticket(String path, int expiry) {
        return Registry.register(BuiltInRegistries.TICKET_TYPE, Identifier.fromNamespaceAndPath("yagens_mobs", path),
                new TicketType(expiry, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION
                        | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    }

    static boolean inRange(BlockPos origin, BlockPos station) {
        int range = ServerConfigs.WEASEL_POST_RANGE.get();
        return range > 0 && horizontalSquared(origin, station) <= (long) range * range;
    }

    private static double horizontalSquared(BlockPos from, BlockPos to) {
        double x = from.getX() - (double) to.getX();
        double z = from.getZ() - (double) to.getZ();
        return x * x + z * z;
    }

    void recheckBinding() {
        nextPoll = 0;
        nextProbe = 0;
    }

    boolean active() {
        return mailColumn != null || featherPickup != null || holdsTravelWindow;
    }

    ItemStack carriedMail() { return mail; }

    void stop() {
        if (mailColumn != null || featherPickup != null) returning = true;
        mailColumn = null;
        featherPickup = null;
        activeLink = null;
        clearRoute();
    }

    void poll(ServerLevel level, ServerPlayer owner) {
        long now = level.getGameTime();
        if (active() || returning || now < nextPoll || !mail.isEmpty() || mob.recipeJob() != null
                || !mob.cargo().isEmpty() || !mob.pendingUnload().isEmpty()) return;
        nextPoll = now + POLL_INTERVAL;
        var link = WeaselPostLinks.get(level).get(owner.getUUID(), mob.getUUID());
        if (link == null) return;
        var data = StationData.get(level);
        var station = station(level, owner, data, link);
        if (station == null) return;
        mailColumn = data.firstMailColumn(station, owner);
        if (mailColumn != null) {
            activeLink = link;
            return;
        }
        var feather = nearestFeather(level, owner, station);
        if (feather != null) {
            featherPickup = feather.blockPosition();
            activeLink = link;
        } else if (!level.isPositionEntityTicking(link.column()) && now >= nextProbe) {
            // Probe for persisted drops at an unloaded station without keeping it loaded between work requests.
            level.getChunkSource().addTicketWithRadius(PROBE, chunkAt(link.column()), 2);
            nextProbe = now + PROBE_INTERVAL;
            nextPoll = now + 25;
        }
    }

    boolean tick(ServerLevel level, ServerPlayer owner) {
        if (mailColumn != null || featherPickup != null) {
            var data = StationData.get(level);
            var currentLink = WeaselPostLinks.get(level).get(owner.getUUID(), mob.getUUID());
            var station = Objects.equals(currentLink, activeLink) ? station(level, owner, data, activeLink) : null;
            if (station == null) {
                beginReturn();
                return true;
            }
            if (mailColumn != null) {
                if (near(mailColumn)) {
                    mail = data.collectMailAt(station, mailColumn, owner);
                    mob.refreshCarried();
                    beginReturn();
                } else if (travel(level, Vec3.atCenterOf(mailColumn))) {
                    beginReturn();
                }
            } else {
                collectFeathers(level, owner, station);
            }
            return true;
        }
        if (!returning) return false;
        if (near(mob.workCenter())) {
            returning = false;
            clearRoute();
            nextPoll = level.getGameTime() + POLL_INTERVAL;
            return false;
        }
        if (travel(level, Vec3.atCenterOf(mob.workCenter()))) {
            clearRoute();
            nextPath = level.getGameTime() + POLL_INTERVAL;
        }
        return true;
    }

    void openBatch(ServerLevel level, ToIntFunction<ItemStack> room) {
        if (returning || mail.isEmpty() || !mob.cargo().isEmpty() || mob.recipeJob() != null) return;
        var contents = NonNullList.withSize(MailBagMenu.SIZE, ItemStack.EMPTY);
        mail.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(contents);
        var batch = new ArrayList<ItemStack>(CARRY_LIMIT);
        boolean changed = false;
        for (int i = 0; i < contents.size() && batch.isEmpty(); i++) {
            var edit = WeaselPackUp.unpack(contents.get(i), level.registryAccess(), room);
            if (edit == null) continue;
            contents.set(i, edit.packageStack());
            batch.addAll(edit.cargo());
            changed = true;
        }
        if (batch.isEmpty()) {
            for (int i = 0; i < contents.size() && batch.size() < CARRY_LIMIT; i++) {
                var stack = contents.get(i);
                if (!stack.isEmpty() && !WeaselPackUp.isPackage(stack)) batch.add(contents.set(i, ItemStack.EMPTY));
            }
        }
        mailCargo = !batch.isEmpty();
        if (changed || mailCargo) mail.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        mob.cargo().addAll(batch);
        if (contents.stream().allMatch(stack -> stack.isEmpty()
                || WeaselPackUp.isPackage(stack) && !WeaselPackUp.hasContents(stack))) {
            mob.completedMail().add(mail);
            mail = ItemStack.EMPTY;
        }
        mob.setLastPickup(null, false);
        mob.refreshCarried();
    }

    int giveMail(ServerPlayer player) {
        if (mail.isEmpty()) return 0;
        int count = WeaselStock.giveStack(player, mail);
        if (mail.isEmpty()) mail = ItemStack.EMPTY;
        return count;
    }

    void dropMail(ServerLevel level) {
        if (!mail.isEmpty() && !MailBag.drop(level, mob.position(), mail)) mob.spawnAtLocation(level, mail);
        mail = ItemStack.EMPTY;
    }

    void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (!mail.isEmpty()) tag.put("WeaselPostMail", WeaselStock.saveStack(registries, mail));
        tag.putBoolean("WeaselPostReturning", active() || returning);
        if (mailCargo) tag.putBoolean("WeaselMailCargo", true);
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        mail = WeaselStock.readStack(registries, tag.getCompoundOrEmpty("WeaselPostMail")).orElse(ItemStack.EMPTY);
        returning = tag.getBooleanOr("WeaselPostReturning", false);
        mailCargo = tag.getBooleanOr("WeaselMailCargo", false);
    }

    private @Nullable StationData.Station station(ServerLevel level, ServerPlayer owner, StationData data,
                                                  @Nullable WeaselPostLinks.Link link) {
        if (link == null || !inRange(mob.workCenter(), link.column())
                || !link.stationId().equals(data.postId(link.column())) || !level.mayInteract(owner, link.column())) return null;
        var station = data.station(link.column());
        return station != null && station.isOwnedBy(owner) ? station : null;
    }

    private @Nullable ItemEntity nearestFeather(ServerLevel level, ServerPlayer owner, StationData.Station station) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return null;
        var area = new AABB(station.anchor()).minmax(new AABB(station.columns().getLast())).inflate(6, 4, 6);
        return level.getEntitiesOfClass(ItemEntity.class, area, item -> available(level, owner, item)).stream()
                .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
    }

    private boolean available(ServerLevel level, ServerPlayer owner, ItemEntity item) {
        return item.isAlive() && !item.hasPickUpDelay() && item.getItem().is(ModItems.CONDROC_FLIGHT_FEATHER.get())
                && level.mayInteract(owner, item.blockPosition());
    }

    private void collectFeathers(ServerLevel level, ServerPlayer owner, StationData.Station station) {
        // A remote drop's entity can unload after discovery. Reacquire it only at the pickup site.
        if (!near(featherPickup)) {
            if (travel(level, Vec3.atCenterOf(featherPickup))) beginReturn();
            return;
        }
        var feather = nearestFeather(level, owner, station);
        if (feather == null) {
            beginReturn();
            return;
        }
        if (mob.distanceToSqr(feather) > REACH_SQUARED || !mob.hasLineOfSight(feather)) {
            featherPickup = feather.blockPosition();
            if (travel(level, feather.position())) beginReturn();
            return;
        }
        ItemStack stack = feather.getItem().copy();
        mob.cargo().add(stack.split(stack.getMaxStackSize()));
        if (stack.isEmpty()) feather.discard();
        else feather.setItem(stack);
        returning = true;
        mob.setLastPickup(null, false);
        mob.refreshCarried();
        var next = mob.cargo().size() < CARRY_LIMIT ? nearestFeather(level, owner, station) : null;
        if (next == null) {
            beginReturn();
        } else {
            featherPickup = next.blockPosition();
            resetPath();
        }
    }

    private boolean near(BlockPos pos) {
        return mob.distanceToSqr(Vec3.atCenterOf(pos)) <= REACH_SQUARED;
    }

    private void beginReturn() {
        mailColumn = null;
        featherPickup = null;
        activeLink = null;
        returning = true;
        // Keep the current travel window until the first homeward leg has replaced it.
        resetPath();
    }

    private void clearRoute() {
        // Modern tickets are shared by type and chunk. Let them expire so another route can keep using them.
        holdsTravelWindow = false;
        resetPath();
    }

    private void resetPath() {
        mob.getNavigation().stop();
        nextTickets = 0;
        nextPath = 0;
        failedPaths = 0;
        lastDistance = Double.POSITIVE_INFINITY;
    }

    private void keepRouteLoaded(ServerLevel level, BlockPos aim, long now) {
        if (now < nextTickets) return;
        nextTickets = now + 15;
        var current = mob.chunkPosition();
        var next = chunkAt(aim);
        level.getChunkSource().addTicketWithRadius(TRAVEL, current, 2);
        if (!next.equals(current)) level.getChunkSource().addTicketWithRadius(TRAVEL, next, 2);
        holdsTravelWindow = true;
    }

    private static ChunkPos chunkAt(BlockPos pos) {
        return new ChunkPos(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
    }

    // Navigation searches one reachable leg at a time within the weasel's usual follow range.
    private boolean travel(ServerLevel level, Vec3 target) {
        long now = level.getGameTime();
        BlockPos destination = BlockPos.containing(target);
        BlockPos current = mob.blockPosition();
        double horizontal = Math.sqrt(horizontalSquared(current, destination));
        boolean lastLeg = horizontal <= 13;
        BlockPos aim = lastLeg ? destination : BlockPos.containing(
                current.getX() + (destination.getX() - current.getX()) * 12 / horizontal,
                current.getY(),
                current.getZ() + (destination.getZ() - current.getZ()) * 12 / horizontal);
        if (now < nextPath) return false;
        keepRouteLoaded(level, aim, now);
        var navigation = mob.getNavigation();
        if (navigation.isInProgress() && now < pathTimeout) return false;
        if (navigation.isInProgress()) navigation.stop();
        if (!mob.onGround() && !mob.isInLiquid() || !level.hasChunkAt(aim)) {
            nextPath = now + 5;
            return ++failedPaths >= 20;
        }
        double distance = mob.distanceToSqr(target);
        if (distance + 1 < lastDistance) failedPaths = 0;
        lastDistance = Math.min(lastDistance, distance);
        Set<BlockPos> targets = new HashSet<>();
        int spread = lastLeg ? 2 : 3;
        for (int x = -spread; x <= spread; x++) {
            for (int z = -spread; z <= spread; z++) {
                for (int y = -3; y <= 3; y++) {
                    BlockPos foot = aim.offset(x, y, z);
                    if (lastLeg && Vec3.atBottomCenterOf(foot).distanceToSqr(target) > APPROACH_SQUARED) continue;
                    if (level.isOutsideBuildHeight(foot) || !level.hasChunkAt(foot) || !level.getWorldBorder().isWithinBounds(foot)) continue;
                    BlockPos ground = foot.below();
                    if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                            && level.getFluidState(foot).isEmpty()
                            && level.getBlockState(foot).getCollisionShape(level, foot).isEmpty()) targets.add(foot);
                }
            }
        }
        var path = targets.isEmpty() ? null : navigation.createPath(targets, 0);
        if (path != null && path.canReach() && navigation.moveTo(path, 1.2)) {
            pathTimeout = now + 120;
            nextPath = now + 5;
        } else {
            nextPath = now + 20;
        }
        return ++failedPaths >= 5;
    }
}
