package yagen.waitmydawn.yagens_mobs.spawn;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.core.SpawnDefaults;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenButterflies;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFishes;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacocks;
import yagen.waitmydawn.yagens_mobs.entity.rockhanger.RockHanger;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnails;
import yagen.waitmydawn.yagens_mobs.entity.vulture.Vulture;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;

public final class ConfiguredMobSpawns {
    private static final TagKey<Biome> ORDINARY_CAVE_EXCLUSIONS = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, "rock_hanger_ordinary_cave_exclusions"));
    private static final PositionalSpawn ORDINARY_CAVE =
            new PositionalSpawn(ModEntities.ROCK_HANGER, ServerConfigs.ROCK_HANGER, 1, ConfiguredMobSpawns::isOrdinaryCaveSite);
    private static final PositionalSpawn RAVINE =
            new PositionalSpawn(ModEntities.VULTURE, ServerConfigs.VULTURE, .13, ConfiguredMobSpawns::isRavineSite);
    private static final Map<ServerLevel, CaveSites> CAVE_SITES = new WeakHashMap<>();

    private ConfiguredMobSpawns() {
    }

    public static void register() {
        add("peacock", tagged("peacock_spawns"), Peacocks.TYPE.get(), ServerConfigs.PEACOCK, 1);
        add("hearthclaw_crab", tagged("hearthclaw_crab_spawns"),
                yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs.TYPE.get(), ServerConfigs.HEARTHCLAW_CRAB, 1);
        add("coral_fish", tagged("coral_fish_spawns"), CoralFishes.TYPE, ServerConfigs.CORAL_FISH, 1);
        add("slumber_snail", c -> c.getBiomeKey().equals(Biomes.DARK_FOREST),
                SlumberSnails.TYPE, ServerConfigs.SLUMBER_SNAIL, .5);
        add("slumber_snail_mushroom_fields", c -> c.getBiomeKey().equals(Biomes.MUSHROOM_FIELDS),
                SlumberSnails.TYPE, ServerConfigs.SLUMBER_SNAIL, 1);
        add("collector", tagged("collector/habitats"), ModEntities.COLLECTOR.get(), ServerConfigs.COLLECTOR, 1);
        add("kavat", tagged("kavat_habitat").and(tagged("kavat_adjusted_habitat").negate()),
                ModEntities.KAVAT.get(), ServerConfigs.KAVAT, .5);
        add("kavat_reduced", tagged("kavat_reduced_habitat"), ModEntities.KAVAT.get(), ServerConfigs.KAVAT, .5);
        add("kavat_mushroom_fields", c -> c.getBiomeKey().equals(Biomes.MUSHROOM_FIELDS),
                ModEntities.KAVAT.get(), ServerConfigs.KAVAT, .1);
        add("kavat_desert", c -> c.getBiomeKey().equals(Biomes.DESERT), ModEntities.KAVAT.get(), ServerConfigs.KAVAT, .3);
        add("kavat_cherry_grove", c -> c.getBiomeKey().equals(Biomes.CHERRY_GROVE), ModEntities.KAVAT.get(), ServerConfigs.KAVAT, .2);
        add("kavat_nether", c -> c.hasTag(BiomeTags.IS_NETHER), ModEntities.KAVAT.get(), ServerConfigs.KAVAT, 2);
        add("kavat_end", c -> c.hasTag(BiomeTags.IS_END), ModEntities.KAVAT.get(), ServerConfigs.KAVAT, .3);
        add("desert_skate", tagged("has_desert_skate"), ModEntities.DESERT_SKATE.get(), ServerConfigs.DESERT_SKATE, 1);
        add("condroc_savanna", tagged("condroc_savannas"), ModEntities.VULTURE.get(), ServerConfigs.VULTURE, 2);
        add("condroc_arid", tagged("condroc_arid"), ModEntities.VULTURE.get(), ServerConfigs.VULTURE, .4);
        add("rock_hanger_dripstone", context -> context.getBiomeKey().equals(Biomes.DRIPSTONE_CAVES),
                ModEntities.ROCK_HANGER.get(), ServerConfigs.ROCK_HANGER, 1);
        add("rock_hanger_lush", tagged("rock_hanger_habitat")
                        .and(context -> !context.getBiomeKey().equals(Biomes.DRIPSTONE_CAVES)),
                ModEntities.ROCK_HANGER.get(), ServerConfigs.ROCK_HANGER, .3);
        add("bubble_salamander_river", tagged("bubble_salamander_river"), ModEntities.BUBBLE_SALAMANDER.get(),
                ServerConfigs.BUBBLE_SALAMANDER, 1);
        add("bubble_salamander_ocean", tagged("bubble_salamander_ocean"), ModEntities.BUBBLE_SALAMANDER.get(),
                ServerConfigs.BUBBLE_SALAMANDER, .5);
        add("velocipod", tagged("velocipod_habitat"), ModEntities.VELOCIPOD.get(), ServerConfigs.VELOCIPOD, 1);
        add("lumen_butterfly", tagged("lumen_butterfly_habitat"), LumenButterflies.TYPE.get(),
                ServerConfigs.LUMEN_BUTTERFLY, 1);
        add("snowcache_weasel", tagged("snowcache_weasel_spawns"),
                yagen.waitmydawn.yagens_mobs.entity.weasel.SnowcacheWeasels.TYPE.get(), ServerConfigs.SNOWCACHE_WEASEL, 1);
    }

    private static Predicate<BiomeSelectionContext> tagged(String name) {
        var tag = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, name));
        return context -> context.hasTag(tag);
    }

    public static WeightedRandomList<MobSpawnSettings.SpawnerData> addPositionalCandidates(
            WeightedRandomList<MobSpawnSettings.SpawnerData> existing, ServerLevel level, MobCategory category, BlockPos pos) {
        return switch (category) {
            case MONSTER -> ORDINARY_CAVE.addIfEligible(existing, level, pos);
            case CREATURE -> RAVINE.addIfEligible(existing, level, pos);
            default -> existing;
        };
    }

    private static boolean isOrdinaryCaveSite(ServerLevel level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return biome.is(BiomeTags.IS_OVERWORLD) && !biome.is(ORDINARY_CAVE_EXCLUSIONS)
                && CAVE_SITES.computeIfAbsent(level, ignored -> new CaveSites()).canHang(level, pos);
    }

    private static boolean isRavineSite(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).is(BiomeTags.IS_OVERWORLD) && Vulture.canSpawnInRavine(level, pos);
    }

    private static final class CaveSites {
        private final Long2BooleanOpenHashMap byPosition = new Long2BooleanOpenHashMap();
        private long tick = Long.MIN_VALUE;

        private boolean canHang(ServerLevel level, BlockPos pos) {
            // Selection and pack verification can query the same site in one tick.
            if (tick != level.getGameTime()) {
                byPosition.clear();
                tick = level.getGameTime();
            }
            return byPosition.computeIfAbsent(pos.asLong(),
                    (long ignored) -> RockHanger.canBeSpawnCandidate(ModEntities.ROCK_HANGER.get(), level, pos));
        }
    }

    private static final class PositionalSpawn {
        private final Supplier<? extends EntityType<?>> type;
        private final ServerConfigs.Spawns settings;
        private final double factor;
        private final BiPredicate<ServerLevel, BlockPos> site;
        private MobSpawnSettings.SpawnerData cached;

        private PositionalSpawn(Supplier<? extends EntityType<?>> type, ServerConfigs.Spawns settings, double factor,
                                BiPredicate<ServerLevel, BlockPos> site) {
            this.type = type;
            this.settings = settings;
            this.factor = factor;
            this.site = site;
        }

        private WeightedRandomList<MobSpawnSettings.SpawnerData> addIfEligible(
                WeightedRandomList<MobSpawnSettings.SpawnerData> existing, ServerLevel level, BlockPos pos) {
            EntityType<?> entity = type.get();
            if (!settings.canSpawn() || !level.hasChunkAt(pos)
                    || existing.unwrap().stream().anyMatch(entry -> entry.type == entity)
                    || !site.test(level, pos)) return existing;

            int weight = SpawnDefaults.scaledWeight(settings.weight().get(), factor);
            int min = settings.minGroupSize().get();
            int max = settings.maxGroupCount();
            // Vanilla verifies pack membership against the same SpawnerData instance.
            if (cached == null || cached.getWeight().asInt() != weight || cached.minCount != min || cached.maxCount != max) {
                cached = new MobSpawnSettings.SpawnerData(entity, weight, min, max);
            }
            var entries = new ArrayList<>(existing.unwrap());
            entries.add(cached);
            return WeightedRandomList.create(entries);
        }
    }

    private static void add(String path, Predicate<BiomeSelectionContext> selector, EntityType<?> entity,
                            ServerConfigs.Spawns config, double factor) {
        var modifier = BiomeModifications.create(ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path));
        modifier.add(ModificationPhase.ADDITIONS, selector, context -> {
            if (config.canSpawn()) {
                context.getSpawnSettings().addSpawn(entity.getCategory(), new MobSpawnSettings.SpawnerData(
                        entity, SpawnDefaults.scaledWeight(config.weight().get(), factor),
                        config.minGroupSize().get(), config.maxGroupCount()));
            }
        });
    }
}
