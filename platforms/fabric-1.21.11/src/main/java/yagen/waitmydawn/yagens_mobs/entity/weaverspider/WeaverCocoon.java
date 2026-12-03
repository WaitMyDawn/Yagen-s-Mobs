package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

final class WeaverCocoon extends Item {
    private static final String POINTS = "EnchantmentPoints";

    WeaverCocoon(Properties properties) {
        super(properties);
    }

    static ItemStack pack(EnchantmentStock stock) {
        var stack = new ItemStack(WeaverSpiders.COCOON);
        if (!stock.isEmpty()) write(stack, stock);
        return stack;
    }

    static void write(ItemStack stack, EnchantmentStock stock) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(POINTS, stock.save()));
    }

    static EnchantmentStock read(ItemStack stack) {
        var stock = new EnchantmentStock();
        stock.load(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(POINTS));
        return stock;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flags) {
        var points = read(stack).snapshot();
        if (points.isEmpty()) {
            tooltip.accept(Component.translatable("item.yagens_mobs.weaver_cocoon.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        var provider = context.registries();
        var entries = points.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();
        int visible = Math.min(entries.size(), 8);
        for (var entry : entries.subList(0, visible)) {
            var id = entry.getKey();
            Component name = provider == null ? Component.literal(id.toString()) : provider.lookup(Registries.ENCHANTMENT)
                    .flatMap(registry -> registry.get(ResourceKey.create(Registries.ENCHANTMENT, id)))
                    .map(enchantment -> enchantment.value().description()).orElseGet(() -> Component.literal(id.toString()));
            tooltip.accept(Component.translatable("item.yagens_mobs.weaver_cocoon.points", name, entry.getValue())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (visible < entries.size()) {
            tooltip.accept(Component.translatable("item.yagens_mobs.weaver_cocoon.more", entries.size() - visible)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
