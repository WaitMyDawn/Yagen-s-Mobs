package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

public final class WeaverSmithing {
    private WeaverSmithing() {}

    public static boolean isRepairRecipe(Recipe<?> recipe) {
        return recipe instanceof WeaverPatchRecipe;
    }

    static boolean canClearPenalty(ItemStack template, ItemStack base) {
        return template.is(WeaverSpiders.ANVIL_PATCH) && !base.isEmpty()
                && base.getOrDefault(DataComponents.REPAIR_COST, 0) > 0;
    }

    private static boolean acceptsRepairBase(SmithingMenu menu, ItemStack stack) {
        return canClearPenalty(menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem(), stack);
    }

    public static boolean canQuickMoveBase(SmithingMenu menu, ItemStack stack) {
        return !menu.getSlot(SmithingMenu.BASE_SLOT).hasItem() && acceptsRepairBase(menu, stack);
    }

    public static Slot withRepairCheck(SmithingMenu menu, Slot original) {
        return new Slot(original.container, original.getContainerSlot(), original.x, original.y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return original.mayPlace(stack) || acceptsRepairBase(menu, stack);
            }
        };
    }
}
