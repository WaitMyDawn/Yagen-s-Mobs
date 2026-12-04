package yagen.waitmydawn.yagens_mobs.spawn;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.core.SpawnDefaults;
import yagen.waitmydawn.yagens_mobs.entity.rockhanger.RockHanger;
import yagen.waitmydawn.yagens_mobs.entity.vulture.Vulture;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;

public final class PositionalMobSpawns {
    private static final TagKey<Biome> ORDINARY_CAVE_EXCLUSIONS = TagKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(ModIdentity.ID, "rock_hanger_ordinary_cave_exclusions"));
    private static final Candidate ORDINARY_CAVE = new Candidate(
            ModEntities.ROCK_HANGER, ServerConfigs.ROCK_HANGER, 1, PositionalMobSpawns::isOrdinaryCaveSite);
    private static final Candidate RAVINE = new Candidate(
            ModEntities.VULTURE, ServerConfigs.VULTURE, .13, Vulture::canSpawnInRavine);
    private static final Map<ServerLevel, CaveSites> CAVE_SITES = new WeakHashMap<>();

    private PositionalMobSpawns() {}

    public static WeightedList<MobSpawnSettings.SpawnerData> addCandidates(
            WeightedList<MobSpawnSettings.SpawnerData> existing, ServerLevel level, MobCategory category, BlockPos pos) {
        if (category != MobCategory.MONSTER && category != MobCategory.CREATURE) return existing;
        if (!level.hasChunkAt(pos) || !level.getBiome(pos).is(BiomeTags.IS_OVERWORLD)) return existing;
        return (category == MobCategory.MONSTER ? ORDINARY_CAVE : RAVINE).append(existing, level, pos);
    }

    private static boolean isOrdinaryCaveSite(ServerLevel level, BlockPos pos) {
        return !level.getBiome(pos).is(ORDINARY_CAVE_EXCLUSIONS)
                && CAVE_SITES.computeIfAbsent(level, ignored -> new CaveSites()).canHang(level, pos);
    }

    private static final class CaveSites {
        private final Long2BooleanOpenHashMap byPosition = new Long2BooleanOpenHashMap();
        private long tick = Long.MIN_VALUE;

        private boolean canHang(ServerLevel level, BlockPos pos) {
            // Selection and pack verification can query the same position in one tick.
            if (tick != level.getGameTime()) {
                byPosition.clear();
                tick = level.getGameTime();
            }
            return byPosition.computeIfAbsent(pos.asLong(),
                    (long ignored) -> RockHanger.canBeSpawnCandidate(ModEntities.ROCK_HANGER.get(), level, pos));
        }
    }

    private static final class Candidate {
        private final Supplier<? extends EntityType<?>> type;
        private final ServerConfigs.Spawns settings;
        private final double factor;
        private final BiPredicate<ServerLevel, BlockPos> site;
        private MobSpawnSettings.SpawnerData candidate;

        private Candidate(Supplier<? extends EntityType<?>> type, ServerConfigs.Spawns settings, double factor,
                          BiPredicate<ServerLevel, BlockPos> site) {
            this.type = type;
            this.settings = settings;
            this.factor = factor;
            this.site = site;
        }

        private WeightedList<MobSpawnSettings.SpawnerData> append(
                WeightedList<MobSpawnSettings.SpawnerData> existing, ServerLevel level, BlockPos pos) {
            if (!settings.canSpawn()) return existing;
            EntityType<?> entity = type.get();
            for (var entry : existing.unwrap()) {
                if (entry.value().type() == entity) return existing;
            }
            if (!site.test(level, pos)) return existing;

            int minimum = settings.minGroupSize().get();
            int maximum = settings.maxGroupCount();
            // Pack verification revisits the candidate list at each member's position.
            if (candidate == null || candidate.minCount() != minimum || candidate.maxCount() != maximum) {
                candidate = new MobSpawnSettings.SpawnerData(entity, minimum, maximum);
            }
            var result = WeightedList.<MobSpawnSettings.SpawnerData>builder();
            for (var entry : existing.unwrap()) {
                result.add(entry.value(), entry.weight());
            }
            return result.add(candidate, SpawnDefaults.scaledWeight(settings.weight().get(), factor)).build();
        }
    }
}
