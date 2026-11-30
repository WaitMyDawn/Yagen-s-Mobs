package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlates;

public final class HearthclawCrabs {
    static final Supplier<SoundEvent> CABINET_OPEN = sound("hearthclaw_cabinet.open");
    static final Supplier<SoundEvent> CABINET_CLOSE = sound("hearthclaw_cabinet.close");
    static final Supplier<SoundEvent> CABINET_LATCH_OPEN = sound("hearthclaw_cabinet.latch_open");
    static final Supplier<SoundEvent> CABINET_LATCH_CLOSE = sound("hearthclaw_cabinet.latch_close");

    public static final EntityType<HearthclawCrab> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("hearthclaw_crab"),
            EntityType.Builder.of(HearthclawCrab::new, MobCategory.CREATURE)
                    .sized(.88F, .49F).eyeHeight(.36F).clientTrackingRange(8).updateInterval(2)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("hearthclaw_crab"))));
    public static final Block KITCHEN = block("hearthclaw_kitchen", Blocks.FURNACE, KitchenBlock::new);
    public static final Block CABINET = block("hearthclaw_food_cabinet", Blocks.BAMBOO_PLANKS, FoodCabinetBlock::new);
    static final ResourceKey<PoiType> KITCHEN_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id("hearthclaw_kitchen"));
    static final ResourceKey<PoiType> CABINET_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id("hearthclaw_food_cabinet"));
    private static final Item KITCHEN_ITEM = item("hearthclaw_kitchen", properties -> new BlockItem(KITCHEN, properties.useBlockDescriptionPrefix()));
    private static final Item CABINET_ITEM = item("hearthclaw_food_cabinet", properties -> new BlockItem(CABINET, properties.useBlockDescriptionPrefix()));
    public static final Item EGG = item("hearthclaw_crab_spawn_egg", properties -> new SpawnEggItem(properties.spawnEgg(TYPE)));

    public static final Supplier<BlockEntityType<KitchenEntity>> KITCHEN_ENTITY = blockEntity("hearthclaw_kitchen",
            FabricBlockEntityTypeBuilder.create(KitchenEntity::new, KITCHEN).build());
    public static final Supplier<BlockEntityType<FoodCabinet>> CABINET_ENTITY = blockEntity("hearthclaw_food_cabinet",
            FabricBlockEntityTypeBuilder.create(FoodCabinet::new, CABINET).build());
    public static final Supplier<MenuType<KitchenMenus.Cabinet>> CABINET_MENU =
            menu("hearthclaw_food_cabinet", new ExtendedScreenHandlerType<>(KitchenMenus.Cabinet::new, KitchenMenus.CabinetOpening.CODEC));
    public static final Supplier<MenuType<CraftingMenu>> CRAFT_MENU = menu("hearthclaw_kitchen",
            new ExtendedScreenHandlerType<>(KitchenMenus.CraftPage::fromOpening, KitchenMenus.Opening.CODEC));
    public static final Supplier<MenuType<FurnaceMenu>> FURNACE_MENU = menu("hearthclaw_furnace",
            new ExtendedScreenHandlerType<>(KitchenMenus.FurnacePage::fromOpening, KitchenMenus.Opening.CODEC));
    public static final Supplier<MenuType<ChestMenu>> SUPPLIES_MENU = menu("hearthclaw_serving_supplies",
            new ExtendedScreenHandlerType<>(KitchenMenus.SuppliesPage::fromOpening, KitchenMenus.Opening.CODEC));
    public static final Supplier<MenuType<AbstractContainerMenu>> POT_MENU = menu("hearthclaw_cooking_pot",
            new ExtendedScreenHandlerType<>((id, inventory, opening) ->
                    KitchenPot.clientMenu(id, inventory, opening.context(KitchenMenus.POT)), KitchenMenus.Opening.CODEC));

    public static final Item SHELL_FRAGMENT = item("hearthclaw_shell_fragment", Item::new);

    private HearthclawCrabs() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static Supplier<SoundEvent> sound(String path) {
        var identifier = id(path);
        var sound = Registry.register(BuiltInRegistries.SOUND_EVENT, identifier, SoundEvent.createVariableRangeEvent(identifier));
        return () -> sound;
    }

    private static Block block(String path, Block original, Function<BlockBehaviour.Properties, Block> constructor) {
        var identifier = id(path);
        return Registry.register(BuiltInRegistries.BLOCK, identifier, constructor.apply(
                BlockBehaviour.Properties.ofFullCopy(original).requiresCorrectToolForDrops().noOcclusion()
                        .setId(ResourceKey.create(Registries.BLOCK, identifier))));
    }

    private static Item item(String path, Function<Item.Properties, Item> constructor) {
        var identifier = id(path);
        return Registry.register(BuiltInRegistries.ITEM, identifier,
                constructor.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, identifier))));
    }

    private static <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String path, MenuType<T> type) {
        Registry.register(BuiltInRegistries.MENU, id(path), type);
        return () -> type;
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> Supplier<BlockEntityType<T>> blockEntity(
            String path, BlockEntityType<T> type) {
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(path), type);
        return () -> type;
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, HearthclawCrab.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HearthclawCrab::canSpawn);
        registerPoi(KITCHEN_POI, KITCHEN);
        registerPoi(CABINET_POI, CABINET);
        ServingPlates.register();
        ItemStorage.SIDED.registerForBlockEntity((cabinet, side) -> cabinet.unlockedForCrab() ? InventoryStorage.of(cabinet, side) : null,
                CABINET_ENTITY.get());
        ItemStorage.SIDED.registerForBlockEntity(InventoryStorage::of, KITCHEN_ENTITY.get());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) KitchenRecipes.invalidateAll();
        });
        KitchenPackets.register();
    }

    private static void registerPoi(ResourceKey<PoiType> key, Block block) {
        PointOfInterestHelper.register(key.identifier(), 0, 1, block);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(KITCHEN_ITEM);
        output.accept(CABINET_ITEM);
        output.accept(SHELL_FRAGMENT);
        output.accept(ServingPlates.ITEM);
    }
}
