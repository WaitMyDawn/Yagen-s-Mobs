package yagen.waitmydawn.yagens_mobs.registries;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.common.brewing.IBrewingRecipe;

public record PotionMix(Potion input, Item reagent, Potion result) implements IBrewingRecipe {
    @Override
    public boolean isInput(ItemStack stack) {
        return (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))
                && PotionUtils.getPotion(stack) == input;
    }

    @Override
    public boolean isIngredient(ItemStack stack) {
        return stack.is(reagent);
    }

    @Override
    public ItemStack getOutput(ItemStack inputStack, ItemStack ingredient) {
        return isInput(inputStack) && isIngredient(ingredient)
                ? PotionUtils.setPotion(new ItemStack(inputStack.getItem()), result) : ItemStack.EMPTY;
    }
}
