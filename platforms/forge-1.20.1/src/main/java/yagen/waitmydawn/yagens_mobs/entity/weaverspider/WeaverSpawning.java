package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.level.LevelEvent;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

final class WeaverSpawning {
    private static final TagKey<Structure> HABITAT =
            TagKey.create(Registries.STRUCTURE, WeaverSpiders.id("weaver_spider_habitat"));
    private static MobSpawnSettings.SpawnerData candidate;

    private WeaverSpawning() {}

    static void addCandidate(LevelEvent.PotentialSpawns event) {
        var settings = ServerConfigs.WEAVER_SPIDER;
        if (event.getMobCategory() != MobCategory.CREATURE || !(event.getLevel() instanceof ServerLevel level)
                || !isNaturalSite(level, event.getPos())) return;
        var type = WeaverSpiders.TYPE.get();
        if (event.getSpawnerDataList().stream().anyMatch(entry -> entry.type == type)) return;
        int weight = settings.weight().get();
        int minimum = settings.minGroupSize().get();
        int maximum = settings.maxGroupCount();
        // Pack validation compares the selected entry with the new candidate list.
        if (candidate == null || candidate.getWeight().asInt() != weight || candidate.minCount != minimum
                || candidate.maxCount != maximum) {
            candidate = new MobSpawnSettings.SpawnerData(type, weight, minimum, maximum);
        }
        event.addSpawnerData(candidate);
    }

    static boolean isNaturalSite(ServerLevel level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && ServerConfigs.WEAVER_SPIDER.canSpawn()
                && level.hasChunkAt(pos) && !level.canSeeSky(pos) && level.getFluidState(pos).isEmpty()
                && NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, level, pos, WeaverSpiders.TYPE.get())
                && level.structureManager().getStructureWithPieceAt(pos, HABITAT).isValid();
    }
}
