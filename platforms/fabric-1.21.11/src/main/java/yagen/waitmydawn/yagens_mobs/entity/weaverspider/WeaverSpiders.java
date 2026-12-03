package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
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
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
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
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class WeaverSpiders {
    static final SoundEvent AMBIENT = sound("weaver_spider.ambient");
    static final SoundEvent STEP = sound("weaver_spider.step");
    static final SoundEvent FEED = sound("weaver_spider.feed");
    public static final EntityType<WeaverSpider> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("weaver_spider"),
            EntityType.Builder.of(WeaverSpider::new, MobCategory.CREATURE).sized(1.16F, .77F).eyeHeight(.39F)
                    .clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, id("weaver_spider"))));
    public static final Item MONOCLE = item("weaver_spider_monocle", new Item(properties("weaver_spider_monocle").stacksTo(1)));
    static final Map<WeaverBait.Kind, WeaverBait> BAITS = registerBaits();
    public static final SpawnEggItem EGG = item("weaver_spider_spawn_egg", new SpawnEggItem(properties("weaver_spider_spawn_egg").spawnEgg(TYPE)));
    static final String EGG_ID = "weaver_spider_egg";
    static final WeaverEggBlock EGG_BLOCK = Registry.register(BuiltInRegistries.BLOCK, id(EGG_ID),
            new WeaverEggBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(EGG_ID)))
                    .instabreak().noCollision().sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY)));
    static final BlockEntityType<WeaverEgg> EGG_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id(EGG_ID), FabricBlockEntityTypeBuilder.create(WeaverEgg::new, EGG_BLOCK).build());
    static final Item EGG_ITEM = item(EGG_ID, new BlockItem(EGG_BLOCK, properties(EGG_ID).useBlockDescriptionPrefix()));
    static final Item MOLT = item("weaver_spider_molt", new Item(properties("weaver_spider_molt")));
    static final Item ANVIL_PATCH = item("weaver_anvil_patch", new Item(properties("weaver_anvil_patch")));
    static final WeaverCocoon COCOON = item("weaver_cocoon", new WeaverCocoon(properties("weaver_cocoon").stacksTo(1)));
    static final Item LIMB = item("weaver_spider_limb", new Item(properties("weaver_spider_limb").food(
            new FoodProperties.Builder().nutrition(2).saturationModifier(.8F).alwaysEdible().build(),
            Consumable.builder().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(WeavingKnowledge.EFFECT, 300)))
                    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.POISON, 300, 1))).build())));
    static final RecipeSerializer<WeaverPatchRecipe> PATCH_RECIPE = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            id("weaver_clear_repair_cost"), WeaverPatchSerializer.INSTANCE);

    private WeaverSpiders() {}

    private static Map<WeaverBait.Kind, WeaverBait> registerBaits() {
        var baits = new EnumMap<WeaverBait.Kind, WeaverBait>(WeaverBait.Kind.class);
        for (var kind : WeaverBait.Kind.values()) baits.put(kind, item(kind.path, new WeaverBait(kind, properties(kind.path))));
        return baits;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static SoundEvent sound(String path) {
        var id = Identifier.fromNamespaceAndPath(ModIdentity.ID + "_weaver", path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static Item.Properties properties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    private static <T extends Item> T item(String name, T item) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    public static void register() {
        WeaverGuide.register();
        WeaverBrewing.register();
        WeavingKnowledge.register();
        ServerTickEvents.END_WORLD_TICK.register(level -> level.players().forEach(WeaverLibraries::visit));
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (key.equals(BuiltInLootTables.ABANDONED_MINESHAFT)) table.withPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(.20F))
                    .add(LootItem.lootTableItem(EGG_ITEM).apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))));
        });
        FabricDefaultAttributeRegistry.register(TYPE, WeaverSpider.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WeaverSpider::canSpawn);
        MonocleSnapshot.register();
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        List.of(EGG_ITEM, MOLT, ANVIL_PATCH, COCOON, LIMB, MONOCLE).forEach(output::accept);
        BAITS.values().forEach(output::accept);
    }
}
