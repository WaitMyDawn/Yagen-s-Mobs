package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

public final class WeaverSpawning {
    private static final TagKey<Structure> HABITAT = TagKey.create(Registries.STRUCTURE, WeaverSpiders.id("weaver_spider_habitat"));
    private static MobSpawnSettings.SpawnerData candidate;

    private WeaverSpawning() {}

    public static WeightedList<MobSpawnSettings.SpawnerData> addCandidate(
            WeightedList<MobSpawnSettings.SpawnerData> existing, ServerLevel level, MobCategory category, BlockPos pos) {
        if (category != MobCategory.CREATURE || !isNaturalSite(level, pos)) return existing;
        var settings = ServerConfigs.WEAVER_SPIDER;
        int minimum = settings.minGroupSize().get();
        int maximum = settings.maxGroupCount();
        if (candidate == null || candidate.minCount() != minimum || candidate.maxCount() != maximum) {
            candidate = new MobSpawnSettings.SpawnerData(WeaverSpiders.TYPE, minimum, maximum);
        }
        var result = WeightedList.<MobSpawnSettings.SpawnerData>builder();
        for (var entry : existing.unwrap()) {
            if (entry.value().type() == WeaverSpiders.TYPE) return existing;
            result.add(entry.value(), entry.weight());
        }
        return result.add(candidate, settings.weight().get()).build();
    }

    static boolean isNaturalSite(ServerLevel level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && ServerConfigs.WEAVER_SPIDER.canSpawn()
                && level.hasChunkAt(pos) && !level.canSeeSky(pos) && level.getFluidState(pos).isEmpty()
                && SpawnPlacements.isSpawnPositionOk(WeaverSpiders.TYPE, level, pos)
                && level.structureManager().getStructureWithPieceAt(pos, HABITAT).isValid();
    }
}
