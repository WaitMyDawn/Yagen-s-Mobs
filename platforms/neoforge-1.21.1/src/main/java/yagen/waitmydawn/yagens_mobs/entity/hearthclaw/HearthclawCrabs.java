package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlates;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class HearthclawCrabs {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModIdentity.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ModIdentity.ID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, ModIdentity.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ModIdentity.ID);

    static final DeferredHolder<SoundEvent, SoundEvent> CABINET_OPEN = sound("hearthclaw_cabinet.open");
    static final DeferredHolder<SoundEvent, SoundEvent> CABINET_CLOSE = sound("hearthclaw_cabinet.close");
    static final DeferredHolder<SoundEvent, SoundEvent> CABINET_LATCH_OPEN = sound("hearthclaw_cabinet.latch_open");
    static final DeferredHolder<SoundEvent, SoundEvent> CABINET_LATCH_CLOSE = sound("hearthclaw_cabinet.latch_close");

    public static final DeferredHolder<EntityType<?>, EntityType<HearthclawCrab>> TYPE =
            ENTITIES.register("hearthclaw_crab", key -> EntityType.Builder.of(HearthclawCrab::new, MobCategory.CREATURE)
                    .sized(.88F, .49F).eyeHeight(.36F).clientTrackingRange(8).updateInterval(2).build(key.toString()));
    public static final DeferredBlock<KitchenBlock> KITCHEN =
            BLOCKS.register("hearthclaw_kitchen", () -> new KitchenBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredBlock<FoodCabinetBlock> CABINET =
            BLOCKS.register("hearthclaw_food_cabinet", () -> new FoodCabinetBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_PLANKS)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KitchenEntity>> KITCHEN_ENTITY =
            BLOCK_ENTITIES.register("hearthclaw_kitchen", () -> BlockEntityType.Builder.of(KitchenEntity::new, KITCHEN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FoodCabinet>> CABINET_ENTITY =
            BLOCK_ENTITIES.register("hearthclaw_food_cabinet", () -> BlockEntityType.Builder.of(FoodCabinet::new, CABINET.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> KITCHEN_POI =
            POIS.register("hearthclaw_kitchen", () -> poi(KITCHEN.get()));
    public static final DeferredHolder<PoiType, PoiType> CABINET_POI =
            POIS.register("hearthclaw_food_cabinet", () -> poi(CABINET.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<KitchenMenus.Cabinet>> CABINET_MENU =
            MENUS.register("hearthclaw_food_cabinet", () -> new MenuType<>(KitchenMenus.Cabinet::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<CraftingMenu>> CRAFT_MENU =
            MENUS.register("hearthclaw_kitchen", () -> IMenuTypeExtension.create(KitchenMenus.CraftPage::fromBuffer));
    public static final DeferredHolder<MenuType<?>, MenuType<FurnaceMenu>> FURNACE_MENU =
            MENUS.register("hearthclaw_furnace", () -> IMenuTypeExtension.create(KitchenMenus.FurnacePage::fromBuffer));
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> SUPPLIES_MENU =
            MENUS.register("hearthclaw_serving_supplies", () -> IMenuTypeExtension.create(KitchenMenus.SuppliesPage::fromBuffer));
    public static final DeferredHolder<MenuType<?>, MenuType<AbstractContainerMenu>> POT_MENU =
            MENUS.register("hearthclaw_cooking_pot", () -> IMenuTypeExtension.create((id, inventory, buffer) ->
                    KitchenPot.clientMenu(id, inventory, KitchenMenus.Context.fromBuffer(KitchenMenus.POT, buffer))));

    private static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("hearthclaw_crab_spawn_egg",
            () -> new DeferredSpawnEggItem(TYPE, 0x515834, 0xb76441, new Item.Properties()));
    private static final DeferredItem<?> KITCHEN_ITEM = ITEMS.registerSimpleBlockItem(KITCHEN);
    private static final DeferredItem<?> CABINET_ITEM = ITEMS.registerSimpleBlockItem(CABINET);

    public static final DeferredItem<Item> SHELL_FRAGMENT = ITEMS.registerSimpleItem("hearthclaw_shell_fragment");

    private HearthclawCrabs() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private static PoiType poi(Block block) {
        // The kitchen block entity owns the claim; POIs only index positions.
        return new PoiType(Set.copyOf(block.getStateDefinition().getPossibleStates()), 0, 1);
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        POIS.register(bus);
        MENUS.register(bus);
        SOUNDS.register(bus);
        ServingPlates.register(bus);
        KitchenStock.setDishOutput((level, kitchen, servedFrom, dish) -> {
            var delivery = ServingPlates.prepareDelivery(level, kitchen, servedFrom, dish);
            return new KitchenStock.DishDelivery(delivery.remainder(), delivery.publish());
        });
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), HearthclawCrab.attributes().build()));
        bus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(TYPE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HearthclawCrab::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener(HearthclawCrabs::creative);
        bus.addListener(HearthclawCrabs::capabilities);
        bus.addListener(KitchenPackets::register);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> KitchenRecipes.invalidateAll());
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(ModItems.YAGENS_MOBS.getKey())) return;
        var visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
        var firstEgg = ModItems.DESERT_SKATE_SPAWN_EGG.toStack();
        event.insertBefore(firstEgg, KITCHEN_ITEM.toStack(), visibility);
        event.insertBefore(firstEgg, CABINET_ITEM.toStack(), visibility);
        event.insertBefore(firstEgg, SHELL_FRAGMENT.toStack(), visibility);
        event.insertBefore(firstEgg, ServingPlates.ITEM.toStack(), visibility);
        event.accept(EGG.get());
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CABINET_ENTITY.get(), (cabinet, side) ->
                cabinet.unlockedForCrab() ? new InvWrapper(cabinet) : null);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, KITCHEN_ENTITY.get(), (kitchen, side) ->
                side == null ? new InvWrapper(kitchen) : new SidedInvWrapper(kitchen, side));
    }
}
