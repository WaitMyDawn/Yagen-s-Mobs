package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

final class WeaverPatchRecipe implements SmithingRecipe {
    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return input.addition().isEmpty() && WeaverSmithing.canClearPenalty(input.template(), input.base());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        var result = input.base().copyWithCount(1);
        result.remove(DataComponents.REPAIR_COST);
        return result;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.of(Ingredient.of(WeaverSpiders.ANVIL_PATCH));
    }

    @Override
    public Ingredient baseIngredient() {
        return BaseItems.INGREDIENT;
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.empty();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    private static final class BaseItems {
        private static final Ingredient INGREDIENT = Ingredient.of(BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<WeaverPatchRecipe> getSerializer() {
        return WeaverSpiders.PATCH_RECIPE;
    }

}
