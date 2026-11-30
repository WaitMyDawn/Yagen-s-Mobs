package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

interface KitchenPot {
    static boolean available() { return ModList.get().isLoaded("farmersdelight"); }

    static @Nullable KitchenPot create(KitchenEntity kitchen, Level level) {
        return available() ? NativeKitchenPot.create(kitchen, level) : null;
    }

    static AbstractContainerMenu clientMenu(int id, Inventory inventory, KitchenMenus.Context context) {
        if (!available()) throw new IllegalStateException("Farmer's Delight kitchen page is unavailable");
        return NativeKitchenPot.clientMenu(id, inventory, context);
    }

    void tick();
    void drop();
    CompoundTag save();
    void load(CompoundTag nativeTag, CompoundTag legacyTag);
    AbstractContainerMenu menu(int id, Inventory player, KitchenMenus.Context context);
}
