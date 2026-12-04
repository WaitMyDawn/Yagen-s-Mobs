package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class Peacocks {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ModIdentity.ID);
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_MALE = sound("male");
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_FEMALE = sound("female");
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_CHICK = sound("chick");
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_DISPLAY = sound("display");
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_FLAP = sound("flap");
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_HURT = sound("hurt");
    static final DeferredHolder<SoundEvent, SoundEvent> SOUND_DEATH = sound("death");

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ModIdentity.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModIdentity.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModIdentity.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ModIdentity.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, ModIdentity.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ModIdentity.ID);
    static final DeferredHolder<AttachmentType<?>, AttachmentType<FanBreedingAdvancement>> FAN_BREEDING =
            ATTACHMENTS.register("fan_breeding", () -> AttachmentType.builder(FanBreedingAdvancement::new).build());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GUST =
            PARTICLES.register("feather_fan_gust", () -> new SimpleParticleType(false));

    public static final DeferredHolder<EntityType<?>, EntityType<Peacock>> TYPE =
            ENTITIES.register("peacock", name -> EntityType.Builder.of(Peacock::new, MobCategory.CREATURE)
                    .sized(.67F, 1.18F).eyeHeight(1.06F).clientTrackingRange(8).build(name.toString()));
    public static final DeferredItem<Item> FEATHER = ITEMS.registerSimpleItem("peacock_feather");
    public static final DeferredItem<FeatherFan> FAN = ITEMS.register("feather_fan",
            () -> new FeatherFan(new Item.Properties().durability(369)));
    public static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("peacock_spawn_egg",
            () -> new DeferredSpawnEggItem(TYPE, 0x205481, 0xBD9C44, new Item.Properties()));
    public static final DeferredHolder<MobEffect, SpringMood> SPRING_MOOD = EFFECTS.register("spring_mood", SpringMood::new);
    public static final DeferredHolder<Potion, Potion> SPRING_POTION = POTIONS.register("spring_mood",
            () -> new Potion("spring_mood", new MobEffectInstance(SPRING_MOOD, 40 * 20)));

    static final ResourceKey<Enchantment> REACH_WIND = enchantment("reach_wind");
    static final ResourceKey<Enchantment> GALE = enchantment("gale");
    static final ResourceKey<Enchantment> WARM_WIND = enchantment("warm_wind");
    static final ResourceKey<Enchantment> DRY_WIND = enchantment("dry_wind");
    static final ResourceKey<Enchantment> SWIFT_WIND = enchantment("swift_wind");
    private static final List<ResourceKey<Enchantment>> FAN_ENCHANTMENTS = List.of(REACH_WIND, GALE, WARM_WIND, DRY_WIND, SWIFT_WIND);

    private Peacocks() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return SOUNDS.register("peacock." + path, SoundEvent::createVariableRangeEvent);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    private static ResourceKey<Enchantment> enchantment(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, id(path));
    }

    static boolean isWindEnchantment(Holder<Enchantment> enchantment) {
        return windEnchantmentOrder(enchantment) > 0;
    }

    public static int windEnchantmentOrder(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(FAN_ENCHANTMENTS::indexOf).orElse(-1) + 1;
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        PARTICLES.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        POTIONS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(Peacocks::attributes);
        modBus.addListener(Peacocks::placement);
        modBus.addListener(Peacocks::creative);
        NeoForge.EVENT_BUS.addListener(Peacocks::brewing);
        NeoForge.EVENT_BUS.addListener(SpringMood::canApply);
        NeoForge.EVENT_BUS.addListener(SpringMood::beginLove);
        NeoForge.EVENT_BUS.addListener(FanBreedingAdvancement::expire);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TYPE.get(), Peacock.attributes().build());
    }

    private static void placement(RegisterSpawnPlacementsEvent event) {
        event.register(TYPE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Peacock::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void brewing(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, FEATHER.get(), SPRING_POTION);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModItems.YAGENS_MOBS.getKey())) {
            var visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
            event.insertBefore(ModItems.DESERT_SKATE_SPAWN_EGG.toStack(), FEATHER.toStack(), visibility);
            event.insertBefore(ModItems.DESERT_SKATE_SPAWN_EGG.toStack(), FAN.toStack(), visibility);
            event.accept(EGG.get());
        }
    }
}
