package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class WeaverSpiders {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ModIdentity.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, ModIdentity.ID + "_weaver");
    static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("weaver_spider.ambient");
    static final DeferredHolder<SoundEvent, SoundEvent> STEP = sound("weaver_spider.step");
    static final DeferredHolder<SoundEvent, SoundEvent> FEED = sound("weaver_spider.feed");
    public static final DeferredHolder<EntityType<?>, EntityType<WeaverSpider>> TYPE = ENTITIES.register("weaver_spider",
            id -> EntityType.Builder.of(WeaverSpider::new, MobCategory.CREATURE)
                    .sized(1.16F, .77F).eyeHeight(.39F).clientTrackingRange(8).build(id.toString()));
    public static final DeferredItem<Item> MONOCLE = ITEMS.registerSimpleItem("weaver_spider_monocle", new Item.Properties().stacksTo(1));
    static final Map<WeaverBait.Kind, DeferredItem<WeaverBait>> BAITS = registerBaits();
    public static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("weaver_spider_spawn_egg",
            () -> new DeferredSpawnEggItem(TYPE, 0x574639, 0xCBB295, new Item.Properties()));
    static final String EGG_ID = "weaver_spider_egg";
    static final DeferredBlock<WeaverEggBlock> EGG_BLOCK = BLOCKS.registerBlock(EGG_ID, WeaverEggBlock::new,
            BlockBehaviour.Properties.of().instabreak().noCollission().sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WeaverEgg>> EGG_ENTITY = BLOCK_ENTITIES.register(EGG_ID,
            () -> BlockEntityType.Builder.of(WeaverEgg::new, EGG_BLOCK.get()).build(null));
    static final DeferredItem<?> EGG_ITEM = ITEMS.registerSimpleBlockItem(EGG_BLOCK);
    static final DeferredItem<Item> MOLT = ITEMS.registerSimpleItem("weaver_spider_molt");
    static final DeferredItem<Item> ANVIL_PATCH = ITEMS.registerSimpleItem("weaver_anvil_patch");
    static final DeferredItem<WeaverCocoon> COCOON = ITEMS.register("weaver_cocoon",
            () -> new WeaverCocoon(new Item.Properties().stacksTo(1)));
    static final DeferredItem<Item> LIMB = ITEMS.registerSimpleItem("weaver_spider_limb", new Item.Properties().food(
            new FoodProperties.Builder().nutrition(2).saturationModifier(.8F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(WeavingKnowledge.EFFECT, 15 * 20), 1F)
                    .effect(() -> new MobEffectInstance(MobEffects.POISON, 15 * 20, 1), 1F).build()));
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WeaverPatchRecipe>> PATCH_RECIPE =
            RECIPES.register("weaver_clear_repair_cost", WeaverPatchRecipe.Serializer::new);

    private WeaverSpiders() {}

    private static Map<WeaverBait.Kind, DeferredItem<WeaverBait>> registerBaits() {
        var baits = new EnumMap<WeaverBait.Kind, DeferredItem<WeaverBait>>(WeaverBait.Kind.class);
        for (var kind : WeaverBait.Kind.values()) baits.put(kind, ITEMS.register(kind.path, () -> new WeaverBait(kind)));
        return baits;
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register(path, SoundEvent::createVariableRangeEvent);
    }

    public static void register(IEventBus bus) {
        FieldNotes.registerForms(TYPE.getId().getPath(), WeaverSpider.class,
                List.of(false, true).stream().flatMap(young -> Arrays.stream(WeaverPattern.values())
                        .map(pattern -> guideForm(young, pattern))).toList(),
                spider -> guideForm(spider.isBaby(), spider.pattern()));
        ENTITIES.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        RECIPES.register(bus);
        SOUNDS.register(bus);
        WeavingKnowledge.register(bus);
        NeoForge.EVENT_BUS.addListener(WeaverSpawning::addCandidate);
        NeoForge.EVENT_BUS.addListener(WeaverLibraries::visit);
        NeoForge.EVENT_BUS.addListener(WeaverSpiders::mineshaftLoot);
        bus.addListener(WeaverSpiders::attributes);
        bus.addListener(WeaverSpiders::placements);
        bus.addListener(WeaverSpiders::creative);
        bus.addListener(MonocleSnapshot::register);
    }

    private static String guideForm(boolean young, WeaverPattern pattern) {
        return (young ? "young/" : "adult/") + pattern.id();
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TYPE.get(), WeaverSpider.attributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(TYPE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WeaverSpider::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void mineshaftLoot(LootTableLoadEvent event) {
        if (!event.getKey().equals(BuiltInLootTables.ABANDONED_MINESHAFT)) return;
        String pool = id(EGG_ID).toString();
        if (event.getTable().getPool(pool) != null) return;
        event.getTable().addPool(LootPool.lootPool().name(pool)
                .when(LootItemRandomChanceCondition.randomChance(.20F))
                .add(LootItem.lootTableItem(EGG_ITEM.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                .build());
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModItems.YAGENS_MOBS.getKey())) {
            event.insertBefore(ModItems.DESERT_SKATE_SPAWN_EGG.toStack(), EGG_ITEM.toStack(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            for (var item : List.of(MOLT, ANVIL_PATCH, COCOON, LIMB)) {
                event.insertBefore(ModItems.DESERT_SKATE_SPAWN_EGG.toStack(), item.toStack(),
                        CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
            event.insertBefore(ModItems.DESERT_SKATE_SPAWN_EGG.toStack(), MONOCLE.toStack(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            for (var item : BAITS.values()) event.insertBefore(ModItems.DESERT_SKATE_SPAWN_EGG.toStack(), item.toStack(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.accept(EGG.get());
        }
    }
}
