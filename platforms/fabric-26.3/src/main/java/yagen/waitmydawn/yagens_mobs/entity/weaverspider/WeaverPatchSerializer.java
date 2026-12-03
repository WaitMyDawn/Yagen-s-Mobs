package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

final class WeaverPatchSerializer {
    private static final WeaverPatchRecipe RECIPE = new WeaverPatchRecipe();
    static final RecipeSerializer<WeaverPatchRecipe> INSTANCE =
            new RecipeSerializer<>(MapCodec.unit(RECIPE), StreamCodec.unit(RECIPE));

    private WeaverPatchSerializer() {}
}
