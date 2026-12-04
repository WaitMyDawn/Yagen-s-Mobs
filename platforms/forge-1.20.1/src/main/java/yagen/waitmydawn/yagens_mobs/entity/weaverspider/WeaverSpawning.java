package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.level.LevelEvent;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.spawn.ConfiguredMobSpawns.PositionalSpawn;

final class WeaverSpawning {
    private static final TagKey<Structure> HABITAT =
            TagKey.create(Registries.STRUCTURE, WeaverSpiders.id("weaver_spider_habitat"));
    private static final PositionalSpawn NATURAL =
            new PositionalSpawn(WeaverSpiders.TYPE, ServerConfigs.WEAVER_SPIDER, 1);

    private WeaverSpawning() {}

    static void addCandidate(LevelEvent.PotentialSpawns event) {
        NATURAL.addIfEligible(event, WeaverSpawning::isNaturalSite);
    }

    static boolean isNaturalSite(ServerLevel level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && ServerConfigs.WEAVER_SPIDER.canSpawn()
                && level.hasChunkAt(pos) && !level.canSeeSky(pos) && level.getFluidState(pos).isEmpty()
                && NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, level, pos, WeaverSpiders.TYPE.get())
                && level.structureManager().getStructureWithPieceAt(pos, HABITAT).isValid();
    }
}
