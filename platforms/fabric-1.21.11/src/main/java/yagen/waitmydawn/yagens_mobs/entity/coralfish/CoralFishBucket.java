package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.material.Fluids;

public final class CoralFishBucket extends MobBucketItem {
    public CoralFishBucket(Properties properties) {
        super(CoralFishes.TYPE, Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        var data = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        var variant = CoralFishVariant.fromId(data.getStringOr(CoralFish.VARIANT_TAG, CoralFishVariant.TUBE.id()));
        lines.accept(Component.translatable("entity.yagens_mobs.coral_fish." + variant.id()).withStyle(ChatFormatting.GRAY));
    }
}
