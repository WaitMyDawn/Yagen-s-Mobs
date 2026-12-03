package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public enum WeaverPattern {
    ORDINARY("ordinary"), ARMOR("armor"), TOOL("tool"), SWORD("sword"),
    ARCHERY("archery"), TRIDENT("trident"), TREASURE("treasure"), CURSE("curse"),
    FAN("fan"), FISHING("fishing"), UNKNOWN("unknown");

    private static final WeaverPattern[] GEAR_ORDER = {FAN, ARMOR, TOOL, SWORD, ARCHERY, TRIDENT, FISHING};
    private final String id;
    private final TagKey<Enchantment> tag;

    WeaverPattern(String id) {
        this.id = id;
        tag = TagKey.create(Registries.ENCHANTMENT, WeaverSpiders.id("weaver_spider/" + id));
    }

    public String id() {
        return id;
    }

    public static WeaverPattern byId(int index) {
        var values = values();
        return index >= 0 && index < values.length ? values[index] : ORDINARY;
    }

    static WeaverPattern classify(Enchantment enchantment) {
        if (enchantment.isCurse()) return CURSE;
        if (enchantment.isTreasureOnly()) return TREASURE;
        var registry = net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT;
        var holder = registry.getHolder(ResourceKey.create(Registries.ENCHANTMENT, registry.getKey(enchantment)));
        for (var pattern : GEAR_ORDER) {
            if (holder.isPresent() && holder.orElseThrow().is(pattern.tag)) return pattern;
        }
        return UNKNOWN;
    }
}
