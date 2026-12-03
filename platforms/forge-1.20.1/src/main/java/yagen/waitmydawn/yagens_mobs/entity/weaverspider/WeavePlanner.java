package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

final class WeavePlanner {
    private final Map<ResourceLocation, Candidate> choices = new LinkedHashMap<>();
    private final RandomSource random;

    private record Candidate(Enchantment enchantment, int points, int level) {}
    record Book(Map<ResourceLocation, Integer> debits, ItemStack result) {}

    WeavePlanner(WeaverSpider spider, int bonus, boolean reserve) {
        random = spider.getRandom();
        var specialty = spider.specialist();
        if (reserve && specialty == null) return;
        var registered = new LinkedHashMap<ResourceLocation, Enchantment>();
        var stock = spider.points();
        for (var key : stock.keySet()) spider.enchantment(key).ifPresent(enchantment -> registered.put(key, enchantment));
        int floor = 0;
        if (reserve) {
            int rival = registered.keySet().stream().filter(key -> !key.equals(specialty))
                    .mapToInt(stock::get).max().orElse(0);
            long minimum = Math.max(32, 2L * rival + 1);
            if (minimum > stock.getOrDefault(specialty, 0)) return;
            floor = (int) minimum;
        }
        for (var entry : registered.entrySet()) {
            var id = entry.getKey();
            var enchantment = entry.getValue();
            int points = stock.get(id);
            int budget = reserve && id.equals(specialty) ? points - floor : points;
            int level = EnchantmentStock.bestLevel(budget, enchantment.getMaxLevel() + bonus);
            if (level > 0) choices.put(id, new Candidate(enchantment, points, level));
        }
    }

    boolean hasChoices() {
        return !choices.isEmpty();
    }

    Book weave(ItemStack source, boolean doubleWeave) {
        ResourceLocation first = draw(null);
        if (first == null) return null;
        var enchantments = new LinkedHashMap<Enchantment, Integer>();
        Map<ResourceLocation, Integer> debits = new LinkedHashMap<>();
        add(first, enchantments, debits);
        if (doubleWeave) {
            var second = draw(first);
            if (second != null) add(second, enchantments, debits);
        }
        var output = new ItemStack(Items.ENCHANTED_BOOK);
        if (source.hasTag()) output.setTag(source.getTag().copy());
        EnchantmentHelper.setEnchantments(enchantments, output);
        BreakthroughLevels.mark(output, enchantments);
        return new Book(debits, output);
    }

    private ResourceLocation draw(ResourceLocation first) {
        var weights = choices.entrySet().stream()
                .filter(entry -> first == null || !entry.getKey().equals(first)
                        && compatible(choices.get(first).enchantment(), entry.getValue().enchantment()))
                .map(entry -> Map.entry(entry.getKey(), entry.getValue().points())).toList();
        return EnchantmentStock.draw(random, weights);
    }

    private void add(ResourceLocation id, Map<Enchantment, Integer> enchantments, Map<ResourceLocation, Integer> debits) {
        var candidate = choices.get(id);
        enchantments.put(candidate.enchantment(), candidate.level());
        debits.put(id, EnchantmentStock.cost(candidate.level()));
    }

    private static boolean compatible(Enchantment first, Enchantment second) {
        return first.isCompatibleWith(second) && BuiltInRegistries.ITEM.stream().anyMatch(item -> {
            var stack = item.getDefaultInstance();
            return first.canEnchant(stack) && second.canEnchant(stack);
        });
    }
}
