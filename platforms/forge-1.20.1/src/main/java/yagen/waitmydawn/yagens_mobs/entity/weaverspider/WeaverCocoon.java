package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

final class WeaverCocoon extends Item {
    private static final String POINTS = "EnchantmentPoints";

    WeaverCocoon(Properties properties) {
        super(properties);
    }

    static ItemStack pack(EnchantmentStock stock) {
        var stack = new ItemStack(WeaverSpiders.COCOON.get());
        if (!stock.isEmpty()) write(stack, stock);
        return stack;
    }

    static void write(ItemStack stack, EnchantmentStock stock) {
        stack.getOrCreateTag().put(POINTS, stock.save());
    }

    static EnchantmentStock read(ItemStack stack) {
        var stock = new EnchantmentStock();
        var stored = stack.getTagElement(POINTS);
        if (stored != null) stock.load(stored);
        return stock;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flags) {
        var points = read(stack).snapshot();
        if (points.isEmpty()) {
            tooltip.add(Component.translatable("item.yagens_mobs.weaver_cocoon.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        var entries = points.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();
        int visible = Math.min(entries.size(), 8);
        for (var entry : entries.subList(0, visible)) {
            var id = entry.getKey();
            Component name = BuiltInRegistries.ENCHANTMENT.getOptional(id)
                    .<Component>map(enchantment -> Component.translatable(enchantment.getDescriptionId()))
                    .orElseGet(() -> Component.literal(id.toString()));
            tooltip.add(Component.translatable("item.yagens_mobs.weaver_cocoon.points", name, entry.getValue())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (visible < entries.size()) {
            tooltip.add(Component.translatable("item.yagens_mobs.weaver_cocoon.more", entries.size() - visible)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
