package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.level.Level;

final class WeaverPatchRecipe implements SmithingRecipe {
    private final ResourceLocation id;

    WeaverPatchRecipe(ResourceLocation id) {
        this.id = id;
    }

    @Override
    public boolean matches(Container input, Level level) {
        return isTemplateIngredient(input.getItem(0)) && isBaseIngredient(input.getItem(1)) && isAdditionIngredient(input.getItem(2));
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        var result = input.getItem(1).copyWithCount(1);
        result.removeTagKey("RepairCost");
        return result;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.is(WeaverSpiders.ANVIL_PATCH.get());
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        var data = stack.getTag();
        return !stack.isEmpty() && data != null && data.contains("RepairCost", Tag.TAG_ANY_NUMERIC) && data.getInt("RepairCost") > 0;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.isEmpty();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WeaverSpiders.PATCH_RECIPE.get();
    }

    static final class Serializer implements RecipeSerializer<WeaverPatchRecipe> {
        @Override
        public WeaverPatchRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new WeaverPatchRecipe(id);
        }

        @Override
        public WeaverPatchRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new WeaverPatchRecipe(id);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, WeaverPatchRecipe recipe) {}
    }
}
