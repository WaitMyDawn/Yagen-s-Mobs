package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class CoralFishes {
    public static final EntityType<CoralFish> TYPE =
            Registry.register(BuiltInRegistries.ENTITY_TYPE, id("coral_fish"),
                    EntityType.Builder.of(CoralFish::new, MobCategory.WATER_AMBIENT)
                            .sized(.53F, .51F).eyeHeight(.28F).clientTrackingRange(6).updateInterval(2)
                            .noLootTable().build(ResourceKey.create(Registries.ENTITY_TYPE, id("coral_fish"))));

    private CoralFishes() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, CoralFish.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CoralFish::canSpawn);

        var rawFood = new FoodProperties.Builder().nutrition(4).saturationModifier(.375F).build();
        var cookedFood = new FoodProperties.Builder().nutrition(8).saturationModifier(.375F).build();
        for (var variant : CoralFishVariant.values()) {
            String path = variant.id() + "_coral_fish";
            ModItems.item("raw_" + path, properties -> new Item(properties.food(rawFood)));
            ModItems.item("cooked_" + path, properties -> new Item(properties.food(cookedFood)));
            ModItems.item(path + "_oil", properties -> new CoralOilItem(variant, properties));
        }
        ModItems.item("coral_fish_spawn_egg", properties -> new SpawnEggItem(properties.spawnEgg(TYPE)));
    }
}
