package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import java.util.List;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;

final class ServingPlateItem extends BlockItem {
    ServingPlateItem(ServingPlateBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return super.use(level, player, hand);
        if (level.isClientSide) toggleDisplay(player);
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    private static void toggleDisplay(Player player) {
        var setting = ClientConfigs.HEARTHCLAW_PLATE_DISPLAY;
        var mode = setting.get() == ClientConfigs.PlateDisplay.FLAT
                ? ClientConfigs.PlateDisplay.UPRIGHT : ClientConfigs.PlateDisplay.FLAT;
        setting.set(mode);
        setting.save();
        player.displayClientMessage(Component.translatable(
                mode == ClientConfigs.PlateDisplay.FLAT
                        ? "message.yagens_mobs.hearthclaw_plate.flat" : "message.yagens_mobs.hearthclaw_plate.upright"), true);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        var contents = getBlockEntityData(stack);
        return contents != null && !contents.getList("Items", Tag.TAG_COMPOUND).isEmpty() ? 1 : super.getMaxStackSize();
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack top = ItemStack.EMPTY;
        ItemStack first = ItemStack.EMPTY;
        boolean mixed = false;
        var contents = getBlockEntityData(stack);
        if (contents == null) return super.getName(stack);
        for (ItemStack food : ServingPlate.readFoods(contents)) {
            if (food.isEmpty()) continue;
            if (first.isEmpty()) first = food;
            mixed |= !first.is(food.getItem());
            top = food;
        }
        if (top.isEmpty()) return super.getName(stack);
        return Component.translatable(getDescriptionId() + (mixed ? ".mixed" : ".filled"), top.getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.yagens_mobs.hearthclaw_plate").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
