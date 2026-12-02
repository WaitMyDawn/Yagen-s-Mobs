package yagen.waitmydawn.yagens_mobs.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeTabIconCycle {
    @Unique private static final long yagens$ICON_DURATION_NANOS = 1_000_000_000L;
    @Unique private static ItemStack yagens$lastIcon = ItemStack.EMPTY;
    @Unique private Collection<ItemStack> yagens$sourceItems;
    @Unique private List<ItemStack> yagens$tabIcons = List.of();
    @Unique private long yagens$cycleStart;
    @Unique private int yagens$startIndex;

    // The icon lookup is unique to the tab button, whose render method was renamed in 26.3.
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/CreativeModeTab;getIconItem()Lnet/minecraft/world/item/ItemStack;"),
            require = 1, allow = 1)
    private ItemStack yagens$cycleTabIcon(CreativeModeTab tab, Operation<ItemStack> original) {
        var id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
        if (id == null || !id.getNamespace().equals(ModIdentity.ID) || !id.getPath().equals("yagens_mobs")) {
            return original.call(tab);
        }

        var displayItems = tab.getDisplayItems();
        long now = System.nanoTime();
        if (displayItems != yagens$sourceItems) {
            yagens$sourceItems = displayItems;
            yagens$tabIcons = List.copyOf(displayItems);
            yagens$cycleStart = now;
            yagens$startIndex = 0;
            // The tab can be rebuilt while the inventory is closed, so resume by stack content.
            for (int index = 0; index < yagens$tabIcons.size(); index++) {
                if (ItemStack.matches(yagens$tabIcons.get(index), yagens$lastIcon)) {
                    yagens$startIndex = index;
                    break;
                }
            }
        }
        if (yagens$tabIcons.isEmpty()) return original.call(tab);
        long step = (now - yagens$cycleStart) / yagens$ICON_DURATION_NANOS;
        yagens$lastIcon = yagens$tabIcons.get((int) ((yagens$startIndex + step) % yagens$tabIcons.size()));
        return yagens$lastIcon;
    }
}
