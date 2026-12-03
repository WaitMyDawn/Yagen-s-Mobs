package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

public final class WeaverSpawning {
    private static final TagKey<Structure> HABITAT =
            TagKey.create(Registries.STRUCTURE, WeaverSpiders.id("weaver_spider_habitat"));
    private static MobSpawnSettings.SpawnerData cached;

    private WeaverSpawning() {}

    public static WeightedRandomList<MobSpawnSettings.SpawnerData> addCandidate(
            WeightedRandomList<MobSpawnSettings.SpawnerData> original, ServerLevel level, MobCategory category, BlockPos pos) {
        if (category != MobCategory.CREATURE || !isNaturalSite(level, pos)
                || original.unwrap().stream().anyMatch(entry -> entry.type == WeaverSpiders.TYPE)) return original;
        var settings = ServerConfigs.WEAVER_SPIDER;
        int weight = settings.weight().get();
        if (weight <= 0) return original;
        int min = settings.minGroupSize().get();
        int max = settings.maxGroupCount();
        // NaturalSpawner checks whether the selected entry is still present at each pack position.
        if (cached == null || cached.getWeight().asInt() != weight || cached.minCount != min || cached.maxCount != max) {
            cached = new MobSpawnSettings.SpawnerData(WeaverSpiders.TYPE, weight, min, max);
        }
        var candidates = new ArrayList<>(original.unwrap());
        candidates.add(cached);
        return WeightedRandomList.create(candidates);
    }

    static boolean isNaturalSite(ServerLevel level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && ServerConfigs.WEAVER_SPIDER.canSpawn()
                && level.hasChunkAt(pos) && !level.canSeeSky(pos) && level.getFluidState(pos).isEmpty()
                && SpawnPlacements.isSpawnPositionOk(WeaverSpiders.TYPE, level, pos)
                && level.structureManager().getStructureWithPieceAt(pos, HABITAT).isValid();
    }
}
