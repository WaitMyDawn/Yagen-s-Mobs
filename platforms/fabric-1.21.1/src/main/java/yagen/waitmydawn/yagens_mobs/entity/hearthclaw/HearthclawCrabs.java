package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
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

    private static final EntityType<HearthclawCrab> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            id("hearthclaw_crab"), EntityType.Builder.of(HearthclawCrab::new, MobCategory.CREATURE)
                    .sized(.88F, .49F).eyeHeight(.36F).clientTrackingRange(8).updateInterval(2).build(id("hearthclaw_crab").toString()));
    public static final Supplier<EntityType<HearthclawCrab>> TYPE = () -> ENTITY;
    public static final Supplier<KitchenBlock> KITCHEN = registered(BuiltInRegistries.BLOCK, "hearthclaw_kitchen",
            new KitchenBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).requiresCorrectToolForDrops().noOcclusion()));
    public static final Supplier<FoodCabinetBlock> CABINET = registered(BuiltInRegistries.BLOCK, "hearthclaw_food_cabinet",
            new FoodCabinetBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_PLANKS).requiresCorrectToolForDrops().noOcclusion()));
    public static final Supplier<BlockEntityType<KitchenEntity>> KITCHEN_ENTITY = registered(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            "hearthclaw_kitchen", FabricBlockEntityTypeBuilder.create(KitchenEntity::new, KITCHEN.get()).build());
    public static final Supplier<BlockEntityType<FoodCabinet>> CABINET_ENTITY = registered(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            "hearthclaw_food_cabinet", FabricBlockEntityTypeBuilder.create(FoodCabinet::new, CABINET.get()).build());

    record PoiKey(ResourceKey<PoiType> getKey) {}
    static final PoiKey KITCHEN_POI = new PoiKey(ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id("hearthclaw_kitchen")));
    static final PoiKey CABINET_POI = new PoiKey(ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id("hearthclaw_food_cabinet")));

    public static final Supplier<MenuType<KitchenMenus.Cabinet>> CABINET_MENU = registered(BuiltInRegistries.MENU,
            "hearthclaw_food_cabinet", new MenuType<>(KitchenMenus.Cabinet::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<CraftingMenu>> CRAFT_MENU = registered(BuiltInRegistries.MENU, "hearthclaw_kitchen",
            new ExtendedScreenHandlerType<>(KitchenMenus.CraftPage::fromOpening, KitchenMenus.Opening.CODEC));
    public static final Supplier<MenuType<FurnaceMenu>> FURNACE_MENU = registered(BuiltInRegistries.MENU, "hearthclaw_furnace",
            new ExtendedScreenHandlerType<>(KitchenMenus.FurnacePage::fromOpening, KitchenMenus.Opening.CODEC));
    public static final Supplier<MenuType<ChestMenu>> SUPPLIES_MENU = registered(BuiltInRegistries.MENU, "hearthclaw_serving_supplies",
            new ExtendedScreenHandlerType<>(KitchenMenus.SuppliesPage::fromOpening, KitchenMenus.Opening.CODEC));
    public static final Supplier<MenuType<AbstractContainerMenu>> POT_MENU = registered(BuiltInRegistries.MENU, "hearthclaw_cooking_pot",
            new ExtendedScreenHandlerType<>((id, inventory, opening) ->
                    KitchenPot.clientMenu(id, inventory, opening.context(KitchenMenus.POT)), KitchenMenus.Opening.CODEC));

    public static final Supplier<SpawnEggItem> EGG = registered(BuiltInRegistries.ITEM, "hearthclaw_crab_spawn_egg",
            new SpawnEggItem(ENTITY, 0x515834, 0xb76441, new Item.Properties()));
    public static final Supplier<BlockItem> KITCHEN_ITEM = registered(BuiltInRegistries.ITEM, "hearthclaw_kitchen",
            new BlockItem(KITCHEN.get(), new Item.Properties()));
    public static final Supplier<BlockItem> CABINET_ITEM = registered(BuiltInRegistries.ITEM, "hearthclaw_food_cabinet",
            new BlockItem(CABINET.get(), new Item.Properties()));

    public static final Supplier<Item> SHELL_FRAGMENT = registered(BuiltInRegistries.ITEM, "hearthclaw_shell_fragment", new Item(new Item.Properties()));

    private HearthclawCrabs() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static <R, T extends R> Supplier<T> registered(Registry<R> registry, String name, T value) {
        Registry.register(registry, id(name), value);
        return () -> value;
    }

    private static Supplier<SoundEvent> sound(String name) {
        return registered(BuiltInRegistries.SOUND_EVENT, name, SoundEvent.createVariableRangeEvent(id(name)));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(ENTITY, HearthclawCrab.attributes());
        SpawnPlacements.register(ENTITY, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HearthclawCrab::canSpawn);
        // The block entity owns the kitchen claim. POIs index position and block state.
        PointOfInterestHelper.register(KITCHEN_POI.getKey().location(), 0, 1, KITCHEN.get());
        PointOfInterestHelper.register(CABINET_POI.getKey().location(), 0, 1, CABINET.get());
        ServingPlates.register();
        KitchenStock.setDishOutput((level, kitchen, servedFrom, dish) -> {
            var delivery = ServingPlates.prepareDelivery(level, kitchen, servedFrom, dish);
            return new KitchenStock.DishDelivery(delivery.remainder(), delivery.publish());
        });
        ItemStorage.SIDED.registerForBlockEntity((cabinet, side) ->
                cabinet.unlockedForCrab() ? InventoryStorage.of(cabinet, null) : Storage.empty(), CABINET_ENTITY.get());
        ItemStorage.SIDED.registerForBlockEntity(InventoryStorage::of, KITCHEN_ENTITY.get());
        KitchenPackets.register();
        CommonLifecycleEvents.TAGS_LOADED.register((registries, fromNetwork) -> KitchenRecipes.invalidateAll());
    }
}
