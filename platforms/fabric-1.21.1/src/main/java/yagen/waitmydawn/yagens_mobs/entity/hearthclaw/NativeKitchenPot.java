package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModBlocks;
import vectorwing.farmersdelight.refabricated.inventory.ItemStackHandler;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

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

    static @Nullable KitchenRecipes.Batch bake(Recipe<?> recipe, List<ItemStack> ingredients, ServerLevel level) {
        if (!(recipe instanceof CookingPotRecipe cooking)) return null;
        var stacks = new ItemStackHandler(KitchenRecipes.POT_INPUTS);
        for (int i = 0; i < ingredients.size(); i++) stacks.setStackInSlot(i, ingredients.get(i));
        var input = new RecipeWrapper(stacks);
        return cooking.matches(input, level) ? KitchenRecipes.batch(cooking, input, level) : null;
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
        if (!getMeal().isEmpty()) Block.popResource(level, getBlockPos(), getAsItem());
        clearContent();
    }

    @Override public CompoundTag save(HolderLookup.Provider lookup) { return saveCustomOnly(lookup); }

    @Override
    public void load(CompoundTag nativeTag, CompoundTag legacyTag, HolderLookup.Provider lookup) {
        if (!nativeTag.isEmpty()) {
            loadAdditional(nativeTag, lookup);
        } else if (!legacyTag.isEmpty()) {
            var legacy = new SimpleContainer(8);
            KitchenMenus.loadSlots(legacyTag.getCompound("Items"), legacy, lookup);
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

        @Override public KitchenMenus.Context context() { return context; }
        @Override public MenuType<?> getType() { return HearthclawCrabs.POT_MENU.get(); }
        @Override public boolean stillValid(Player player) { return context.valid(player); }
    }
}
