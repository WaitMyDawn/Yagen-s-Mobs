package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

final class WeaverBait extends Item {
    enum Kind {
        UNBINDING("unbinding_thread_bait"),
        SHUFFLE("shuffle_thread_bait"),
        BREAKTHROUGH("breakthrough_thread_bait"),
        REDISTRIBUTE("redistribute_thread_bait"),
        RESERVE("reserve_thread_bait"),
        DOUBLE_WEAVE("double_weave_thread_bait");

        final String path;

        Kind(String path) {
            this.path = path;
        }
    }

    final Kind kind;

    WeaverBait(Kind kind) {
        super(new Item.Properties());
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".description").withStyle(ChatFormatting.GRAY));
    }
}
