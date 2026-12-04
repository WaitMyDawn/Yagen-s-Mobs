package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.levelgen.Heightmap;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.registries.ModItems;

public final class Peacocks {
    static final Holder<SoundEvent> SOUND_MALE = sound("male");
    static final Holder<SoundEvent> SOUND_FEMALE = sound("female");
    static final Holder<SoundEvent> SOUND_CHICK = sound("chick");
    static final Holder<SoundEvent> SOUND_DISPLAY = sound("display");
    static final Holder<SoundEvent> SOUND_FLAP = sound("flap");
    static final Holder<SoundEvent> SOUND_HURT = sound("hurt");
    static final Holder<SoundEvent> SOUND_DEATH = sound("death");

    private static final EntityType<Peacock> ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("peacock"),
            EntityType.Builder.of(Peacock::new, MobCategory.CREATURE)
                    .sized(.67F, 1.18F).eyeHeight(1.06F).clientTrackingRange(8).build(id("peacock").toString()));
    public static final Supplier<EntityType<Peacock>> TYPE = () -> ENTITY;
    public static final Supplier<Item> FEATHER = ModItems.item("peacock_feather", () -> new Item(new Item.Properties()));
    public static final Supplier<FeatherFan> FAN = ModItems.item("feather_fan",
            () -> new FeatherFan(new Item.Properties().durability(369)));
    public static final Supplier<SpawnEggItem> EGG = ModItems.item("peacock_spawn_egg",
            () -> new SpawnEggItem(ENTITY, 0x205481, 0xBD9C44, new Item.Properties()));
    public static final Holder.Reference<MobEffect> SPRING_MOOD =
            Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("spring_mood"), new SpringMood());
    public static final Holder.Reference<Potion> SPRING_POTION =
            Registry.registerForHolder(BuiltInRegistries.POTION, id("spring_mood"),
                    new Potion("spring_mood", new MobEffectInstance(SPRING_MOOD, 40 * 20)));

    private static final SimpleParticleType GUST_PARTICLE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
            id("feather_fan_gust"), FabricParticleTypes.simple());
    public static final Supplier<SimpleParticleType> GUST = () -> GUST_PARTICLE;

    static final ResourceKey<Enchantment> REACH_WIND = enchantment("reach_wind");
    static final ResourceKey<Enchantment> GALE = enchantment("gale");
    static final ResourceKey<Enchantment> WARM_WIND = enchantment("warm_wind");
    static final ResourceKey<Enchantment> DRY_WIND = enchantment("dry_wind");
    static final ResourceKey<Enchantment> SWIFT_WIND = enchantment("swift_wind");
    private static final List<ResourceKey<Enchantment>> FAN_ENCHANTMENTS = List.of(REACH_WIND, GALE, WARM_WIND, DRY_WIND, SWIFT_WIND);

    private Peacocks() {}

    private static Holder<SoundEvent> sound(String path) {
        ResourceLocation location = id("peacock." + path);
        return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, location, SoundEvent.createVariableRangeEvent(location));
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

    public static void register() {
        FabricDefaultAttributeRegistry.register(ENTITY, Peacock.attributes());
        SpawnPlacements.register(ENTITY, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Peacock::canSpawn);
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> builder.addMix(Potions.AWKWARD, FEATHER.get(), SPRING_POTION));
        ServerTickEvents.END_SERVER_TICK.register(FanBreedingAdvancement::expire);
    }
}
