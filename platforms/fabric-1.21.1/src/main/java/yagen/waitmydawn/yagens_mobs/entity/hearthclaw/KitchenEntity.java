package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class KitchenEntity extends AbstractFurnaceBlockEntity implements KitchenAwards.Stewardship {
    static final int SUPPLY_SLOTS = 9;
    private final SimpleContainer supplies = new SimpleContainer(SUPPLY_SLOTS) {
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return KitchenRecipes.isSupply(stack); }
    };
    private final NonNullList<ItemStack> craftGrid = NonNullList.withSize(9, ItemStack.EMPTY);

    @Nullable private KitchenPot pot;
    private CompoundTag nativePot = new CompoundTag();
    private CompoundTag legacyPot = new CompoundTag();
    @Nullable private UUID worker;
    @Nullable private UUID steward;

    @Override public @Nullable UUID steward() { return steward; }

    @Override
    public void assignInitialSteward(UUID player) {
        if (steward == null) {
            steward = player;
            setChanged();
        }
    }
    private boolean baseOpen;
    private boolean lastPower;
    private int remaining = -1;
    private long lastWork = Long.MIN_VALUE;
    @Nullable private ResourceLocation order;
    @Nullable private ResourceLocation daily;

    KitchenEntity(BlockPos pos, BlockState state) {
        super(HearthclawCrabs.KITCHEN_ENTITY.get(), pos, state, RecipeType.SMELTING);
        supplies.addListener(ignored -> setChanged());
    }

    boolean isFreeFor(UUID crab) { return worker == null || worker.equals(crab); }
    boolean hasWorker(UUID crab) { return crab.equals(worker); }

    @Nullable KitchenRecipes.Plan supplyPlan(ServerLevel level) {
        if (worker == null || !(level.getEntity(worker) instanceof HearthclawCrab crab)) return null;
        return crab.supplyPlan(level, this);
    }

    boolean claim(UUID crab) {
        if (!isFreeFor(crab)) return false;
        worker = crab;
        setChanged();
        return true;
    }

    void release(UUID crab) {
        if (hasWorker(crab)) {
            worker = null;
            daily = null;
            clearWork();
            publish();
        }
    }

    SimpleContainer supplies() { return supplies; }
    NonNullList<ItemStack> craftGrid() { return craftGrid; }
    @Nullable ResourceLocation order() { return order; }

    boolean powered() { return level != null && level.hasNeighborSignal(worldPosition); }
    boolean isOpen() { return baseOpen ^ powered(); }

    KitchenMenus.View view() { return new KitchenMenus.View(isOpen(), powered(), remaining, order, daily); }

    void setDaily(UUID crab, @Nullable ResourceLocation recipe) {
        if (!hasWorker(crab) || java.util.Objects.equals(daily, recipe)) return;
        daily = recipe;
        publish();
    }

    void toggleBusiness() {
        baseOpen = !baseOpen;
        if (isOpen() && remaining == 0) remaining = -1;
        if (!isOpen()) clearWork();
        publish();
    }

    void setLimit(int limit) {
        if (!isOpen() || limit < -1 || limit == remaining) return;
        remaining = limit;
        if (limit == 0) {
            baseOpen = powered();
            clearWork();
        }
        publish();
    }

    void setOrder(@Nullable ResourceLocation recipe) {
        if (java.util.Objects.equals(order, recipe)) return;
        order = recipe;
        publish();
    }

    void worked() {
        if (remaining > 0 && --remaining == 0) {
            // Closing edits the base bit so the currently applied signal stays part of the state.
            baseOpen = powered();
            clearWork();
        }
        if (remaining >= 0) publish();
    }

    void markWork(long tick) { lastWork = tick; }
    private void clearWork() { lastWork = Long.MIN_VALUE; }

    private void publish() {
        setChanged();
        if (!(level instanceof ServerLevel server)) return;
        var view = view();
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof KitchenMenus.Page page && page.context().kitchen() == this) {
                page.context().accept(view);
                ServerPlayNetworking.send(player, new KitchenPackets.Status(player.containerMenu.containerId, view));
            }
        }
    }

    void gridChanged(AbstractContainerMenu source) {
        setChanged();
        if (!(level instanceof ServerLevel server)) return;
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu != source && player.containerMenu instanceof KitchenMenus.CraftPage page
                    && page.context().kitchen() == this) page.refreshResult();
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yagens_mobs.hearthclaw_kitchen");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        var context = new KitchenMenus.Context(KitchenMenus.CRAFT, worldPosition, this, view());
        return new KitchenMenus.CraftPage(id, inventory, context);
    }

    private static final ThreadLocal<ServerPlayer> PAGE_TURN = new ThreadLocal<>();

    public static boolean replacingPage(ServerPlayer player) { return PAGE_TURN.get() == player; }

    void openPage(ServerPlayer player, int page) {
        if (level == null || !stillValid(player) || !canOpen(player) || !KitchenMenus.pageAvailable(page)) return;
        boolean turning = player.containerMenu instanceof KitchenMenus.Page current
                && current.context().kitchen() == this;
        if (turning && ((KitchenMenus.Page) player.containerMenu).context().page() == page) return;
        if (page == KitchenMenus.POT) loadPot();
        if (page == KitchenMenus.POT && pot == null) return;

        AbstractContainerMenu previous = player.containerMenu;
        ItemStack carried = turning ? previous.getCarried() : ItemStack.EMPTY;
        if (turning) previous.setCarried(ItemStack.EMPTY);
        var context = new KitchenMenus.Context(page, worldPosition, this, view());
        var factory = new ExtendedScreenHandlerFactory<KitchenMenus.Opening>() {
            @Override public KitchenMenus.Opening getScreenOpeningData(ServerPlayer viewer) {
                return new KitchenMenus.Opening(worldPosition, context.view());
            }

            @Override public Component getDisplayName() {
                return Component.translatable(switch (page) {
                    case KitchenMenus.FURNACE -> "container.furnace";
                    case KitchenMenus.POT -> "menu.yagens_mobs.hearthclaw_cooking_pot";
                    case KitchenMenus.SUPPLIES -> "menu.yagens_mobs.hearthclaw_serving_supplies";
                    default -> "block.yagens_mobs.hearthclaw_kitchen";
                });
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player viewer) {
                AbstractContainerMenu menu = switch (page) {
                    case KitchenMenus.FURNACE -> new KitchenMenus.FurnacePage(id, inventory, context, KitchenEntity.this, dataAccess);
                    case KitchenMenus.POT -> pot.menu(id, inventory, context);
                    case KitchenMenus.SUPPLIES -> new KitchenMenus.SuppliesPage(id, inventory, context, supplies);
                    default -> new KitchenMenus.CraftPage(id, inventory, context);
                };
                menu.setCarried(carried);
                return menu;
            }

        };
        java.util.OptionalInt opened;
        if (turning) PAGE_TURN.set(player);
        try {
            opened = player.openMenu(factory);
        } finally {
            if (turning) PAGE_TURN.remove();
        }
        if (opened.isPresent() && player.containerMenu instanceof KitchenMenus.CraftPage craft) craft.refreshResult();
        if (opened.isEmpty() && !carried.isEmpty()) player.getInventory().placeItemBackInInventory(carried);
    }

    static void tick(Level level, BlockPos pos, BlockState state, KitchenEntity kitchen) {
        serverTick(level, pos, state, kitchen);
        kitchen.updateBusiness();
    }

    private void updateBusiness() {
        if (!(level instanceof ServerLevel server)) return;
        boolean power = powered();
        if (lastPower != power) {
            lastPower = power;
            if (isOpen() && remaining == 0) remaining = -1;
            if (!isOpen()) clearWork();
            publish();
        }

        boolean working = lastWork != Long.MIN_VALUE && lastWork >= server.getGameTime() - 1 && isOpen();
        var live = getBlockState();
        if (live.getValue(KitchenBlock.WORKING) != working) {
            server.setBlock(worldPosition, live.setValue(KitchenBlock.WORKING, working), 2);
        }
        loadPot();
        if (pot != null) pot.tick();
    }

    private void loadPot() {
        if (pot != null || level == null || !KitchenPot.available()) return;
        pot = KitchenPot.create(this, level);
        if (pot != null) {
            pot.load(nativePot, legacyPot, level.registryAccess());
            nativePot = new CompoundTag();
            legacyPot = new CompoundTag();
        }
    }

    void dropContents() {
        if (!(level instanceof ServerLevel server)) return;
        Containers.dropContents(level, worldPosition, supplies);
        Containers.dropContents(level, worldPosition, craftGrid);
        loadPot();
        if (pot != null) {
            pot.drop();
        } else if (!legacyPot.isEmpty() || !nativePot.isEmpty()) {
            var items = new SimpleContainer(9);
            if (!nativePot.isEmpty()) KitchenMenus.loadSlots(nativePot.getCompound("Inventory"), items, server.registryAccess());
            else KitchenMenus.loadSlots(legacyPot.getCompound("Items"), items, server.registryAccess());
            Containers.dropContents(level, worldPosition, items);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        KitchenMenus.loadSlots(tag.getCompound("ServingSupplies"), supplies, lookup);
        craftGrid.clear();
        ContainerHelper.loadAllItems(tag.getCompound("CraftGrid"), craftGrid, lookup);
        baseOpen = tag.getBoolean("BusinessBaseOpen");
        remaining = tag.contains("BatchLimit") ? Math.max(-1, tag.getInt("BatchLimit")) : -1;
        var savedOrder = ResourceLocation.tryParse(tag.getString("SelectedRecipe"));
        order = savedOrder != null && !savedOrder.getPath().isEmpty() ? savedOrder : null;
        nativePot = tag.getCompound("NativeCookingPot").copy();
        legacyPot = tag.getCompound("CookingPot").copy();
        pot = null;
        worker = tag.hasUUID("Chef") ? tag.getUUID("Chef") : null;
        steward = tag.hasUUID("Steward") ? tag.getUUID("Steward") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.put("ServingSupplies", KitchenMenus.saveSlots(supplies, lookup));
        tag.put("CraftGrid", ContainerHelper.saveAllItems(new CompoundTag(), craftGrid, lookup));
        tag.putBoolean("BusinessBaseOpen", baseOpen);
        tag.putInt("BatchLimit", remaining);
        if (order != null) tag.putString("SelectedRecipe", order.toString());
        if (pot != null) tag.put("NativeCookingPot", pot.save(lookup));
        else if (!nativePot.isEmpty()) tag.put("NativeCookingPot", nativePot);
        else if (!legacyPot.isEmpty()) tag.put("CookingPot", legacyPot);
        if (worker != null) tag.putUUID("Chef", worker);
        if (steward != null) tag.putUUID("Steward", steward);
    }
}
