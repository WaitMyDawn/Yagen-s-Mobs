package yagen.waitmydawn.yagens_mobs.entity.weaverspider.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipePropertySet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSmithing;

@Mixin(targets = "net.minecraft.world.item.crafting.RecipeManager$IngredientCollector")
abstract class WeaverSmithingIngredients {
    @Shadow @Final ResourceKey<RecipePropertySet> key;

    // An item-only property set cannot represent the prior-work component constraint.
    @Inject(method = "accept(Lnet/minecraft/world/item/crafting/Recipe;)V", at = @At("HEAD"), cancellable = true)
    private void yagens$skipDynamicSmithingBase(Recipe<?> recipe, CallbackInfo ci) {
        if (key == RecipePropertySet.SMITHING_BASE && WeaverSmithing.isRepairRecipe(recipe)) ci.cancel();
    }
}
