package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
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
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.guide.FieldNotes;

public final class WeaverSpiders {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ModIdentity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ModIdentity.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ModIdentity.ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ModIdentity.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ModIdentity.ID + "_weaver");
    static final RegistryObject<SoundEvent> AMBIENT = sound("weaver_spider.ambient");
    static final RegistryObject<SoundEvent> STEP = sound("weaver_spider.step");
    static final RegistryObject<SoundEvent> FEED = sound("weaver_spider.feed");
    public static final RegistryObject<EntityType<WeaverSpider>> TYPE = ENTITIES.register("weaver_spider",
            () -> EntityType.Builder.of(WeaverSpider::new, MobCategory.CREATURE)
                    .sized(1.16F, .77F).clientTrackingRange(8).build(id("weaver_spider").toString()));
    public static final RegistryObject<Item> MONOCLE = ITEMS.register("weaver_spider_monocle",
            () -> new Item(new Item.Properties().stacksTo(1)));
    static final Map<WeaverBait.Kind, RegistryObject<WeaverBait>> BAITS = registerBaits();
    public static final RegistryObject<ForgeSpawnEggItem> EGG = ITEMS.register("weaver_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(TYPE, 0x574639, 0xCBB295, new Item.Properties()));
    static final String EGG_ID = "weaver_spider_egg";
    static final RegistryObject<WeaverEggBlock> EGG_BLOCK = BLOCKS.register(EGG_ID,
            () -> new WeaverEggBlock(BlockBehaviour.Properties.of().instabreak().noCollission().sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));
    static final RegistryObject<BlockEntityType<WeaverEgg>> EGG_ENTITY = BLOCK_ENTITIES.register(EGG_ID,
            () -> BlockEntityType.Builder.of(WeaverEgg::new, EGG_BLOCK.get()).build(null));
    static final RegistryObject<BlockItem> EGG_ITEM = ITEMS.register(EGG_ID,
            () -> new BlockItem(EGG_BLOCK.get(), new Item.Properties()));
    static final RegistryObject<Item> MOLT = ITEMS.register("weaver_spider_molt", () -> new Item(new Item.Properties()));
    static final RegistryObject<Item> ANVIL_PATCH = ITEMS.register("weaver_anvil_patch", () -> new Item(new Item.Properties()));
    static final RegistryObject<WeaverCocoon> COCOON = ITEMS.register("weaver_cocoon",
            () -> new WeaverCocoon(new Item.Properties().stacksTo(1)));
    static final RegistryObject<Item> LIMB = ITEMS.register("weaver_spider_limb", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(2).saturationMod(.8F).alwaysEat()
                    .effect(() -> new MobEffectInstance(WeavingKnowledge.EFFECT.get(), 15 * 20), 1F)
                    .effect(() -> new MobEffectInstance(MobEffects.POISON, 15 * 20, 1), 1F).build())));
    static final RegistryObject<RecipeSerializer<WeaverPatchRecipe>> PATCH_RECIPE =
            RECIPES.register("weaver_clear_repair_cost", WeaverPatchRecipe.Serializer::new);

    private WeaverSpiders() {}

    private static Map<WeaverBait.Kind, RegistryObject<WeaverBait>> registerBaits() {
        var baits = new EnumMap<WeaverBait.Kind, RegistryObject<WeaverBait>>(WeaverBait.Kind.class);
        for (var kind : WeaverBait.Kind.values()) baits.put(kind, ITEMS.register(kind.path, () -> new WeaverBait(kind)));
        return baits;
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ModIdentity.ID, path);
    }

    private static RegistryObject<SoundEvent> sound(String path) {
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ModIdentity.ID + "_weaver", path)));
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
        MinecraftForge.EVENT_BUS.addListener(WeaverSpawning::addCandidate);
        MinecraftForge.EVENT_BUS.addListener(WeaverLibraries::visit);
        MinecraftForge.EVENT_BUS.addListener(WeaverSpiders::mineshaftLoot);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), WeaverSpider.attributes().build()));
        bus.addListener((SpawnPlacementRegisterEvent event) -> event.register(TYPE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WeaverSpider::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
        MonocleSnapshot.register();
    }

    private static String guideForm(boolean young, WeaverPattern pattern) {
        return (young ? "young/" : "adult/") + pattern.id();
    }

    private static void mineshaftLoot(LootTableLoadEvent event) {
        if (!event.getName().equals(BuiltInLootTables.ABANDONED_MINESHAFT)) return;
        var pool = id(EGG_ID).toString();
        if (event.getTable().getPool(pool) != null) return;
        event.getTable().addPool(LootPool.lootPool().name(pool)
                .when(LootItemRandomChanceCondition.randomChance(.20F))
                .add(LootItem.lootTableItem(EGG_ITEM.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2))))
                .build());
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        for (var item : List.of(EGG_ITEM, MONOCLE, MOLT, ANVIL_PATCH, COCOON, LIMB)) output.accept(item.get());
        for (var bait : BAITS.values()) output.accept(bait.get());
    }
}
