package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.pathfinder.Path;

final class ShelfWeavingGoal extends Goal {
    private static final int RANGE = 12;
    private static final int HEIGHT = 4;
    private static final int WEAVE_TICKS = 40;
    private static final int TRAVEL_TICKS = 180;
    private final WeaverSpider spider;
    private long nextSearch;
    private long pathDeadline;
    private long finishAt;
    private BlockPos target;
    private Path path;
    private ItemStack workingBook;
    private int slot;
    private final Map<BlockPos, Long> blockedUntil = new HashMap<>();

    ShelfWeavingGoal(WeaverSpider spider) {
        this.spider = spider;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!spider.onGround() || !(spider.level() instanceof ServerLevel level)
                || level.getGameTime() < nextSearch || !spider.readyToWeave()) return false;
        nextSearch = level.getGameTime() + 40 + spider.getRandom().nextInt(21);
        if (!spider.hasBookEnchantments()) return false;
        blockedUntil.values().removeIf(expiry -> expiry <= level.getGameTime());
        var candidates = shelves(level);
        for (int i = 0; i < Math.min(candidates.size(), 8); i++) {
            var pos = candidates.get(i);
            var shelf = shelf(level, pos);
            if (shelf == null) continue;
            var facing = shelf.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            var front = pos.relative(facing);
            var approach = front.relative(facing);
            if (withinReach(level, pos)) {
                target = pos;
                return true;
            }
            // A spider wider than a block cannot always path to the first block in front of a solid shelf.
            var candidate = spider.getNavigation().createPath(Set.of(front, approach, front.below(), approach.below()), 0);
            if (candidate != null && candidate.canReach()) {
                target = pos;
                path = candidate;
                return true;
            }
            blockedUntil.put(pos, level.getGameTime() + 200);
        }
        return false;
    }

    private List<BlockPos> shelves(ServerLevel level) {
        BlockPos here = spider.blockPosition();
        var positions = new ArrayList<BlockPos>();
        var chunks = level.getChunkSource();
        for (int x = SectionPos.blockToSectionCoord(here.getX() - RANGE); x <= SectionPos.blockToSectionCoord(here.getX() + RANGE); x++) {
            for (int z = SectionPos.blockToSectionCoord(here.getZ() - RANGE); z <= SectionPos.blockToSectionCoord(here.getZ() + RANGE); z++) {
                var chunk = chunks.getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().entrySet()) {
                    BlockPos position = entry.getKey();
                    if (entry.getValue() instanceof ChiseledBookShelfBlockEntity bookshelf
                            && !bookshelf.isRemoved() && Math.abs(here.getY() - position.getY()) <= HEIGHT
                            && here.distSqr(position) <= RANGE * RANGE && firstBook(bookshelf) >= 0
                            && !blockedUntil.containsKey(position)) {
                        positions.add(position);
                    }
                }
            }
        }
        positions.sort(Comparator.comparingDouble(here::distSqr));
        return positions;
    }

    @Override
    public void start() {
        pathDeadline = spider.level().getGameTime() + TRAVEL_TICKS;
        if (path != null) spider.getNavigation().moveTo(path, 1);
    }

    @Override
    public boolean canContinueToUse() {
        if (target == null || !spider.readyToWeave() || !(spider.level() instanceof ServerLevel level)) return false;
        var shelf = shelf(level, target);
        if (shelf == null || firstBook(shelf) < 0) return false;
        if (finishAt > 0) return withinReach(level, target);
        if (level.getGameTime() < pathDeadline && (!spider.getNavigation().isDone() || withinReach(level, target))) return true;
        blockedUntil.put(target, level.getGameTime() + 200);
        return false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (target == null || !(spider.level() instanceof ServerLevel level) || !withinReach(level, target)) return;
        spider.getLookControl().setLookAt(target.getX() + .5, target.getY() + .38, target.getZ() + .5);
        var shelf = shelf(level, target);
        if (shelf == null) {
            stop();
            return;
        }
        if (finishAt == 0) {
            slot = firstBook(shelf);
            if (slot < 0) {
                stop();
                return;
            }
            workingBook = shelf.getItem(slot);
            finishAt = level.getGameTime() + WEAVE_TICKS;
            spider.getNavigation().stop();
            spider.setWeaving(true);
            return;
        }
        if (level.getGameTime() < finishAt) return;
        // The original book must still be in this slot when the server commits the conversion.
        if (shelf.getItem(slot) == workingBook && plainBook(workingBook)) {
            var woven = spider.weave(workingBook);
            if (woven != null && woven.result().is(ItemTags.BOOKSHELF_BOOKS)) {
                shelf.setItem(slot, woven.result());
                shelf.setChanged();
                spider.finishBook(woven);
                nextSearch = 0;
            }
        }
        stop();
    }

    private boolean withinReach(ServerLevel level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        var state = level.getBlockState(pos);
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return false;
        var direction = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Vec3 face = center.add(direction.getStepX() * .48, -.09, direction.getStepZ() * .48);
        if (spider.position().distanceToSqr(face) > 2.45 * 2.45) return false;
        Vec3 eye = spider.getEyePosition();
        if (eye.subtract(center).dot(Vec3.atLowerCornerOf(direction.getNormal())) < .46) return false;
        return level.clip(new ClipContext(eye, face, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spider))
                .getBlockPos().equals(pos);
    }

    private static ChiseledBookShelfBlockEntity shelf(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        return level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf && !shelf.isRemoved() ? shelf : null;
    }

    private static int firstBook(ChiseledBookShelfBlockEntity shelf) {
        for (int i = 0; i < shelf.getContainerSize(); i++) {
            if (plainBook(shelf.getItem(i))) return i;
        }
        return -1;
    }

    private static boolean plainBook(ItemStack stack) {
        return stack.is(Items.BOOK) && stack.getCount() == 1 && EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty();
    }

    @Override
    public void stop() {
        spider.getNavigation().stop();
        spider.setWeaving(false);
        target = null;
        path = null;
        workingBook = null;
        finishAt = 0;
    }
}
