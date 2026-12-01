package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

final class KitchenEntity extends AbstractFurnaceBlockEntity implements KitchenAwards.Stewardship {
    static final int SUPPLY_SLOTS = 9;
    private final SimpleContainer supplies = new SimpleContainer(SUPPLY_SLOTS) {
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return KitchenRecipes.isSupply(stack); }
        @Override public void setChanged() { KitchenEntity.this.setChanged(); }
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
    @Nullable private Identifier order;
    @Nullable private Identifier daily;

    KitchenEntity(BlockPos pos, BlockState state) {
        super(HearthclawCrabs.KITCHEN_ENTITY.get(), pos, state, RecipeType.SMELTING);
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
    @Nullable Identifier order() { return order; }

    boolean powered() { return level != null && level.hasNeighborSignal(worldPosition); }
    boolean isOpen() { return baseOpen ^ powered(); }

    KitchenMenus.View view() { return new KitchenMenus.View(isOpen(), powered(), remaining, order, daily,
            level instanceof ServerLevel server ? KitchenRecipes.icon(server, order == null ? daily : order) : ItemStack.EMPTY); }

    void setDaily(UUID crab, @Nullable Identifier recipe) {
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

    void setOrder(@Nullable Identifier recipe) {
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
        if (turning) player.doCloseContainer();
        var opened = player.openMenu(new ExtendedScreenHandlerFactory<KitchenMenus.Opening>() {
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

        });
        if (opened.isPresent() && player.containerMenu instanceof KitchenMenus.CraftPage craft) craft.refreshResult();
        if (opened.isEmpty() && !carried.isEmpty()) player.getInventory().placeItemBackInInventory(carried);
    }

    static void tick(Level level, BlockPos pos, BlockState state, KitchenEntity kitchen) {
        if (!(level instanceof ServerLevel server)) return;
        serverTick(server, pos, state, kitchen);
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

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropContents();
        super.preRemoveSideEffects(pos, state);
    }

    private void dropContents() {
        if (!(level instanceof ServerLevel server)) return;
        Containers.dropContents(level, worldPosition, supplies);
        Containers.dropContents(level, worldPosition, craftGrid);
        loadPot();
        if (pot != null) {
            pot.drop();
        } else if (!legacyPot.isEmpty() || !nativePot.isEmpty()) {
            var items = new SimpleContainer(9);
            if (!nativePot.isEmpty()) KitchenMenus.loadSlots(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), nativePot.getCompoundOrEmpty("Inventory")), items);
            else KitchenMenus.loadSlots(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), legacyPot.getCompoundOrEmpty("Items")), items);
            Containers.dropContents(level, worldPosition, items);
        }
    }

    @Override
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        KitchenMenus.loadSlots(tag.childOrEmpty("ServingSupplies"), supplies);
        craftGrid.clear();
        ContainerHelper.loadAllItems(tag.childOrEmpty("CraftGrid"), craftGrid);
        baseOpen = tag.getBooleanOr("BusinessBaseOpen", false);
        remaining = Math.max(-1, tag.getIntOr("BatchLimit", -1));
        order = tag.read("SelectedRecipe", Identifier.CODEC).filter(id -> !id.getPath().isEmpty()).orElse(null);
        nativePot = tag.read("NativeCookingPot", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        legacyPot = tag.read("CookingPot", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        pot = null;
        worker = tag.read("Chef", UUIDUtil.CODEC).orElse(null);
        steward = tag.read("Steward", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        KitchenMenus.saveSlots(tag.child("ServingSupplies"), supplies);
        ContainerHelper.saveAllItems(tag.child("CraftGrid"), craftGrid);
        tag.putBoolean("BusinessBaseOpen", baseOpen);
        tag.putInt("BatchLimit", remaining);
        if (order != null) tag.putString("SelectedRecipe", order.toString());
        if (pot != null && level != null) tag.store("NativeCookingPot", CompoundTag.CODEC, pot.save(level.registryAccess()));
        else if (!nativePot.isEmpty()) tag.store("NativeCookingPot", CompoundTag.CODEC, nativePot);
        else if (!legacyPot.isEmpty()) tag.store("CookingPot", CompoundTag.CODEC, legacyPot);
        if (worker != null) tag.store("Chef", UUIDUtil.CODEC, worker);
        if (steward != null) tag.store("Steward", UUIDUtil.CODEC, steward);
    }
}
