package yagen.waitmydawn.yagens_mobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.peacock.WindEnchantment;

@Mixin(EnchantmentHelper.class)
abstract class WindEnchantmentSelection {
    @WrapOperation(method = "getAvailableEnchantmentResults", at = @At(value = "NEW",
            target = "(Lnet/minecraft/world/item/enchantment/Enchantment;I)Lnet/minecraft/world/item/enchantment/EnchantmentInstance;"))
    private static EnchantmentInstance yagens_mobs$windWeight(Enchantment enchantment, int level,
                                                            Operation<EnchantmentInstance> original) {
        // Forge 1.20.1 exposes four legacy rarity weights. The table also needs the intermediate Gale weight.
        return enchantment instanceof WindEnchantment wind && wind.hasCustomSelectionWeight()
                ? wind.weightedOffer(level) : original.call(enchantment, level);
    }
}
