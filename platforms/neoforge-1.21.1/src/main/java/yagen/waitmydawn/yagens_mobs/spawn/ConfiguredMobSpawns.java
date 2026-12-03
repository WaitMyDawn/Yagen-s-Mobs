package yagen.waitmydawn.yagens_mobs.spawn;

import com.mojang.serialization.Codec;
import java.util.Optional;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.core.SpawnDefaults;
import yagen.waitmydawn.yagens_mobs.entity.rockhanger.RockHanger;
import yagen.waitmydawn.yagens_mobs.entity.vulture.Vulture;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;

public record ConfiguredMobSpawns(HolderSet<Biome> biomes, EntityType<?> entityType, double weightFactor,
                                  Optional<HolderSet<Biome>> excludedBiomes) implements BiomeModifier {
    private static final TagKey<Biome> ORDINARY_CAVE_EXCLUSIONS = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, "rock_hanger_ordinary_cave_exclusions"));
    private static final PositionalSpawn ORDINARY_CAVE =
            new PositionalSpawn(ModEntities.ROCK_HANGER, ServerConfigs.ROCK_HANGER, 1);
    private static final PositionalSpawn RAVINE =
            new PositionalSpawn(ModEntities.VULTURE, ServerConfigs.VULTURE, .13);
    private static final Map<ServerLevel, CaveSites> CAVE_SITES = new WeakHashMap<>();

    private static final MapCodec<ConfiguredMobSpawns> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(ConfiguredMobSpawns::biomes),
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(ConfiguredMobSpawns::entityType),
            Codec.doubleRange(0.01, 16.0).optionalFieldOf("weight_factor", 1.0).forGetter(ConfiguredMobSpawns::weightFactor),
            Biome.LIST_CODEC.optionalFieldOf("excluded_biomes").forGetter(ConfiguredMobSpawns::excludedBiomes)
    ).apply(instance, ConfiguredMobSpawns::new));

    public static void register(IEventBus modBus) {
        var serializers = DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, ModIdentity.ID);
        serializers.register("configured_mob_spawns", () -> CODEC);
        serializers.register(modBus);
        NeoForge.EVENT_BUS.addListener(ConfiguredMobSpawns::addPositionalCandidates);
    }

    private static void addPositionalCandidates(LevelEvent.PotentialSpawns event) {
        ORDINARY_CAVE.addIfEligible(event, ConfiguredMobSpawns::isOrdinaryCaveSite);
        RAVINE.addIfEligible(event, (level, pos) -> level.getBiome(pos).is(BiomeTags.IS_OVERWORLD)
                && Vulture.canSpawnInRavine(level, pos));
    }

    private static boolean isOrdinaryCaveSite(ServerLevel level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return biome.is(BiomeTags.IS_OVERWORLD) && !biome.is(ORDINARY_CAVE_EXCLUSIONS)
                && CAVE_SITES.computeIfAbsent(level, ignored -> new CaveSites()).canHang(level, pos);
    }

    private static final class CaveSites {
        private final Long2BooleanOpenHashMap byPosition = new Long2BooleanOpenHashMap();
        private long tick = Long.MIN_VALUE;

        private boolean canHang(ServerLevel level, BlockPos pos) {
            // Natural spawning can query one location for both selection and pack verification.
            if (tick != level.getGameTime()) {
                byPosition.clear();
                tick = level.getGameTime();
            }
            return byPosition.computeIfAbsent(pos.asLong(),
                    (long ignored) -> RockHanger.canBeSpawnCandidate(ModEntities.ROCK_HANGER.get(), level, pos));
        }
    }

    public static final class PositionalSpawn {
        private final Supplier<? extends EntityType<?>> type;
        private final ServerConfigs.Spawns settings;
        private final double factor;
        private MobSpawnSettings.SpawnerData cached;

        public PositionalSpawn(Supplier<? extends EntityType<?>> type, ServerConfigs.Spawns settings, double factor) {
            this.type = type;
            this.settings = settings;
            this.factor = factor;
        }

        public void addIfEligible(LevelEvent.PotentialSpawns event, BiPredicate<ServerLevel, BlockPos> site) {
            EntityType<?> entity = type.get();
            BlockPos pos = event.getPos();
            if (event.getMobCategory() != entity.getCategory() || !settings.canSpawn()
                    || !(event.getLevel() instanceof ServerLevel level) || !level.hasChunkAt(pos)
                    || event.getSpawnerDataList().stream().anyMatch(entry -> entry.type == entity)
                    || !site.test(level, pos)) return;

            int weight = SpawnDefaults.scaledWeight(settings.weight().get(), factor);
            int min = settings.minGroupSize().get();
            int max = settings.maxGroupCount();
            // Pack verification checks for the same SpawnerData instance at successive positions.
            if (cached == null || cached.getWeight().asInt() != weight || cached.minCount != min || cached.maxCount != max)
                cached = new MobSpawnSettings.SpawnerData(entity, weight, min, max);
            event.addSpawnerData(cached);
        }
    }

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.ADD || !biomes.contains(biome) || excludedBiomes.filter(set -> set.contains(biome)).isPresent()) {
            return;
        }
        // NeoForge loads the world's server config before applying biome modifiers.
        var spawns = ServerConfigs.forEntity(entityType);
        if (spawns != null && spawns.canSpawn()) {
            builder.getMobSpawnSettings().addSpawn(entityType.getCategory(), new MobSpawnSettings.SpawnerData(
                    entityType, SpawnDefaults.scaledWeight(spawns.weight().get(), weightFactor),
                    spawns.minGroupSize().get(), spawns.maxGroupCount()));
        }
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
