package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.Arrays;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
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
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;

public final class CoralFishes {
    private static final String NURSERY_ID = "coral_nursery_bed";
    private static final FoodProperties RAW_FOOD = new FoodProperties.Builder().nutrition(4).saturationModifier(.375F).build();
    private static final FoodProperties COOKED_FOOD = new FoodProperties.Builder().nutrition(8).saturationModifier(.375F).build();

    public static final EntityType<CoralFish> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("coral_fish"),
            EntityType.Builder.of(CoralFish::new, MobCategory.WATER_AMBIENT)
                    .sized(.53F, .51F).eyeHeight(.28F).clientTrackingRange(6).updateInterval(2)
                    .noLootTable().build(ResourceKey.create(Registries.ENTITY_TYPE, id("coral_fish"))));
    public static final SpawnEggItem EGG = item("coral_fish_spawn_egg",
            properties -> new SpawnEggItem(properties.spawnEgg(TYPE)));

    private static final CoralNurseryBlock NURSERY = Registry.register(BuiltInRegistries.BLOCK, id(NURSERY_ID),
            new CoralNurseryBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(NURSERY_ID))).strength(1.5F, 6F)
                    .sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops()));
    static final BlockEntityType<CoralNursery> NURSERY_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id(NURSERY_ID), FabricBlockEntityTypeBuilder.create(CoralNursery::new, NURSERY).build());
    private static final Item NURSERY_ITEM = item(NURSERY_ID,
            properties -> new BlockItem(NURSERY, properties.useBlockDescriptionPrefix()));

    private static final Items[] FISH_ITEMS = Arrays.stream(CoralFishVariant.values()).map(variant -> {
        String path = variant.id() + "_coral_fish";
        return new Items(
                item("raw_" + path, properties -> new Item(properties.food(RAW_FOOD))),
                item("cooked_" + path, properties -> new Item(properties.food(COOKED_FOOD))),
                item(path + "_oil", properties -> new CoralOilItem(variant, properties)));
    }).toArray(Items[]::new);

    private CoralFishes() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static <T extends Item> T item(String name, Function<Item.Properties, T> factory) {
        var id = id(name);
        return Registry.register(BuiltInRegistries.ITEM, id,
                factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
    }

    public static void register() {
        CoralCuisine.register();
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            for (var items : FISH_ITEMS) builder.addMix(Potions.AWKWARD, items.oil(), Potions.NIGHT_VISION);
        });
        FieldNotes.registerForms("coral_fish", CoralFish.class,
                Arrays.stream(CoralFishVariant.values()).map(CoralFishVariant::id).toList(), fish -> fish.variant().id());
        FabricDefaultAttributeRegistry.register(TYPE, CoralFish.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CoralFish::canSpawn);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(NURSERY_ITEM);
        for (var items : FISH_ITEMS) {
            output.accept(items.raw());
            output.accept(items.cooked());
            output.accept(items.oil());
        }
        CoralCuisine.addCreativeItems(output);
    }

    private record Items(Item raw, Item cooked, CoralOilItem oil) {}
}
