package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin.KitchenCraftingStorage;
import net.minecraft.resources.Identifier;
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

    static void saveSlots(ValueOutput output, Container container) {
        var stacks = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < stacks.size(); i++) stacks.set(i, container.getItem(i));
        ContainerHelper.saveAllItems(output, stacks);
    }

    static void loadSlots(ValueInput input, Container container) {
        var stacks = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, stacks);
        for (int i = 0; i < stacks.size(); i++) container.setItem(i, stacks.get(i));
    }

    record Opening(BlockPos position, View view) {
        static final StreamCodec<RegistryFriendlyByteBuf, Opening> CODEC = StreamCodec.of(
                (buffer, opening) -> {
                    buffer.writeBlockPos(opening.position());
                    opening.view().write(buffer);
                },
                buffer -> new Opening(buffer.readBlockPos(), View.read(buffer)));

        Context context(int page) { return new Context(page, position, null, view); }
    }

    record CabinetOpening(java.util.List<Identifier> materials) {
        static final StreamCodec<RegistryFriendlyByteBuf, CabinetOpening> CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list()), CabinetOpening::materials,
                CabinetOpening::new);
    }

    public interface Page {
        Context context();
    }

    public record View(boolean open, boolean powered, int remaining, @Nullable Identifier order,
                       @Nullable Identifier daily, ItemStack icon) {
        void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeBoolean(open);
            buffer.writeBoolean(powered);
            buffer.writeVarInt(remaining);
            buffer.writeNullable(order, (out, id) -> out.writeIdentifier(id));
            buffer.writeNullable(daily, (out, id) -> out.writeIdentifier(id));
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, icon);
        }

        static View read(RegistryFriendlyByteBuf buffer) {
            return new View(buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(),
                    buffer.readNullable(in -> in.readIdentifier()), buffer.readNullable(in -> in.readIdentifier()),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
        }
    }

    public static final class Context {
        private final int page;
        private final BlockPos pos;
        @Nullable private final KitchenEntity kitchen;
        private View view;
        private boolean retainingGrid;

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

        @Override
        public void execute(java.util.function.BiConsumer<Level, BlockPos> action) {
            if (!context.retainingGrid) ContainerLevelAccess.super.execute(action);
        }
    }

    public static final class CraftPage extends CraftingMenu implements Page {
        private final Context context;

        CraftPage(int id, Inventory player, Context context) {
            super(id, player, new Access(context));
            this.context = context;
            if (context.kitchen() != null) {
                ((KitchenCraftingStorage) craftSlots).yagens$bindStoredGrid(context.kitchen().craftGrid());
            }
        }

        @Override public void removed(Player player) {
            context.retainingGrid = true;
            try {
                super.removed(player);
            } finally {
                context.retainingGrid = false;
            }
        }

        @Override public void slotsChanged(Container container) {
            super.slotsChanged(container);
            if (context != null && context.kitchen() != null) context.kitchen().gridChanged(this);
        }

        static CraftingMenu fromOpening(int id, Inventory player, Opening opening) {
            return new CraftPage(id, player, opening.context(CRAFT));
        }

        void refreshResult() { super.slotsChanged(craftSlots); }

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

        public Cabinet(int id, Inventory inventory, CabinetOpening opening) {
            this(id, inventory, new SimpleContainer(FoodCabinet.SIZE) {
                private final java.util.Set<net.minecraft.world.item.Item> materials = opening.materials().stream()
                        .map(net.minecraft.core.registries.BuiltInRegistries.ITEM::getValue)
                        .collect(java.util.stream.Collectors.toUnmodifiableSet());

                @Override public boolean canPlaceItem(int index, ItemStack stack) {
                    return KitchenRecipes.isFood(stack, null) || materials.contains(stack.getItem());
                }
            });
        }

        Cabinet(int id, Inventory inventory, Container storage) {
            super(HearthclawCrabs.CABINET_MENU.get(), id);
            this.storage = storage;
            storage.startOpen(inventory.player);
            for (int i = 0; i < FoodCabinet.SIZE; i++) {
                addSlot(new Slot(storage, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return storage.canPlaceItem(getContainerSlot(), stack); }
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
            } else if (!slot.hasItem() || !storage.canPlaceItem(0, stack)
                    || !moveItemStackTo(stack, 0, FoodCabinet.SIZE, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(player, stack);
            return original;
        }
    }
}
