package yagen.waitmydawn.yagens_mobs.registries;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class CreativeTabOrder {
    // Keep each creature's items together in the rank table so both tab partitions follow introduction order.
    private static final List<String> CREATURE_ITEMS = List.of(
            "field_guide",
            "desert_skate_spawn_egg", "raw_desert_skate", "cooked_desert_skate",
            "condroc_spawn_egg", "condroc_flight_feather", "long_feather_arrow", "vulture_post", "cargo_tongs", "mail_bag",
            "rock_hanger_spawn_egg", "rock_silk", "rock_silk_spool", "silk_launcher",
            "bubble_salamander_spawn_egg", "bubble_salamander_bucket",
            "green_air_bladder", "white_air_bladder", "pink_air_bladder", "yellow_air_bladder", "black_air_bladder",
            "brown_air_bladder", "red_air_bladder", "blue_air_bladder", "rainbow_air_bladder",
            "velocipod_spawn_egg", "velocipod_wing_case", "velocipod_whistle",
            "lumen_butterfly_spawn_egg",
            "salvage_ray_spawn_egg", "salvage_nest_box", "salvage_ray_molt",
            "snowcache_weasel_spawn_egg", "snowcache_fur", "recipe_blueprint",
            "kavat_spawn_egg", "kavat_incubator", "kavat_extractor", "kavat_genetic_code", "kavat_imprint",
            "collector_spawn_egg",
            "slumber_snail_spawn_egg", "slumber_spore_bottle", "slumber_snail_shell", "inactive_slumber_snail_shell", "cooked_slumber_snail_shell",
            "coral_fish_spawn_egg", "coral_fish_bucket",
            "raw_tube_coral_fish", "cooked_tube_coral_fish", "tube_coral_fish_oil",
            "raw_brain_coral_fish", "cooked_brain_coral_fish", "brain_coral_fish_oil",
            "raw_bubble_coral_fish", "cooked_bubble_coral_fish", "bubble_coral_fish_oil",
            "raw_fire_coral_fish", "cooked_fire_coral_fish", "fire_coral_fish_oil",
            "raw_horn_coral_fish", "cooked_horn_coral_fish", "horn_coral_fish_oil", "coral_nursery_bed",
            "coral_fish_roll", "tidal_fish_soup", "surf_and_sand_skewer", "coral_fish_sandwich", "desert_skate_tomato_rice",
            "hearthclaw_crab_spawn_egg", "hearthclaw_kitchen", "hearthclaw_food_cabinet", "hearthclaw_shell_fragment", "hearthclaw_plate",
            "peacock_spawn_egg", "peacock_feather", "feather_fan",
            "weaver_spider_spawn_egg", "weaver_spider_monocle", "unbinding_thread_bait", "shuffle_thread_bait",
            "breakthrough_thread_bait", "redistribute_thread_bait", "reserve_thread_bait", "double_weave_thread_bait"
    );

    private CreativeTabOrder() {}

    public static @Nullable Comparator<ItemStack> forTab(CreativeModeTab tab, ToIntFunction<ItemStack> windBookRank) {
        var id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
        if (id != null && ModIdentity.ID.equals(id.getNamespace()) && "yagens_mobs".equals(id.getPath())) {
            return Comparator.comparingInt((ItemStack stack) -> stack.getItem() instanceof SpawnEggItem ? 1 : 0)
                    .thenComparingInt(CreativeTabOrder::creatureItemRank);
        }
        if (BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).filter(CreativeModeTabs.INGREDIENTS::equals).isPresent()) {
            return Comparator.comparingInt(stack -> stack.is(Items.ENCHANTED_BOOK) ? windBookRank.applyAsInt(stack) : 0);
        }
        return null;
    }

    private static int creatureItemRank(ItemStack stack) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        int rank = key != null && ModIdentity.ID.equals(key.getNamespace()) ? CREATURE_ITEMS.indexOf(key.getPath()) : -1;
        return rank < 0 ? CREATURE_ITEMS.size() : rank;
    }
}
