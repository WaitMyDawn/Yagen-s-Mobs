package yagen.waitmydawn.yagens_mobs.entity.velocipod;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class VelocipodWhistleRecipe extends ShapelessRecipe {
    private static final MapCodec<ShapelessRecipe> CODEC = CraftingBookCategory.CODEC
            .optionalFieldOf("category", CraftingBookCategory.MISC)
            .xmap(VelocipodWhistleRecipe::new, ShapelessRecipe::category);
    private static final StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> STREAM_CODEC =
            CraftingBookCategory.STREAM_CODEC.<ShapelessRecipe>map(VelocipodWhistleRecipe::new, ShapelessRecipe::category).cast();

    public static final RecipeSerializer<ShapelessRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override public MapCodec<ShapelessRecipe> codec() { return CODEC; }

        @Override public StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> streamCodec() { return STREAM_CODEC; }
    };

    private VelocipodWhistleRecipe(CraftingBookCategory category) {
        super("", category, new ItemStack(ModItems.VELOCIPOD_WHISTLE.get()),
                List.of(Ingredient.of(ModItems.VELOCIPOD_WING_CASE.get()), Ingredient.of(Items.IRON_INGOT)));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !VelocipodWingCase.boundWingCase(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return VelocipodWingCase.assembleWhistle(input);
    }

    @Override
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return SERIALIZER;
    }
}
