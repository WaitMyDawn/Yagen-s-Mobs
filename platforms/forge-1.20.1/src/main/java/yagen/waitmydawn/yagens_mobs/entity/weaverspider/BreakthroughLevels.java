package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class BreakthroughLevels {
    private static final String KEY = "YagensWeaverBreakthrough";

    private BreakthroughLevels() {}

    static void mark(ItemStack book, Map<Enchantment, Integer> enchantments) {
        var levels = new CompoundTag();
        for (var entry : enchantments.entrySet()) {
            if (entry.getValue() > entry.getKey().getMaxLevel()) put(levels, entry.getKey(), entry.getValue());
        }
        save(book, levels);
    }

    public static int anvilLimit(ItemStack left, ItemStack right, Enchantment enchantment, int vanilla) {
        if (!hasAuthorization(left) && !hasAuthorization(right)) return vanilla;
        return Math.max(vanilla, allowed(left, right, enchantment));
    }

    public static void preserveAnvilLevels(ItemStack left, ItemStack right, ItemStack output, Map<Enchantment, Integer> result) {
        if (!hasAuthorization(left) && !hasAuthorization(right)) return;
        var levels = new CompoundTag();
        for (var entry : result.entrySet()) {
            var enchantment = entry.getKey();
            int level = entry.getValue();
            if (level > enchantment.getMaxLevel() && level <= allowed(left, right, enchantment)) put(levels, enchantment, level);
        }
        save(output, levels);
    }

    private static boolean hasAuthorization(ItemStack stack) {
        return stack.getTagElement(KEY) != null;
    }

    private static int allowed(ItemStack left, ItemStack right, Enchantment enchantment) {
        int retained = authorization(left, enchantment);
        int added = right.is(Items.ENCHANTED_BOOK) && (left.is(Items.ENCHANTED_BOOK) || enchantment.canEnchant(left))
                ? authorization(right, enchantment) : 0;
        return Math.max(retained, added);
    }

    private static int authorization(ItemStack stack, Enchantment enchantment) {
        var stored = stack.getTagElement(KEY);
        var key = BuiltInRegistries.ENCHANTMENT.getKey(enchantment);
        if (stored == null || key == null) return 0;
        int limit = Math.min(enchantment.getMaxLevel() + 3, stored.getInt(key.toString()));
        return Math.min(EnchantmentHelper.getEnchantments(stack).getOrDefault(enchantment, 0), limit);
    }

    private static void put(CompoundTag levels, Enchantment enchantment, int level) {
        var key = BuiltInRegistries.ENCHANTMENT.getKey(enchantment);
        if (key != null) levels.putInt(key.toString(), level);
    }

    private static void save(ItemStack stack, CompoundTag levels) {
        if (!levels.isEmpty()) stack.getOrCreateTag().put(KEY, levels);
        else if (stack.hasTag()) stack.removeTagKey(KEY);
    }
}
