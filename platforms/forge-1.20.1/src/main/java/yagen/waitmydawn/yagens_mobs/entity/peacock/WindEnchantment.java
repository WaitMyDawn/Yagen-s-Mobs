package yagen.waitmydawn.yagens_mobs.entity.peacock;

import net.minecraft.util.random.Weight;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

public final class WindEnchantment extends Enchantment {
    private static final EnchantmentCategory FAN = EnchantmentCategory.create(
            "yagens_mobs_feather_fan", item -> item instanceof FeatherFan);
    private final int maxLevel;
    private final int minCost;
    private final int minStep;
    private final int maxCost;
    private final int maxStep;
    private final Weight selectionWeight;

    WindEnchantment(Rarity rarity, int weight, int maxLevel, int minCost, int minStep, int maxCost, int maxStep) {
        super(rarity, FAN, new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
        this.selectionWeight = Weight.of(weight);
        this.maxLevel = maxLevel;
        this.minCost = minCost;
        this.minStep = minStep;
        this.maxCost = maxCost;
        this.maxStep = maxStep;
    }

    public boolean hasCustomSelectionWeight() {
        return selectionWeight.asInt() != getRarity().getWeight();
    }

    public EnchantmentInstance weightedOffer(int level) {
        return new EnchantmentInstance(this, level) {
            @Override
            public Weight getWeight() {
                return selectionWeight;
            }
        };
    }

    @Override
    public int getMaxLevel() {
        return maxLevel;
    }

    @Override
    public int getMinCost(int level) {
        return minCost + (level - 1) * minStep;
    }

    @Override
    public int getMaxCost(int level) {
        return maxCost + (level - 1) * maxStep;
    }
}
