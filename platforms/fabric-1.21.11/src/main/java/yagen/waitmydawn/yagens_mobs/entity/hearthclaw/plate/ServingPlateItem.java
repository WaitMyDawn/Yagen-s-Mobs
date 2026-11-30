package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;

final class ServingPlateItem extends BlockItem {
    ServingPlateItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return super.use(level, player, hand);
        if (level.isClientSide()) showDisplayMode(player);
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    private static void showDisplayMode(Player player) {
        var mode = ClientConfigs.togglePlateDisplay();
        String key = mode == ClientConfigs.PlateDisplay.FLAT
                ? "message.yagens_mobs.hearthclaw_plate.flat" : "message.yagens_mobs.hearthclaw_plate.upright";
        player.displayClientMessage(Component.translatable(key), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack top = ItemStack.EMPTY;
        ItemStack first = ItemStack.EMPTY;
        boolean mixed = false;
        var contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        for (ItemStack food : contents.nonEmptyItems()) {
            if (first.isEmpty()) first = food;
            mixed |= !first.is(food.getItem());
            top = food;
        }
        if (top.isEmpty()) return super.getName(stack);
        return Component.translatable(getDescriptionId() + (mixed ? ".mixed" : ".filled"), top.getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("tooltip.yagens_mobs.hearthclaw_plate").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
