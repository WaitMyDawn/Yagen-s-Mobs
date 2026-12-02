package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.EnumMap;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class CoralFishes {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModIdentity.ID);
    private static final Map<CoralFishVariant, DeferredItem<Item>> RAW_MEAT = new EnumMap<>(CoralFishVariant.class);
    private static final Map<CoralFishVariant, DeferredItem<Item>> COOKED_MEAT = new EnumMap<>(CoralFishVariant.class);
    private static final Map<CoralFishVariant, DeferredItem<CoralOilItem>> OIL = new EnumMap<>(CoralFishVariant.class);
    private static final FoodProperties RAW_FOOD = new FoodProperties.Builder().nutrition(4).saturationModifier(.375F).build();
    private static final FoodProperties COOKED_FOOD = new FoodProperties.Builder().nutrition(8).saturationModifier(.375F).build();

    public static final DeferredHolder<EntityType<?>, EntityType<CoralFish>> TYPE =
            ENTITIES.register("coral_fish", key -> EntityType.Builder.of(CoralFish::new, MobCategory.WATER_AMBIENT)
                    .sized(.53F, .51F).eyeHeight(.28F).clientTrackingRange(6).updateInterval(2).build(key.toString()));

    public static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("coral_fish_spawn_egg",
            () -> new DeferredSpawnEggItem(TYPE, 0x365678, 0x6ed1c8, new Item.Properties()));
    public static final DeferredBlock<CoralNurseryBlock> NURSERY = BLOCKS.register("coral_nursery_bed",
            () -> new CoralNurseryBlock(BlockBehaviour.Properties.of().strength(1.5F, 6F)
                    .sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops()));
    private static final DeferredItem<?> NURSERY_ITEM = ITEMS.registerSimpleBlockItem(NURSERY);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoralNursery>> NURSERY_ENTITY =
            BLOCK_ENTITIES.register("coral_nursery_bed",
                    () -> BlockEntityType.Builder.of(CoralNursery::new, NURSERY.get()).build(null));

    static {
        for (var variant : CoralFishVariant.values()) {
            String path = variant.id() + "_coral_fish";
            RAW_MEAT.put(variant, ITEMS.registerSimpleItem("raw_" + path, new Item.Properties().food(RAW_FOOD)));
            COOKED_MEAT.put(variant, ITEMS.registerSimpleItem("cooked_" + path, new Item.Properties().food(COOKED_FOOD)));
            OIL.put(variant, ITEMS.register(path + "_oil", () -> new CoralOilItem(variant, new Item.Properties())));
        }
    }

    private CoralFishes() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    public static void register(IEventBus modBus) {
        FieldNotes.registerForms("coral_fish", CoralFish.class,
                Arrays.stream(CoralFishVariant.values()).map(CoralFishVariant::id).toList(), fish -> fish.variant().id());
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(CoralFishes::attributes);
        modBus.addListener(CoralFishes::placement);
        modBus.addListener(CoralFishes::creative);
        NeoForge.EVENT_BUS.addListener(CoralFishes::brewing);
    }

    private static void brewing(RegisterBrewingRecipesEvent event) {
        OIL.values().forEach(oil -> event.getBuilder().addMix(Potions.AWKWARD, oil.get(), Potions.NIGHT_VISION));
    }

    static @Nullable AgeableMob acceptOffspring(Animal parent, Animal mate, @Nullable AgeableMob child) {
        var event = NeoForge.EVENT_BUS.post(new BabyEntitySpawnEvent(parent, mate, child));
        return event.isCanceled() ? null : event.getChild();
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TYPE.get(), CoralFish.attributes().build());
    }

    private static void placement(RegisterSpawnPlacementsEvent event) {
        event.register(TYPE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CoralFish::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(ModItems.YAGENS_MOBS.getKey())) return;
        var firstEgg = ModItems.DESERT_SKATE_SPAWN_EGG.toStack();
        var visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
        for (var variant : CoralFishVariant.values()) {
            event.insertBefore(firstEgg, RAW_MEAT.get(variant).toStack(), visibility);
            event.insertBefore(firstEgg, COOKED_MEAT.get(variant).toStack(), visibility);
            event.insertBefore(firstEgg, OIL.get(variant).toStack(), visibility);
        }
        event.insertBefore(firstEgg, NURSERY_ITEM.toStack(), visibility);
        event.accept(EGG.get());
    }
}
