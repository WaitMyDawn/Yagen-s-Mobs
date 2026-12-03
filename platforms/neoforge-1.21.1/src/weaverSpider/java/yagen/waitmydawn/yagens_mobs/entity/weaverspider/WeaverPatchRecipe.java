package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

final class WeaverPatchRecipe implements SmithingRecipe {
    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return isTemplateIngredient(input.template()) && isBaseIngredient(input.base()) && isAdditionIngredient(input.addition());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        var result = input.base().copyWithCount(1);
        result.remove(DataComponents.REPAIR_COST);
        return result;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.is(WeaverSpiders.ANVIL_PATCH.get());
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return !stack.isEmpty() && stack.getOrDefault(DataComponents.REPAIR_COST, 0) > 0;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.isEmpty();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WeaverSpiders.PATCH_RECIPE.get();
    }

    static final class Serializer implements RecipeSerializer<WeaverPatchRecipe> {
        private static final WeaverPatchRecipe RECIPE = new WeaverPatchRecipe();

        @Override
        public MapCodec<WeaverPatchRecipe> codec() {
            return MapCodec.unit(RECIPE);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WeaverPatchRecipe> streamCodec() {
            return StreamCodec.unit(RECIPE);
        }
    }
}
