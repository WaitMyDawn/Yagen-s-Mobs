package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.BreakthroughLevels;

@Mixin(AnvilMenu.class)
abstract class WeaverAnvilLevels {
    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
    private int yagens$limitWovenEnchantment(Enchantment enchantment, Operation<Integer> original) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        return BreakthroughLevels.anvilLimit(menu.getSlot(0).getItem(), menu.getSlot(1).getItem(), enchantment, original.call(enchantment));
    }

    @WrapOperation(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;setEnchantments(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V"))
    private void yagens$recordWovenLevels(ItemStack output, ItemEnchantments result, Operation<Void> original) {
        original.call(output, result);
        AnvilMenu menu = (AnvilMenu) (Object) this;
        BreakthroughLevels.preserveAnvilLevels(menu.getSlot(0).getItem(), menu.getSlot(1).getItem(), output, result);
    }
}
