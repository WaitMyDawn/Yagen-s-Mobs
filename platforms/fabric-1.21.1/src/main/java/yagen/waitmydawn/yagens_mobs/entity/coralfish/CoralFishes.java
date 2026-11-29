package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;

public final class CoralFishes {
    private static final List<Item> ITEMS = new ArrayList<>();
    private static final FoodProperties RAW_FOOD = new FoodProperties.Builder().nutrition(4).saturationModifier(.375F).build();
    private static final FoodProperties COOKED_FOOD = new FoodProperties.Builder().nutrition(8).saturationModifier(.375F).build();

    public static final EntityType<CoralFish> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("coral_fish"),
            EntityType.Builder.of(CoralFish::new, MobCategory.WATER_AMBIENT).sized(.53F, .51F).eyeHeight(.28F)
                    .clientTrackingRange(6).updateInterval(2).build(id("coral_fish").toString()));
    public static final SpawnEggItem EGG = Registry.register(BuiltInRegistries.ITEM, id("coral_fish_spawn_egg"),
            new SpawnEggItem(TYPE, 0x365678, 0x6ed1c8, new Item.Properties()));

    static {
        for (var variant : CoralFishVariant.values()) {
            String path = variant.id() + "_coral_fish";
            ITEMS.add(Registry.register(BuiltInRegistries.ITEM, id("raw_" + path),
                    new Item(new Item.Properties().food(RAW_FOOD))));
            ITEMS.add(Registry.register(BuiltInRegistries.ITEM, id("cooked_" + path),
                    new Item(new Item.Properties().food(COOKED_FOOD))));
            ITEMS.add(Registry.register(BuiltInRegistries.ITEM, id(path + "_oil"),
                    new CoralOilItem(variant, new Item.Properties())));
        }
    }

    private CoralFishes() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, CoralFish.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CoralFish::canSpawn);
        FieldNotes.registerForms("coral_fish", CoralFish.class,
                Arrays.stream(CoralFishVariant.values()).map(CoralFishVariant::id).toList(), fish -> fish.variant().id());
    }

    static @Nullable AgeableMob acceptOffspring(Animal parent, Animal mate, @Nullable AgeableMob child) {
        return child;
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        ITEMS.forEach(output::accept);
    }
}
