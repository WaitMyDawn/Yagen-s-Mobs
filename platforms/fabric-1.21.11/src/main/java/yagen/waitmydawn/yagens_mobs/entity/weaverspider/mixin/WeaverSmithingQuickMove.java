package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSmithing;

@Mixin(SmithingMenu.class)
abstract class WeaverSmithingQuickMove {
    @ModifyReturnValue(method = "canMoveIntoInputSlots", at = @At("RETURN"))
    private boolean yagens$includeRepairBase(boolean vanilla, ItemStack stack) {
        return vanilla || WeaverSmithing.canQuickMoveBase((SmithingMenu) (Object) this, stack);
    }
}
