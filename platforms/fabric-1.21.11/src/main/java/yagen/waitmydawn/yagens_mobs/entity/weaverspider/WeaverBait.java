package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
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

    WeaverBait(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".description").withStyle(ChatFormatting.GRAY));
    }
}
