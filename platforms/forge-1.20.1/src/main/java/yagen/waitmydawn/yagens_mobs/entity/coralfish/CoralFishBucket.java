package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

public final class CoralFishBucket extends MobBucketItem {
    public CoralFishBucket(Properties properties) {
        super(CoralFishes.TYPE, () -> Fluids.WATER, () -> SoundEvents.BUCKET_EMPTY_FISH, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        var data = stack.getTag();
        var variant = data == null ? CoralFishVariant.TUBE : CoralFishVariant.fromId(data.getString(CoralFish.VARIANT_TAG));
        lines.add(Component.translatable("entity.yagens_mobs.coral_fish." + variant.id()).withStyle(ChatFormatting.GRAY));
    }
}
