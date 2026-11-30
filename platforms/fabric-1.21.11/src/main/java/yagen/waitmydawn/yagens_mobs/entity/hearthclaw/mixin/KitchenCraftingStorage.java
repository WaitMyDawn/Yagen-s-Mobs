package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TransientCraftingContainer.class)
public interface KitchenCraftingStorage {
    @Mutable
    @Accessor("items")
    void yagens$bindStoredGrid(NonNullList<ItemStack> items);
}
