package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

public final class FoodCabinet extends BaseContainerBlockEntity
        implements net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory<KitchenMenus.CabinetOpening>,
        KitchenSupplyCredits.Holder {
    static final int SIZE = 63;
    private static final int DOOR_EVENT = 1;
    private static final int CRAB_OPEN_TICKS = 16;
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final ChestLidController doors = new ChestLidController();
    private long crabOpenUntil;
    private boolean open;
    private final KitchenSupplyCredits supplyCredits = new KitchenSupplyCredits();

    @Override public KitchenSupplyCredits supplyCredits() { return supplyCredits; }

    @Override
    public void setChanged() {
        supplyCredits.reconcile(this);
        super.setChanged();
    }

    @Override
    public void clearContent() {
        supplyCredits.clear();
        super.clearContent();
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = super.removeItemNoUpdate(slot);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }
    private final ContainerOpenersCounter viewers = new ContainerOpenersCounter() {
        @Override protected void onOpen(Level level, BlockPos pos, BlockState state) {}
        @Override protected void onClose(Level level, BlockPos pos, BlockState state) {}
        @Override protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int oldCount, int count) {
            syncDoors(count);
        }
        @Override public boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof KitchenMenus.Cabinet menu && menu.isViewing(FoodCabinet.this);
        }
    };

    FoodCabinet(BlockPos pos, BlockState state) {
        super(HearthclawCrabs.CABINET_ENTITY.get(), pos, state);
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return KitchenRecipes.isFood(stack, level); }

    @Override
    public void startOpen(ContainerUser user) {
        if (level != null && !level.isClientSide() && !isRemoved() && !user.getLivingEntity().isSpectator()) {
            viewers.incrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState(), user.getContainerInteractionRange());
        }
    }

    @Override
    public void stopOpen(ContainerUser user) {
        if (level != null && !level.isClientSide() && !isRemoved() && !user.getLivingEntity().isSpectator() && viewers.getOpenerCount() > 0) {
            viewers.decrementOpeners(user.getLivingEntity(), level, worldPosition, getBlockState());
        }
    }

    public void openForStockAccess() {
        if (level == null || level.isClientSide()) return;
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
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putBoolean("DoorsOpen", open);
        return tag;
    }

    static void tickDoors(Level level, BlockPos pos, BlockState state, FoodCabinet cabinet) { cabinet.doors.tickLid(); }

    public float doorProgress(float partialTick) { return doors.getOpenness(partialTick); }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof net.minecraft.server.level.ServerLevel server) net.minecraft.world.Containers.dropContents(server, pos, this);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public KitchenMenus.CabinetOpening getScreenOpeningData(ServerPlayer player) {
        return new KitchenMenus.CabinetOpening(KitchenRecipes.materials(player.level()).stream()
                .map(net.minecraft.core.registries.BuiltInRegistries.ITEM::getKey).toList());
    }

    public boolean unlockedForCrab() {
        return collectComponents().getOrDefault(net.minecraft.core.component.DataComponents.LOCK,
                net.minecraft.world.LockCode.NO_LOCK).equals(net.minecraft.world.LockCode.NO_LOCK);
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
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput tag) {
        super.loadAdditional(tag);
        doors.shouldBeOpen(tag.getBooleanOr("DoorsOpen", false));
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        supplyCredits.read(tag, this);
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        supplyCredits.reconcile(this);
        supplyCredits.write(tag);
    }
}
