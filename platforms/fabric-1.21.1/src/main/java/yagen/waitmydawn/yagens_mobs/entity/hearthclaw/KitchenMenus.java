package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class KitchenMenus {
    public static final int CRAFT = 0, FURNACE = 1, POT = 2, SUPPLIES = 3;
    public static final int CABINET_ROWS = 7;
    public static final int CABINET_BODY = 17 + CABINET_ROWS * 18;
    private KitchenMenus() {}

    static boolean pageAvailable(int page) {
        return page >= CRAFT && page <= SUPPLIES && (page != POT || KitchenPot.available());
    }

    public static int turn(int page, int direction) {
        int next = Math.floorMod(page + direction, SUPPLIES + 1);
        return pageAvailable(next) ? next : Math.floorMod(next + direction, SUPPLIES + 1);
    }

    static CompoundTag saveSlots(Container container, HolderLookup.Provider lookup) {
        var stacks = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < stacks.size(); i++) stacks.set(i, container.getItem(i));
        return ContainerHelper.saveAllItems(new CompoundTag(), stacks, lookup);
    }

    static void loadSlots(CompoundTag tag, Container container, HolderLookup.Provider lookup) {
        var stacks = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, stacks, lookup);
        for (int i = 0; i < stacks.size(); i++) container.setItem(i, stacks.get(i));
    }

    record Opening(BlockPos position, View view) {
        static final StreamCodec<RegistryFriendlyByteBuf, Opening> CODEC = StreamCodec.of(
                (buffer, opening) -> {
                    buffer.writeBlockPos(opening.position());
                    opening.view().write(buffer);
                }, buffer -> new Opening(buffer.readBlockPos(), View.read(buffer)));

        Context context(int page) { return new Context(page, position, null, view); }
    }

    public interface Page {
        Context context();
    }

    public record View(boolean open, boolean powered, int remaining, @Nullable ResourceLocation order,
                       @Nullable ResourceLocation daily) {
        void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeBoolean(open);
            buffer.writeBoolean(powered);
            buffer.writeVarInt(remaining);
            buffer.writeNullable(order, (out, id) -> out.writeResourceLocation(id));
            buffer.writeNullable(daily, (out, id) -> out.writeResourceLocation(id));
        }

        static View read(RegistryFriendlyByteBuf buffer) {
            return new View(buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(),
                    buffer.readNullable(in -> in.readResourceLocation()), buffer.readNullable(in -> in.readResourceLocation()));
        }
    }

    public static final class Context {
        private final int page;
        private final BlockPos pos;
        @Nullable private final KitchenEntity kitchen;
        private View view;

        Context(int page, BlockPos pos, @Nullable KitchenEntity kitchen, View view) {
            this.page = page;
            this.pos = pos;
            this.kitchen = kitchen;
            this.view = view;
        }

        public int page() { return page; }
        public BlockPos pos() { return pos; }
        @Nullable KitchenEntity kitchen() { return kitchen; }
        public View view() { return view; }
        void accept(View view) { this.view = view; }

        boolean valid(Player player) {
            return kitchen == null || (kitchen.stillValid(player) && kitchen.canOpen(player));
        }

    }

    public record Access(Context context) implements ContainerLevelAccess {
        @Override
        public <T> Optional<T> evaluate(BiFunction<Level, BlockPos, T> function) {
            KitchenEntity kitchen = context.kitchen();
            return kitchen == null ? Optional.empty() : Optional.of(function.apply(kitchen.getLevel(), context.pos()));
        }

        public TransientCraftingContainer grid(AbstractContainerMenu menu, int width, int height) {
            KitchenEntity kitchen = context.kitchen();
            return kitchen == null ? new TransientCraftingContainer(menu, width, height)
                    : new TransientCraftingContainer(menu, width, height, kitchen.craftGrid()) {
                @Override public void setChanged() { kitchen.gridChanged(menu); }

                @Override
                public ItemStack removeItem(int slot, int amount) {
                    var stack = super.removeItem(slot, amount);
                    if (!stack.isEmpty()) setChanged();
                    return stack;
                }

                @Override
                public void setItem(int slot, ItemStack stack) {
                    super.setItem(slot, stack);
                    setChanged();
                }

                @Override
                public ItemStack removeItemNoUpdate(int slot) {
                    var removed = super.removeItemNoUpdate(slot);
                    if (!removed.isEmpty()) setChanged();
                    return removed;
                }

                @Override
                public void clearContent() {
                    super.clearContent();
                    setChanged();
                }
            };
        }
    }

    public static final class CraftPage extends CraftingMenu implements Page {
        private final Context context;

        CraftPage(int id, Inventory player, Context context) {
            super(id, player, new Access(context));
            this.context = context;
        }

        static CraftingMenu fromOpening(int id, Inventory player, Opening opening) {
            return new CraftPage(id, player, opening.context(CRAFT));
        }

        void refreshResult() { slotsChanged(getSlot(1).container); }

        @Override public Context context() { return context; }
        @Override public MenuType<?> getType() { return HearthclawCrabs.CRAFT_MENU.get(); }
        @Override public boolean stillValid(Player player) { return context.valid(player); }

    }

    public static final class FurnacePage extends FurnaceMenu implements Page {
        private final Context context;

        FurnacePage(int id, Inventory player, Context context, Container furnace, net.minecraft.world.inventory.ContainerData data) {
            super(id, player, furnace, data);
            this.context = context;
        }

        private FurnacePage(int id, Inventory player, Context context) {
            super(id, player);
            this.context = context;
        }

        static FurnaceMenu fromOpening(int id, Inventory player, Opening opening) {
            return new FurnacePage(id, player, opening.context(FURNACE));
        }

        @Override public Context context() { return context; }
        @Override public MenuType<?> getType() { return HearthclawCrabs.FURNACE_MENU.get(); }
        @Override public boolean stillValid(Player player) { return context.valid(player); }
    }

    public static final class SuppliesPage extends ChestMenu implements Page {
        private final Context context;

        SuppliesPage(int id, Inventory player, Context context, Container supplies) {
            super(HearthclawCrabs.SUPPLIES_MENU.get(), id, player, supplies, 1);
            this.context = context;
        }

        static ChestMenu fromOpening(int id, Inventory player, Opening opening) {
            return new SuppliesPage(id, player, opening.context(SUPPLIES), new SimpleContainer(KitchenEntity.SUPPLY_SLOTS));
        }

        @Override public Context context() { return context; }
        @Override public boolean stillValid(Player player) { return context.valid(player); }

        @Override
        protected Slot addSlot(Slot slot) {
            if (slot.container != getContainer()) return super.addSlot(slot);
            return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
                @Override public boolean mayPlace(ItemStack stack) { return KitchenRecipes.isSupply(stack); }
            });
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            if (index >= KitchenEntity.SUPPLY_SLOTS && !KitchenRecipes.isSupply(getSlot(index).getItem())) return ItemStack.EMPTY;
            return super.quickMoveStack(player, index);
        }
    }

    public static final class Cabinet extends AbstractContainerMenu {
        private final Container storage;

        public Cabinet(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(FoodCabinet.SIZE)); }

        Cabinet(int id, Inventory inventory, Container storage) {
            super(HearthclawCrabs.CABINET_MENU.get(), id);
            this.storage = storage;
            storage.startOpen(inventory.player);
            for (int i = 0; i < FoodCabinet.SIZE; i++) {
                addSlot(new Slot(storage, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return KitchenRecipes.isFood(stack, inventory.player.level()); }
                });
            }
            for (int i = 0; i < 27; i++) {
                addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, CABINET_BODY + 14 + i / 9 * 18));
            }
            for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, CABINET_BODY + 72));
        }

        @Override public boolean stillValid(Player player) { return storage.stillValid(player); }

        boolean isViewing(Container candidate) { return storage == candidate; }

        @Override
        public void removed(Player player) {
            super.removed(player);
            storage.stopOpen(player);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = getSlot(index);
            if (!slot.hasItem()) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index < FoodCabinet.SIZE) {
                if (!moveItemStackTo(stack, FoodCabinet.SIZE, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!slot.hasItem() || !KitchenRecipes.isFood(stack, player.level())
                    || !moveItemStackTo(stack, 0, FoodCabinet.SIZE, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(player, stack);
            return original;
        }
    }
}
