package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.SlotItemHandler;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;
import vectorwing.farmersdelight.common.registry.ModBlocks;

public final class NativeKitchenPot extends CookingPotBlockEntity implements KitchenPot {
    private final KitchenEntity kitchen;

    private NativeKitchenPot(KitchenEntity kitchen, BlockPos pos, Level level) {
        super(pos, ModBlocks.COOKING_POT.get().defaultBlockState());
        this.kitchen = kitchen;
        setLevel(level);
    }

    static KitchenPot create(KitchenEntity kitchen, Level level) {
        return new NativeKitchenPot(kitchen, kitchen.getBlockPos(), level);
    }

    static AbstractContainerMenu clientMenu(int id, Inventory inventory, KitchenMenus.Context context) {
        return new NativeKitchenPot(null, context.pos(), inventory.player.level()).menu(id, inventory, context);
    }

    @Override public boolean isHeated() { return true; }
    @Override public boolean isHeated(Level level, BlockPos pos) { return true; }

    @Override
    protected void inventoryChanged() {
        // This pot is hosted by the kitchen rather than registered as a block entity in the chunk.
        if (kitchen != null) kitchen.setChanged();
    }

    @Override public void tick() { cookingTick(getLevel(), getBlockPos(), getBlockState(), this); }

    @Override
    public void drop() {
        Level level = getLevel();
        if (level == null) return;
        for (ItemStack stack : getDroppableInventory()) Block.popResource(level, getBlockPos(), stack);
        if (!getMeal().isEmpty()) {
            var mealPot = new ItemStack(ModBlocks.COOKING_POT.get());
            mealPot.addTagElement("BlockEntityTag", writeMeal(new CompoundTag()));
            Block.popResource(level, getBlockPos(), mealPot);
        }
        for (int i = 0; i < getInventory().getSlots(); i++) getInventory().setStackInSlot(i, ItemStack.EMPTY);
    }

    @Override public CompoundTag save() { var tag = new CompoundTag();
        saveAdditional(tag);
        return tag; }

    @Override
    public void load(CompoundTag nativeTag, CompoundTag legacyTag) {
        if (!nativeTag.isEmpty()) {
            load(nativeTag);
        } else if (!legacyTag.isEmpty()) {
            var legacy = new SimpleContainer(8);
            KitchenMenus.loadSlots(legacyTag.getCompound("Items"), legacy);
            for (int i = 0; i < 8; i++) getInventory().setStackInSlot(i < 6 ? i : i + 1, legacy.getItem(i));
        }
    }

    @Override public AbstractContainerMenu menu(int id, Inventory player, KitchenMenus.Context context) {
        return new PotPage(id, player, context);
    }

    public final class PotPage extends CookingPotMenu implements KitchenMenus.Page {
        private final KitchenMenus.Context context;

        private PotPage(int id, Inventory player, KitchenMenus.Context context) {
            super(id, player, NativeKitchenPot.this, cookingPotData);
            this.context = context;
        }

        @Override
        protected Slot addSlot(Slot slot) {
            if (slots.size() < KitchenRecipes.POT_INPUTS && slot.getClass() == SlotItemHandler.class) {
                var input = (SlotItemHandler) slot;
                slot = new SlotItemHandler(input.getItemHandler(), input.getSlotIndex(), input.x, input.y) {
                    @Override
                    public boolean mayPickup(Player player) {
                        // JEI 15 checks that the input grid can be cleared, including empty slots.
                        return !hasItem() || super.mayPickup(player);
                    }
                };
            }
            return super.addSlot(slot);
        }

        @Override public KitchenMenus.Context context() { return context; }
        @Override public MenuType<?> getType() { return HearthclawCrabs.POT_MENU.get(); }
        @Override public boolean stillValid(Player player) { return context.valid(player); }
    }
}
