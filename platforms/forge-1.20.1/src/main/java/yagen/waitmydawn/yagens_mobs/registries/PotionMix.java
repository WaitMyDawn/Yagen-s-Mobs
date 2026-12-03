package yagen.waitmydawn.yagens_mobs.registries;

import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.crafting.PartialNBTIngredient;

public final class PotionMix extends BrewingRecipe {
    private final Item bottle;
    private final Potion input;

    private PotionMix(Item bottle, Potion input, Ingredient reagent, Potion result) {
        super(PartialNBTIngredient.of(bottle, PotionUtils.setPotion(new ItemStack(bottle), input).getOrCreateTag()),
                reagent, PotionUtils.setPotion(new ItemStack(bottle), result));
        this.bottle = bottle;
        this.input = input;
    }

    public static void register(Potion input, Potion result, ItemLike... reagents) {
        var ingredient = Ingredient.of(reagents);
        // A fixed output per bottle form allows recipe viewers to enumerate each transformation.
        for (Item bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
            BrewingRecipeRegistry.addRecipe(new PotionMix(bottle, input, ingredient, result));
        }
    }

    @Override
    public boolean isInput(ItemStack stack) {
        return stack.is(bottle) && PotionUtils.getPotion(stack) == input;
    }
}
