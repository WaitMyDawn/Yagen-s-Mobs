package yagen.waitmydawn.yagens_mobs.entity.slumbersnail;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.List;
import java.util.stream.LongStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class SlumberSnails {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ModIdentity.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, ModIdentity.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ModIdentity.ID);

    public static final int SLUMBER_TICKS = 30 * 20;
    public static final DeferredHolder<EntityType<?>, EntityType<SlumberSnail>> TYPE =
            ENTITIES.register("slumber_snail", name -> EntityType.Builder.of(SlumberSnail::new, MobCategory.CREATURE)
                    .sized(.94F, .79F).eyeHeight(.34F).clientTrackingRange(8).build(name.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SporeCloud>> CLOUD =
            ENTITIES.register("slumber_spore_cloud", name -> EntityType.Builder.<SporeCloud>of(SporeCloud::new, MobCategory.MISC)
                    .sized(.12F, .12F).clientTrackingRange(8).updateInterval(10).build(name.toString()));
    public static final DeferredHolder<MobEffect, SlumberStatus> SLUMBER =
            EFFECTS.register("slumber", SlumberStatus::new);
    public static final DeferredHolder<Potion, Potion> NORMAL_POTION =
            POTIONS.register("slumber", () -> new Potion("slumber", new MobEffectInstance(SLUMBER.getDelegate(), SLUMBER_TICKS)));
    public static final DeferredHolder<Potion, Potion> LONG_POTION =
            POTIONS.register("long_slumber", () -> new Potion("slumber", new MobEffectInstance(SLUMBER.getDelegate(), 2 * SLUMBER_TICKS)));
    public static final DeferredItem<Item> SPORE_BOTTLE =
            ITEMS.registerSimpleItem("slumber_spore_bottle", new Item.Properties().stacksTo(16));
    public static final DeferredItem<SlumberShellItem> SHELL = ITEMS.register("slumber_snail_shell",
            () -> new SlumberShellItem(new Item.Properties().stacksTo(1), true));
    public static final DeferredItem<SlumberShellItem> INACTIVE_SHELL = ITEMS.register("inactive_slumber_snail_shell",
            () -> new SlumberShellItem(new Item.Properties().stacksTo(1), false));
    public static final DeferredItem<Item> COOKED_SHELL = ITEMS.registerSimpleItem("cooked_slumber_snail_shell",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(.5F).build()));
    public static final DeferredItem<DeferredSpawnEggItem> EGG =
            ITEMS.register("slumber_snail_spawn_egg",
                    () -> new DeferredSpawnEggItem(TYPE, 0x503537, 0xAE89B0, new Item.Properties()));
    static final DeferredHolder<AttachmentType<?>, AttachmentType<long[]>> RESISTANCE =
            ATTACHMENTS.register("slumber_resistance", () -> AttachmentType.builder(() -> new long[0])
                    .serialize(Codec.LONG_STREAM.xmap(LongStream::toArray, Arrays::stream)).build());
    static final DeferredHolder<AttachmentType<?>, AttachmentType<SlumberShellSpray>> SHELL_USE =
            ATTACHMENTS.register("slumber_shell_use", () -> AttachmentType.builder(SlumberShellSpray::new).build());

    private SlumberSnails() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        POTIONS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(SlumberSnails::attributes);
        modBus.addListener(SlumberSnails::placement);
        modBus.addListener(SlumberSnails::creative);
        NeoForge.EVENT_BUS.addListener(SlumberSnails::brewing);
        NeoForge.EVENT_BUS.addListener(SlumberStatus::canApply);
        NeoForge.EVENT_BUS.addListener(SlumberStatus::wakeOnHit);
        NeoForge.EVENT_BUS.addListener(SlumberStatus::preventAttacks);
        NeoForge.EVENT_BUS.addListener(SporeHarvest::useItem);
        NeoForge.EVENT_BUS.addListener(SporeHarvest::useBlock);
    }

    static boolean canExtinguishBlocks(ServerLevel level, SlumberSnail snail) {
        return EventHooks.canEntityGrief(level, snail);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TYPE.get(), SlumberSnail.attributes().build());
    }

    private static void placement(RegisterSpawnPlacementsEvent event) {
        event.register(TYPE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SlumberSnail::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void brewing(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, SPORE_BOTTLE.get(), NORMAL_POTION.getDelegate());
        event.getBuilder().addMix(NORMAL_POTION.getDelegate(), Items.REDSTONE, LONG_POTION.getDelegate());
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(ModItems.YAGENS_MOBS.getKey())) return;
        var firstEgg = ModItems.DESERT_SKATE_SPAWN_EGG.toStack();
        var visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
        event.insertBefore(firstEgg, SPORE_BOTTLE.toStack(), visibility);
        event.insertBefore(firstEgg, SHELL.toStack(), visibility);
        event.insertBefore(firstEgg, INACTIVE_SHELL.toStack(), visibility);
        event.insertBefore(firstEgg, COOKED_SHELL.toStack(), visibility);
        for (var bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
            event.insertBefore(firstEgg, PotionContents.createItemStack(bottle, NORMAL_POTION.getDelegate()), visibility);
            event.insertBefore(firstEgg, PotionContents.createItemStack(bottle, LONG_POTION.getDelegate()), visibility);
        }
        event.accept(EGG.get());
    }
}
