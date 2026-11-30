package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.BiConsumer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenMenus;

@Mixin(CraftingMenu.class)
abstract class KitchenCraftingStorage {
    @WrapOperation(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At(value = "NEW", target = "(Lnet/minecraft/world/inventory/AbstractContainerMenu;II)Lnet/minecraft/world/inventory/TransientCraftingContainer;"))
    private TransientCraftingContainer yagens$kitchenGrid(AbstractContainerMenu menu, int width, int height,
            Operation<TransientCraftingContainer> original, @Local(argsOnly = true) ContainerLevelAccess access) {
        if (access instanceof KitchenMenus.Access kitchen) return kitchen.grid(menu, width, height);
        return original.call(menu, width, height);
    }

    @WrapOperation(method = "removed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"))
    private void yagens$retainKitchenGrid(ContainerLevelAccess access, BiConsumer<?, ?> callback, Operation<Void> original) {
        if (!(access instanceof KitchenMenus.Access)) original.call(access, callback);
    }
}
