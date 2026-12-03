package yagen.waitmydawn.yagens_mobs.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.core.SpawnDefaults;
import yagen.waitmydawn.yagens_mobs.core.SpawnSettingsMigration;

public final class ServerConfigs {
    private static volatile CommentedConfig active = CommentedConfig.inMemory();
    private static final List<FabricConfig.Value<?>> VALUES = new ArrayList<>();
    public static final Spawns DESERT_SKATE = spawns(SpawnDefaults.DESERT_SKATE);
    public static final Spawns VULTURE = spawns(SpawnDefaults.CONDROC);
    public static final Spawns ROCK_HANGER = spawns(SpawnDefaults.ROCK_HANGER);
    public static final Spawns BUBBLE_SALAMANDER = spawns(SpawnDefaults.BUBBLE_SALAMANDER);
    public static final Spawns VELOCIPOD = spawns(SpawnDefaults.VELOCIPOD);
    public static final Spawns LUMEN_BUTTERFLY = spawns(SpawnDefaults.LUMEN_BUTTERFLY);
    public static final Spawns COLLECTOR = spawns(SpawnDefaults.COLLECTOR);
    public static final Spawns KAVAT = spawns(SpawnDefaults.KAVAT);
    public static final Supplier<Integer> KAVAT_MAIN_ISLAND_SPACING = register(FabricConfig.integer(
            "spawns.kavat.mainIslandSpacing", 64, 0, 128, "Minimum separation of wild Kavats on the central End island."));
    public static final Spawns SNOWCACHE_WEASEL = spawns(SpawnDefaults.SNOWCACHE_WEASEL);
    public static final Spawns SLUMBER_SNAIL = spawns(SpawnDefaults.SLUMBER_SNAIL);
    public static final Spawns CORAL_FISH = spawns(SpawnDefaults.CORAL_FISH);
    public static final Spawns HEARTHCLAW_CRAB = spawns(SpawnDefaults.HEARTHCLAW_CRAB);
    public static final Spawns PEACOCK = spawns(SpawnDefaults.PEACOCK);
    public static final Spawns WEAVER_SPIDER = spawns(SpawnDefaults.WEAVER_SPIDER);
    public static final Supplier<Integer> WEASEL_POST_RANGE = register(FabricConfig.integer(
            "snowcacheWeasel.postRange", 256, 0, 1024, "Maximum horizontal distance between a Snowcache Weasel's work point and its linked Vulture Post. Zero disables pickup trips."));
    public static final Supplier<Integer> ROCK_HANGER_CEILING_CLEARANCE = register(FabricConfig.integer(
            "spawns.rock_hanger.minimumAirBelow", SpawnDefaults.ROCK_HANGER_CEILING_CLEARANCE, 16, 256,
            "Minimum uninterrupted clearance below the Rock Hanger's ceiling."));
    public static final Supplier<Double> DESERT_SKATE_JUVENILE_CHANCE = register(FabricConfig.decimal(
            "spawns.desert_skate.juvenileChance", SpawnDefaults.DESERT_SKATE_JUVENILE_CHANCE, 0, 1,
            "Chance that each naturally spawned group member after the first is a juvenile."));
    public static final Supplier<Double> VULTURE_JUVENILE_CHANCE = register(FabricConfig.decimal(
            "spawns.condroc.juvenileChance", SpawnDefaults.CONDROC_JUVENILE_CHANCE, 0, 1,
            "Chance that a naturally spawned Condroc is a juvenile."));

    public static final NestSpawns SALVAGE_RAY = new NestSpawns(
            register(FabricConfig.decimal("spawns.salvage_ray.nestChance", .75, 0, 1,
                    "Probability that an eligible outer-island nest location generates a structure. Zero disables nest generation.")),
            register(FabricConfig.integer("spawns.salvage_ray.minGroupSize", 2, 1, 12, "Minimum resident group size.")),
            register(FabricConfig.integer("spawns.salvage_ray.maxGroupSize", 3, 1, 12, "Maximum resident group size.")));

    public record NestSpawns(Supplier<Double> nestChance, Supplier<Integer> minGroupSize,
                             Supplier<Integer> maxGroupSize) {
        public boolean canSpawn() {
            return nestChance.get() > 0;
        }

        public int maxGroupCount() {
            return Math.max(minGroupSize.get(), maxGroupSize.get());
        }
    }

    private ServerConfigs() {
    }

    private static <T> Supplier<T> register(FabricConfig.Value<T> definition) {
        VALUES.add(definition);
        return () -> definition.value(active);
    }

    private static Spawns spawns(SpawnDefaults defaults) {
        String prefix = "spawns." + defaults.path() + ".";
        return new Spawns(register(FabricConfig.integer(prefix + "weight", defaults.weight(), 0, 1000,
                        "Base spawn weight before biome scaling. Zero disables natural spawning.")),
                register(FabricConfig.integer(prefix + "minGroupSize", defaults.minGroupSize(), 1, 16, "Minimum group size.")),
                register(FabricConfig.integer(prefix + "maxGroupSize", defaults.maxGroupSize(), 1, 16, "Maximum group size.")));
    }

    public static void reload(MinecraftServer server) {
        var global = FabricLoader.getInstance().getConfigDir().resolve(ModIdentity.SERVER_CONFIG);
        var path = global;
        if (server != null) {
            var world = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(ModIdentity.SERVER_CONFIG);
            if (Files.isRegularFile(world)) path = world;
        }
        active = FabricConfig.load(path, VALUES, config -> SpawnSettingsMigration.migrate(
                config::get, config::set, key -> {
                    config.remove(key);
                    config.removeComment(key);
                }));
    }

    public record Spawns(Supplier<Integer> weight, Supplier<Integer> minGroupSize,
                         Supplier<Integer> maxGroupSize) {
        public boolean canSpawn() {
            return weight.get() > 0;
        }

        public int maxGroupCount() {
            return Math.max(minGroupSize.get(), maxGroupSize.get());
        }
    }
}
