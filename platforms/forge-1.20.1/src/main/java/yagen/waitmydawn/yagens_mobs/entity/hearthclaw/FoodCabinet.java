package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.core.BlockPos;
import net.minecraft.world.LockCode;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.Capability;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

public final class FoodCabinet extends BaseContainerBlockEntity implements KitchenSupplyCredits.Holder {
    static final int SIZE = 63;
    private static final int DOOR_EVENT = 1;
    private static final int CRAB_OPEN_TICKS = 16;
    private LockCode lock = LockCode.NO_LOCK;
    private LazyOptional<IItemHandler> automation = LazyOptional.of(() -> new InvWrapper(this));
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final ChestLidController doors = new ChestLidController();
    private long crabOpenUntil;
    private boolean open;
    private final KitchenSupplyCredits supplyCredits = new KitchenSupplyCredits();

    @Override
    public KitchenSupplyCredits supplyCredits() { return supplyCredits; }

    @Override
    public void setChanged() {
        supplyCredits.reconcile(this);
        super.setChanged();
    }

    private final ContainerOpenersCounter viewers = new ContainerOpenersCounter() {
        @Override protected void onOpen(Level level, BlockPos pos, BlockState state) {}
        @Override protected void onClose(Level level, BlockPos pos, BlockState state) {}
        @Override protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int oldCount, int count) {
            syncDoors(count);
        }
        @Override protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof KitchenMenus.Cabinet menu && menu.isViewing(FoodCabinet.this);
        }
    };

    FoodCabinet(BlockPos pos, BlockState state) {
        super(HearthclawCrabs.CABINET_ENTITY.get(), pos, state);
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        var removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        var removed = ContainerHelper.takeItem(items, slot);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override
    public void clearContent() {
        supplyCredits.clear();
        items.clear();
        setChanged();
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return KitchenRecipes.isFood(stack, level); }

    @Override
    public void startOpen(Player player) {
        if (level != null && !level.isClientSide && !isRemoved() && !player.isSpectator()) {
            viewers.incrementOpeners(player, level, worldPosition, getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (level != null && !level.isClientSide && !isRemoved() && !player.isSpectator() && viewers.getOpenerCount() > 0) {
            viewers.decrementOpeners(player, level, worldPosition, getBlockState());
        }
    }

    public void openForStockAccess() {
        if (level == null || level.isClientSide) return;
        crabOpenUntil = level.getGameTime() + CRAB_OPEN_TICKS;
        level.scheduleTick(worldPosition, getBlockState().getBlock(), CRAB_OPEN_TICKS);
        syncDoors(viewers.getOpenerCount());
    }

    void recheckDoors() {
        if (level == null) return;
        viewers.recheckOpeners(level, worldPosition, getBlockState());
        long remaining = crabOpenUntil - level.getGameTime();
        if (remaining > 0) level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) remaining);
    }

    private void syncDoors(int viewerCount) {
        if (level == null) return;
        boolean next = viewerCount > 0 || crabOpenUntil > level.getGameTime();
        if (next == open) return;
        open = next;
        level.blockEvent(worldPosition, getBlockState().getBlock(), DOOR_EVENT, next ? 1 : 0);
        level.playSound(null, worldPosition, (next ? HearthclawCrabs.CABINET_OPEN : HearthclawCrabs.CABINET_CLOSE).get(),
                SoundSource.BLOCKS, .43F, next ? .84F : .74F);
        level.playSound(null, worldPosition, (next ? HearthclawCrabs.CABINET_LATCH_OPEN : HearthclawCrabs.CABINET_LATCH_CLOSE).get(),
                SoundSource.BLOCKS, .16F, next ? 1.25F : 1.08F);
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id != DOOR_EVENT) return super.triggerEvent(id, value);
        doors.shouldBeOpen(value != 0);
        return true;
    }

    @Override
    public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        tag.putBoolean("DoorsOpen", open);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        doors.shouldBeOpen(tag.getBoolean("DoorsOpen"));
    }

    static void tickDoors(Level level, BlockPos pos, BlockState state, FoodCabinet cabinet) { cabinet.doors.tickLid(); }

    public float doorProgress(float partialTick) { return doors.getOpenness(partialTick); }

    public boolean unlockedForCrab() {
        return lock.equals(LockCode.NO_LOCK);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return unlockedForCrab() && !isRemoved() ? automation.cast() : LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        automation.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        automation = LazyOptional.of(() -> new InvWrapper(this));
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yagens_mobs.hearthclaw_food_cabinet");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new KitchenMenus.Cabinet(id, inventory, this);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        lock = LockCode.fromTag(tag);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        supplyCredits.read(tag, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        supplyCredits.reconcile(this);
        supplyCredits.write(tag);
    }
}
