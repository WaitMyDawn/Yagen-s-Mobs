package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

final class WeaverPatchSerializer implements RecipeSerializer<WeaverPatchRecipe> {
    static final WeaverPatchSerializer INSTANCE = new WeaverPatchSerializer();
    private static final WeaverPatchRecipe RECIPE = new WeaverPatchRecipe();

    private WeaverPatchSerializer() {}

    @Override
    public MapCodec<WeaverPatchRecipe> codec() {
        return MapCodec.unit(RECIPE);
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, WeaverPatchRecipe> streamCodec() {
        return StreamCodec.unit(RECIPE);
    }
}
