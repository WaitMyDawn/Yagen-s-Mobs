package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class BreakthroughLevels {
    private static final String KEY = "YagensWeaverBreakthrough";

    private BreakthroughLevels() {}

    static void mark(ItemStack book, ItemEnchantments enchantments) {
        var levels = new CompoundTag();
        for (var entry : enchantments.entrySet()) {
            var holder = entry.getKey();
            int level = entry.getIntValue();
            if (level > holder.value().getMaxLevel()) put(levels, holder, level);
        }
        save(book, levels);
    }

    public static int anvilLimit(ItemStack left, ItemStack right, Enchantment enchantment, int vanilla) {
        if (!hasAuthorization(left) && !hasAuthorization(right)) return vanilla;
        var rightLevels = EnchantmentHelper.getEnchantmentsForCrafting(right);
        for (var holder : rightLevels.keySet()) {
            if (holder.value() != enchantment) continue;
            return Math.max(vanilla, allowed(left, right, holder));
        }
        return vanilla;
    }

    public static void preserveAnvilLevels(ItemStack left, ItemStack right, ItemStack output, ItemEnchantments result) {
        if (!hasAuthorization(left) && !hasAuthorization(right)) return;
        var levels = new CompoundTag();
        for (var entry : result.entrySet()) {
            var holder = entry.getKey();
            int level = entry.getIntValue();
            if (level > holder.value().getMaxLevel() && level <= allowed(left, right, holder)) put(levels, holder, level);
        }
        save(output, levels);
    }

    private static boolean hasAuthorization(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(KEY);
    }

    private static int allowed(ItemStack left, ItemStack right, Holder<Enchantment> enchantment) {
        int retained = authorization(left, enchantment);
        int added = right.is(Items.ENCHANTED_BOOK) && enchantment.value().isSupportedItem(left) ? authorization(right, enchantment) : 0;
        return Math.max(retained, added);
    }

    private static int authorization(ItemStack stack, Holder<Enchantment> enchantment) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        var key = enchantment.unwrapKey().orElse(null);
        if (key == null) return 0;
        var stored = data.copyTag().getCompoundOrEmpty(KEY);
        if (stored.isEmpty()) return 0;
        int limit = Math.min(enchantment.value().getMaxLevel() + 3, stored.getIntOr(key.identifier().toString(), 0));
        int actual = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment);
        return Math.min(actual, limit);
    }

    private static void put(CompoundTag levels, Holder<Enchantment> holder, int level) {
        holder.unwrapKey().ifPresent(key -> levels.putInt(key.identifier().toString(), level));
    }

    private static void save(ItemStack stack, CompoundTag levels) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (levels.isEmpty() && (data == null || !data.copyTag().contains(KEY))) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (levels.isEmpty()) tag.remove(KEY);
            else tag.put(KEY, levels);
        });
    }
}
