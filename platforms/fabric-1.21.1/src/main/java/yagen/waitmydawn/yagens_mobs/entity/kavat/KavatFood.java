package yagen.waitmydawn.yagens_mobs.entity.kavat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class KavatFood {
    private KavatFood() {}

    static @Nullable FoodProperties properties(ItemStack stack, LivingEntity consumer) {
        return stack.get(DataComponents.FOOD);
    }
}
