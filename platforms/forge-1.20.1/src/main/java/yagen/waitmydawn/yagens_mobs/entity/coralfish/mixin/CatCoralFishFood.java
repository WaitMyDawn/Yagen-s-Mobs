package yagen.waitmydawn.yagens_mobs.entity.coralfish.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CompoundIngredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Cat.class)
abstract class CatCoralFishFood {
    // The shared ingredient is also captured by the cat's temptation goal.
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Ingredient;of([Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/crafting/Ingredient;"))
    private static Ingredient yagensMobs$addCoralFish(Ingredient original) {
        return CompoundIngredient.of(original, Ingredient.of(TagKey.create(Registries.ITEM,
                new ResourceLocation("minecraft", "cat_food"))));
    }
}
