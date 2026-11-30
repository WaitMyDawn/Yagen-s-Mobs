package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlates;

public final class HearthclawCrabs {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ModIdentity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ModIdentity.ID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(ForgeRegistries.POI_TYPES, ModIdentity.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ModIdentity.ID);

    static final RegistryObject<SoundEvent> CABINET_OPEN = sound("hearthclaw_cabinet.open");
    static final RegistryObject<SoundEvent> CABINET_CLOSE = sound("hearthclaw_cabinet.close");
    static final RegistryObject<SoundEvent> CABINET_LATCH_OPEN = sound("hearthclaw_cabinet.latch_open");
    static final RegistryObject<SoundEvent> CABINET_LATCH_CLOSE = sound("hearthclaw_cabinet.latch_close");

    public static final RegistryObject<EntityType<HearthclawCrab>> TYPE =
            ENTITIES.register("hearthclaw_crab", () -> EntityType.Builder.of(HearthclawCrab::new, MobCategory.CREATURE)
                    .sized(.88F, .49F).clientTrackingRange(8).updateInterval(2).build(id("hearthclaw_crab").toString()));
    public static final RegistryObject<KitchenBlock> KITCHEN =
            BLOCKS.register("hearthclaw_kitchen", () -> new KitchenBlock(BlockBehaviour.Properties.copy(Blocks.FURNACE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<FoodCabinetBlock> CABINET =
            BLOCKS.register("hearthclaw_food_cabinet", () -> new FoodCabinetBlock(BlockBehaviour.Properties.copy(Blocks.BAMBOO_PLANKS)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<BlockEntityType<KitchenEntity>> KITCHEN_ENTITY =
            BLOCK_ENTITIES.register("hearthclaw_kitchen", () -> BlockEntityType.Builder.of(KitchenEntity::new, KITCHEN.get()).build(null));
    public static final RegistryObject<BlockEntityType<FoodCabinet>> CABINET_ENTITY =
            BLOCK_ENTITIES.register("hearthclaw_food_cabinet", () -> BlockEntityType.Builder.of(FoodCabinet::new, CABINET.get()).build(null));
    public static final RegistryObject<PoiType> KITCHEN_POI =
            POIS.register("hearthclaw_kitchen", () -> poi(KITCHEN.get()));
    public static final RegistryObject<PoiType> CABINET_POI =
            POIS.register("hearthclaw_food_cabinet", () -> poi(CABINET.get()));
    public static final RegistryObject<MenuType<KitchenMenus.Cabinet>> CABINET_MENU =
            MENUS.register("hearthclaw_food_cabinet", () -> new MenuType<>(KitchenMenus.Cabinet::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<CraftingMenu>> CRAFT_MENU =
            MENUS.register("hearthclaw_kitchen", () -> IForgeMenuType.create(KitchenMenus.CraftPage::fromBuffer));
    public static final RegistryObject<MenuType<FurnaceMenu>> FURNACE_MENU =
            MENUS.register("hearthclaw_furnace", () -> IForgeMenuType.create(KitchenMenus.FurnacePage::fromBuffer));
    public static final RegistryObject<MenuType<ChestMenu>> SUPPLIES_MENU =
            MENUS.register("hearthclaw_serving_supplies", () -> IForgeMenuType.create(KitchenMenus.SuppliesPage::fromBuffer));
    public static final RegistryObject<MenuType<AbstractContainerMenu>> POT_MENU =
            MENUS.register("hearthclaw_cooking_pot", () -> IForgeMenuType.create((id, inventory, buffer) ->
                    KitchenPot.clientMenu(id, inventory, KitchenMenus.Context.fromBuffer(KitchenMenus.POT, buffer))));

    public static final RegistryObject<ForgeSpawnEggItem> EGG = ITEMS.register("hearthclaw_crab_spawn_egg",
            () -> new ForgeSpawnEggItem(TYPE, 0x515834, 0xb76441, new Item.Properties()));
    private static final RegistryObject<BlockItem> KITCHEN_ITEM = ITEMS.register("hearthclaw_kitchen", () -> new BlockItem(KITCHEN.get(), new Item.Properties()));
    private static final RegistryObject<BlockItem> CABINET_ITEM = ITEMS.register("hearthclaw_food_cabinet", () -> new BlockItem(CABINET.get(), new Item.Properties()));

    public static final RegistryObject<Item> SHELL_FRAGMENT = ITEMS.register("hearthclaw_shell_fragment", () -> new Item(new Item.Properties()));

    private HearthclawCrabs() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ModIdentity.ID, path);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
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
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), HearthclawCrab.attributes().build()));
        bus.addListener((SpawnPlacementRegisterEvent event) -> event.register(TYPE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HearthclawCrab::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
        KitchenPackets.register();
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> KitchenRecipes.invalidateAll());
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(KITCHEN_ITEM.get());
        output.accept(CABINET_ITEM.get());
        output.accept(SHELL_FRAGMENT.get());
        output.accept(ServingPlates.ITEM.get());
    }
}

