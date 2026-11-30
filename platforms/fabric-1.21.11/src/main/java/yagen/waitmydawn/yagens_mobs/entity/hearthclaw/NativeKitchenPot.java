package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;
import vectorwing.farmersdelight.common.registry.ModBlocks;
import yagen.waitmydawn.yagens_mobs.compat.SaveTag;

public final class NativeKitchenPot extends CookingPotBlockEntity implements KitchenPot {
    @Nullable private final KitchenEntity kitchen;

    private NativeKitchenPot(@Nullable KitchenEntity kitchen, BlockPos pos, Level level) {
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

    @Override public void tick() {
        if (getLevel() instanceof ServerLevel level) cookingTick(level, getBlockPos(), getBlockState(), this);
    }

    @Override
    public void drop() {
        Level level = getLevel();
        if (level == null) return;
        for (ItemStack stack : getDroppableInventory()) Block.popResource(level, getBlockPos(), stack);
        if (!getMeal().isEmpty()) Block.popResource(level, getBlockPos(), getAsItem());
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) getInventory().setStackInSlot(slot, ItemStack.EMPTY);
    }

    @Override public CompoundTag save(HolderLookup.Provider lookup) { return saveCustomOnly(lookup); }

    @Override
    public void load(CompoundTag nativeTag, CompoundTag legacyTag, HolderLookup.Provider lookup) {
        if (!nativeTag.isEmpty()) {
            loadAdditional(SaveTag.input(lookup, nativeTag));
        } else if (!legacyTag.isEmpty()) {
            var legacy = NonNullList.withSize(8, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(SaveTag.input(lookup, legacyTag.getCompoundOrEmpty("Items")), legacy);
            for (int i = 0; i < legacy.size(); i++) {
                int slot = i < MEAL_DISPLAY_SLOT ? i : i + 1;
                getInventory().setStackInSlot(slot, legacy.get(i));
            }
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

        @Override public KitchenMenus.Context context() { return context; }
        @Override public MenuType<?> getType() { return HearthclawCrabs.POT_MENU.get(); }
        @Override public boolean stillValid(Player player) { return context.valid(player); }
    }
}
