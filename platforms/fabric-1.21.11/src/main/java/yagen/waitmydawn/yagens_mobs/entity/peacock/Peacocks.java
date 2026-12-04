package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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

public final class Peacocks {
    static final SoundEvent SOUND_MALE = sound("male");
    static final SoundEvent SOUND_FEMALE = sound("female");
    static final SoundEvent SOUND_CHICK = sound("chick");
    static final SoundEvent SOUND_DISPLAY = sound("display");
    static final SoundEvent SOUND_FLAP = sound("flap");
    static final SoundEvent SOUND_HURT = sound("hurt");
    static final SoundEvent SOUND_DEATH = sound("death");

    public static final EntityType<Peacock> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("peacock"),
            EntityType.Builder.of(Peacock::new, MobCategory.CREATURE).sized(.67F, 1.18F).eyeHeight(1.06F)
                    .clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, id("peacock"))));
    public static final Item FEATHER = Registry.register(BuiltInRegistries.ITEM, id("peacock_feather"),
            new Item(properties("peacock_feather")));
    public static final FeatherFan FAN = Registry.register(BuiltInRegistries.ITEM, id("feather_fan"),
            new FeatherFan(properties("feather_fan").durability(369).enchantable(14).repairable(FEATHER)));
    public static final SpawnEggItem EGG = Registry.register(BuiltInRegistries.ITEM, id("peacock_spawn_egg"),
            new SpawnEggItem(properties("peacock_spawn_egg").spawnEgg(TYPE)));
    public static final Holder.Reference<MobEffect> SPRING_MOOD = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, id("spring_mood"), new SpringMood());
    public static final Holder.Reference<Potion> SPRING_POTION = Registry.registerForHolder(
            BuiltInRegistries.POTION, id("spring_mood"), new Potion("spring_mood", new MobEffectInstance(SPRING_MOOD, 40 * 20)));

    public static final SimpleParticleType GUST = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
            id("feather_fan_gust"), FabricParticleTypes.simple());

    static final ResourceKey<Enchantment> REACH_WIND = enchantment("reach_wind");
    static final ResourceKey<Enchantment> GALE = enchantment("gale");
    static final ResourceKey<Enchantment> WARM_WIND = enchantment("warm_wind");
    static final ResourceKey<Enchantment> DRY_WIND = enchantment("dry_wind");
    static final ResourceKey<Enchantment> SWIFT_WIND = enchantment("swift_wind");
    private static final List<ResourceKey<Enchantment>> WIND_ENCHANTMENTS = List.of(REACH_WIND, GALE, WARM_WIND, DRY_WIND, SWIFT_WIND);

    private Peacocks() {}

    private static SoundEvent sound(String path) {
        Identifier location = id("peacock." + path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, location, SoundEvent.createVariableRangeEvent(location));
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, Peacock.attributes());
        SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Peacock::canSpawn);
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> builder.addMix(Potions.AWKWARD, FEATHER, SPRING_POTION));
        FanBreedingAdvancement.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModIdentity.ID, path);
    }

    static boolean isWindEnchantment(Holder<Enchantment> enchantment) {
        return windEnchantmentOrder(enchantment) > 0;
    }

    public static int windEnchantmentOrder(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(WIND_ENCHANTMENTS::indexOf).orElse(-1) + 1;
    }

    private static ResourceKey<Enchantment> enchantment(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, id(path));
    }

    private static Item.Properties properties(String path) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(path)));
    }
}
