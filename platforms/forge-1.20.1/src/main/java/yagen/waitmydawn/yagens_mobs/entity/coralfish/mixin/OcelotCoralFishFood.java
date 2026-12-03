package yagen.waitmydawn.yagens_mobs.entity.coralfish.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CompoundIngredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Ocelot.class)
abstract class OcelotCoralFishFood {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Ingredient;of([Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/crafting/Ingredient;"))
    private static Ingredient yagensMobs$addCoralFish(Ingredient original) {
        return CompoundIngredient.of(original, Ingredient.of(TagKey.create(Registries.ITEM,
                new ResourceLocation("minecraft", "ocelot_food"))));
    }
}
