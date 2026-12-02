package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;
import yagen.waitmydawn.yagens_mobs.registries.PotionMix;

public final class CoralFishes {
    private static final String NURSERY_ID = "coral_nursery_bed";
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ModIdentity.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ModIdentity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);
    private static final Map<CoralFishVariant, RegistryObject<Item>> RAW_MEAT = new EnumMap<>(CoralFishVariant.class);
    private static final Map<CoralFishVariant, RegistryObject<Item>> COOKED_MEAT = new EnumMap<>(CoralFishVariant.class);
    private static final Map<CoralFishVariant, RegistryObject<CoralOilItem>> OIL = new EnumMap<>(CoralFishVariant.class);
    private static final FoodProperties RAW_FOOD = new FoodProperties.Builder().nutrition(4).saturationMod(.375F).build();
    private static final FoodProperties COOKED_FOOD = new FoodProperties.Builder().nutrition(8).saturationMod(.375F).build();

    public static final RegistryObject<EntityType<CoralFish>> TYPE =
            ENTITIES.register("coral_fish", () -> EntityType.Builder.of(CoralFish::new, MobCategory.WATER_AMBIENT)
                    .sized(.53F, .51F).clientTrackingRange(6).updateInterval(2).build(id("coral_fish").toString()));
    public static final RegistryObject<ForgeSpawnEggItem> EGG = ITEMS.register("coral_fish_spawn_egg",
            () -> new ForgeSpawnEggItem(TYPE, 0x365678, 0x6ed1c8, new Item.Properties()));

    private static final RegistryObject<CoralNurseryBlock> NURSERY = BLOCKS.register(NURSERY_ID,
            () -> new CoralNurseryBlock(BlockBehaviour.Properties.of().strength(1.5F, 6F)
                    .sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops()));
    private static final RegistryObject<Item> NURSERY_ITEM = ITEMS.register(NURSERY_ID,
            () -> new BlockItem(NURSERY.get(), new Item.Properties()));
    static final RegistryObject<BlockEntityType<CoralNursery>> NURSERY_ENTITY = BLOCK_ENTITIES.register(NURSERY_ID,
            () -> BlockEntityType.Builder.of(CoralNursery::new, NURSERY.get()).build(null));

    static {
        for (var variant : CoralFishVariant.values()) {
            String path = variant.id() + "_coral_fish";
            RAW_MEAT.put(variant, ITEMS.register("raw_" + path, () -> new Item(new Item.Properties().food(RAW_FOOD))));
            COOKED_MEAT.put(variant, ITEMS.register("cooked_" + path, () -> new Item(new Item.Properties().food(COOKED_FOOD))));
            OIL.put(variant, ITEMS.register(path + "_oil", () -> new CoralOilItem(variant, new Item.Properties())));
        }
    }

    private CoralFishes() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ModIdentity.ID, path);
    }

    public static void register(IEventBus modBus) {
        FieldNotes.registerForms("coral_fish", CoralFish.class,
                Arrays.stream(CoralFishVariant.values()).map(CoralFishVariant::id).toList(), fish -> fish.variant().id());
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> OIL.values().forEach(oil ->
                BrewingRecipeRegistry.addRecipe(new PotionMix(Potions.AWKWARD, oil.get(), Potions.NIGHT_VISION)))));
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), CoralFish.attributes().build()));
        modBus.addListener((SpawnPlacementRegisterEvent event) -> event.register(TYPE.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CoralFish::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
    }

    static @Nullable AgeableMob acceptOffspring(Animal parent, Animal mate, @Nullable AgeableMob child) {
        var event = new BabyEntitySpawnEvent(parent, mate, child);
        return MinecraftForge.EVENT_BUS.post(event) ? null : event.getChild();
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(NURSERY_ITEM.get());
        for (var variant : CoralFishVariant.values()) {
            output.accept(RAW_MEAT.get(variant).get());
            output.accept(COOKED_MEAT.get(variant).get());
            output.accept(OIL.get(variant).get());
        }
    }
}
