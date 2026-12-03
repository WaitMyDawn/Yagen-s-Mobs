package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeavingKnowledge;

@Mixin(EnchantmentHelper.class)
abstract class WeavingKnowledgeLevels {
    @ModifyExpressionValue(method = "selectEnchantment", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;clamp(III)I"))
    private static int yagens$afterRandomEnchantmentLevel(int level) {
        return WeavingKnowledge.boostLevel(level);
    }
}
