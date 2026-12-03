package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSmithing;

@Mixin(ItemCombinerMenu.class)
abstract class WeaverSmithingInputs {
    @ModifyArg(method = "createInputSlots", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ItemCombinerMenu;addSlot(Lnet/minecraft/world/inventory/Slot;)Lnet/minecraft/world/inventory/Slot;"))
    private Slot yagens$allowComponentBasedSmithing(Slot slot) {
        if ((Object) this instanceof SmithingMenu menu && slot.getContainerSlot() == SmithingMenu.BASE_SLOT) {
            return WeaverSmithing.withRepairCheck(menu, slot);
        }
        return slot;
    }
}
