package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.List;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.PotionMix;

public final class Peacocks {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ModIdentity.ID);
    static final RegistryObject<SoundEvent> SOUND_MALE = sound("male");
    static final RegistryObject<SoundEvent> SOUND_FEMALE = sound("female");
    static final RegistryObject<SoundEvent> SOUND_CHICK = sound("chick");
    static final RegistryObject<SoundEvent> SOUND_DISPLAY = sound("display");
    static final RegistryObject<SoundEvent> SOUND_FLAP = sound("flap");
    static final RegistryObject<SoundEvent> SOUND_HURT = sound("hurt");
    static final RegistryObject<SoundEvent> SOUND_DEATH = sound("death");

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ModIdentity.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ModIdentity.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ModIdentity.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ModIdentity.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(ForgeRegistries.POTIONS, ModIdentity.ID);
    private static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, ModIdentity.ID);

    public static final RegistryObject<SimpleParticleType> GUST =
            PARTICLES.register("feather_fan_gust", () -> new SimpleParticleType(false));

    public static final RegistryObject<EntityType<Peacock>> TYPE = ENTITIES.register("peacock",
            () -> EntityType.Builder.of(Peacock::new, MobCategory.CREATURE).sized(.67F, 1.18F)
                    .clientTrackingRange(8).build(id("peacock").toString()));
    public static final RegistryObject<Item> FEATHER = ITEMS.register("peacock_feather", () -> new Item(new Item.Properties()));
    public static final RegistryObject<FeatherFan> FAN = ITEMS.register("feather_fan",
            () -> new FeatherFan(new Item.Properties().durability(369)));
    public static final RegistryObject<ForgeSpawnEggItem> EGG = ITEMS.register("peacock_spawn_egg",
            () -> new ForgeSpawnEggItem(TYPE, 0x205481, 0xBD9C44, new Item.Properties()));
    public static final RegistryObject<MobEffect> SPRING_MOOD = EFFECTS.register("spring_mood", SpringMood::new);
    public static final RegistryObject<Potion> SPRING_POTION = POTIONS.register("spring_mood",
            () -> new Potion("spring_mood", new MobEffectInstance(SPRING_MOOD.get(), 40 * 20)));

    static final RegistryObject<WindEnchantment> REACH_WIND = ENCHANTMENTS.register("reach_wind",
            () -> new WindEnchantment(Rarity.UNCOMMON, 5, 5, 5, 6, 40, 6));
    static final RegistryObject<WindEnchantment> GALE = ENCHANTMENTS.register("gale",
            () -> new WindEnchantment(Rarity.UNCOMMON, 4, 5, 9, 7, 45, 7));
    static final RegistryObject<WindEnchantment> WARM_WIND = ENCHANTMENTS.register("warm_wind",
            () -> new WindEnchantment(Rarity.RARE, 2, 3, 15, 9, 65, 9));
    static final RegistryObject<WindEnchantment> DRY_WIND = ENCHANTMENTS.register("dry_wind",
            () -> new WindEnchantment(Rarity.RARE, 2, 5, 15, 5, 65, 9));
    static final RegistryObject<WindEnchantment> SWIFT_WIND = ENCHANTMENTS.register("swift_wind",
            () -> new WindEnchantment(Rarity.UNCOMMON, 5, 5, 5, 6, 40, 6));

    private static final List<RegistryObject<WindEnchantment>> WIND_ENCHANTMENTS =
            List.of(REACH_WIND, GALE, WARM_WIND, DRY_WIND, SWIFT_WIND);

    private Peacocks() {}

    private static RegistryObject<SoundEvent> sound(String path) {
        return SOUNDS.register("peacock." + path, () -> SoundEvent.createVariableRangeEvent(id("peacock." + path)));
    }

    public static int windEnchantmentOrder(Enchantment enchantment) {
        for (int index = 0; index < WIND_ENCHANTMENTS.size(); index++) {
            if (WIND_ENCHANTMENTS.get(index).get() == enchantment) return index + 1;
        }
        return 0;
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ModIdentity.ID, path);
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
        PARTICLES.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        POTIONS.register(modBus);
        ENCHANTMENTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), Peacock.attributes().build()));
        modBus.addListener((SpawnPlacementRegisterEvent event) -> event.register(TYPE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Peacock::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE));
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() ->
                PotionMix.register(Potions.AWKWARD, SPRING_POTION.get(), FEATHER.get())));
        MinecraftForge.EVENT_BUS.addListener(SpringMood::canApply);
        MinecraftForge.EVENT_BUS.addListener(SpringMood::beginLove);
        MinecraftForge.EVENT_BUS.addListener(SpringMood::clearInactiveLove);
        MinecraftForge.EVENT_BUS.addListener(FanBreedingAdvancement::expire);
        MinecraftForge.EVENT_BUS.addListener(FanBreedingAdvancement::onLogout);
        MinecraftForge.EVENT_BUS.addListener(FanBreedingAdvancement::onPlayerClone);
        MinecraftForge.EVENT_BUS.addListener(FanBreedingAdvancement::onServerStopped);
    }

    public static void addCreativeItems(CreativeModeTab.Output output) {
        output.accept(FEATHER.get());
        output.accept(FAN.get());
    }
}
