package yagen.waitmydawn.yagens_mobs.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.ModConfigSpec;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.core.SpawnDefaults;
import yagen.waitmydawn.yagens_mobs.core.SpawnSettingsMigration;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLPaths;

public final class ServerConfigs {
    private static final Map<ResourceLocation, Spawns> BY_ENTITY = new HashMap<>();
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final Spawns DESERT_SKATE = spawns(SpawnDefaults.DESERT_SKATE);
    public static final Spawns VULTURE = spawns(SpawnDefaults.CONDROC);
    public static final Spawns ROCK_HANGER = spawns(SpawnDefaults.ROCK_HANGER);
    public static final Spawns BUBBLE_SALAMANDER = spawns(SpawnDefaults.BUBBLE_SALAMANDER);
    public static final Spawns CORAL_FISH = spawns(SpawnDefaults.CORAL_FISH);
    public static final Spawns HEARTHCLAW_CRAB = spawns(SpawnDefaults.HEARTHCLAW_CRAB);
    public static final Spawns PEACOCK = spawns(SpawnDefaults.PEACOCK);
    public static final Spawns WEAVER_SPIDER = spawns(SpawnDefaults.WEAVER_SPIDER);
    public static final Spawns VELOCIPOD = spawns(SpawnDefaults.VELOCIPOD);
    public static final Spawns LUMEN_BUTTERFLY = spawns(SpawnDefaults.LUMEN_BUTTERFLY);
    public static final ModConfigSpec.IntValue ROCK_HANGER_CEILING_CLEARANCE = BUILDER
            .comment("Minimum uninterrupted clearance measured from the ceiling for natural spawns, spawn eggs, and reattachment.")
            .defineInRange("spawns.rock_hanger.minimumAirBelow", SpawnDefaults.ROCK_HANGER_CEILING_CLEARANCE, 16, 256);
    public static final ModConfigSpec.DoubleValue DESERT_SKATE_JUVENILE_CHANCE = BUILDER
            .comment("Chance that each naturally spawned group member after the first is a juvenile.")
            .defineInRange("spawns.desert_skate.juvenileChance", SpawnDefaults.DESERT_SKATE_JUVENILE_CHANCE, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue VULTURE_JUVENILE_CHANCE = BUILDER
            .comment("Chance that a naturally spawned Condroc is a juvenile.")
            .defineInRange("spawns.condroc.juvenileChance", SpawnDefaults.CONDROC_JUVENILE_CHANCE, 0.0, 1.0);
    public static final Spawns SNOWCACHE_WEASEL = spawns(SpawnDefaults.SNOWCACHE_WEASEL);
    public static final Spawns SLUMBER_SNAIL = spawns(SpawnDefaults.SLUMBER_SNAIL);
    public static final ModConfigSpec.IntValue WEASEL_POST_RANGE = BUILDER
            .comment("Maximum horizontal distance between a Snowcache Weasel's work point and its linked Vulture Post. Zero disables pickup trips.")
            .defineInRange("snowcacheWeasel.postRange", 256, 0, 1024);
    public static final Spawns COLLECTOR = spawns(SpawnDefaults.COLLECTOR);
    public static final Spawns KAVAT = spawns(SpawnDefaults.KAVAT);
    public static final ModConfigSpec.IntValue KAVAT_MAIN_ISLAND_SPACING = BUILDER
            .comment("Minimum distance between naturally spawning wild Kavats on the central End island. Zero disables spacing.")
            .defineInRange("spawns.kavat.mainIslandSpacing", 64, 0, 128);
    public static final NestSpawns SALVAGE_RAY = new NestSpawns(
            BUILDER.comment("Probability that an eligible outer-island nest location generates a structure. Zero disables nest generation.")
                    .worldRestart().defineInRange("spawns.salvage_ray.nestChance", .75, 0, 1),
            BUILDER.worldRestart().defineInRange("spawns.salvage_ray.minGroupSize", 2, 1, 12),
            BUILDER.worldRestart().defineInRange("spawns.salvage_ray.maxGroupSize", 3, 1, 12));
    public static final ModConfigSpec SPEC = BUILDER.build();

    public record NestSpawns(ModConfigSpec.DoubleValue nestChance,
                             ModConfigSpec.IntValue minGroupSize, ModConfigSpec.IntValue maxGroupSize) {
        public boolean canSpawn() {
            return nestChance.get() > 0;
        }

        public int maxGroupCount() {
            return Math.max(minGroupSize.get(), maxGroupSize.get());
        }
    }

    private ServerConfigs() {
    }

    public static void migrateLegacySpawnSettings(MinecraftServer server) {
        migrateFile(server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(ModIdentity.SERVER_CONFIG));
        migrateFile(FMLPaths.CONFIGDIR.get().resolve(ModIdentity.SERVER_CONFIG));
        migrateFile(FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(ModIdentity.SERVER_CONFIG));
    }

    private static void migrateFile(Path path) {
        if (!Files.isRegularFile(path)) return;
        try (var config = CommentedFileConfig.builder(path).sync().build()) {
            config.load();
            if (!SpawnSettingsMigration.migrate(config::get, config::set, key -> {
                config.remove(key);
                config.removeComment(key);
            })) return;

            Path replacement = Files.createTempFile(path.getParent(), path.getFileName().toString(), ".tmp");
            try {
                new TomlWriter().write(config, replacement, WritingMode.REPLACE);
                try {
                    Files.move(replacement, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(replacement, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(replacement);
            }
        } catch (ParsingException ignored) {
            // Leave malformed configs to the loader's normal recovery.
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot migrate spawn settings in " + path, error);
        }
    }

    public static Spawns forEntity(EntityType<?> type) {
        return BY_ENTITY.get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    private static Spawns spawns(SpawnDefaults defaults) {
        String path = defaults.path();
        BUILDER.push("spawns").push(path);
        var settings = new Spawns(
                BUILDER.comment("Base spawn weight before biome scaling. Zero disables natural spawning.")
                        .worldRestart().defineInRange("weight", defaults.weight(), 0, 1000),
                BUILDER.comment("Minimum number of spawn attempts when a group is selected.")
                        .worldRestart().defineInRange("minGroupSize", defaults.minGroupSize(), 1, 16),
                BUILDER.comment("Maximum group size. Values below the minimum are raised to the minimum.")
                        .worldRestart().defineInRange("maxGroupSize", defaults.maxGroupSize(), 1, 16));
        BUILDER.pop(2);
        BY_ENTITY.put(ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, path), settings);
        return settings;
    }

    public record Spawns(ModConfigSpec.IntValue weight,
                         ModConfigSpec.IntValue minGroupSize, ModConfigSpec.IntValue maxGroupSize) {
        public boolean canSpawn() {
            return weight.get() > 0;
        }

        public int maxGroupCount() {
            return Math.max(minGroupSize.get(), maxGroupSize.get());
        }
    }
}
