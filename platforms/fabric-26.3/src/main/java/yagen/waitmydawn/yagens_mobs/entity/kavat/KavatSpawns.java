package yagen.waitmydawn.yagens_mobs.entity.kavat;

import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;

public final class KavatSpawns {
    private static final int UNDERGROUND_DEPTH = 8;
    private static final int UNDERGROUND_SPACING = 64;

    public static boolean placement(
            EntityType<Kavat> type, ServerLevelAccessor world, EntitySpawnReason reason, BlockPos pos, RandomSource rng) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION)
            return true;
        var dimension = world.getLevel().dimension();
        if (!ServerConfigs.KAVAT.canSpawn()
                || (dimension != Level.OVERWORLD && dimension != Level.NETHER && dimension != Level.END)
                || !Mob.checkMobSpawnRules(type, world, reason, pos, rng)) {
            return false;
        }
        if (dimension != Level.OVERWORLD || !isUnderground(world, pos)) return true;
        return world.getBlockState(pos.below()).is(Blocks.DEEPSLATE)
                && (!(world instanceof ServerLevel level) || !hasUndergroundNeighbor(level, pos));
    }

    private static boolean isUnderground(LevelReader level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - pos.getY() >= UNDERGROUND_DEPTH
                && !level.canSeeSky(pos);
    }

    private static boolean hasUndergroundNeighbor(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        // The horizontal exclusion extends through the full height of the loaded entity sections.
        var bounds = new AABB(x - UNDERGROUND_SPACING, level.getMinY(), z - UNDERGROUND_SPACING,
                x + UNDERGROUND_SPACING, level.getMaxY() + 1, z + UNDERGROUND_SPACING);
        var found = new ArrayList<Kavat>(1);
        level.getEntities(ModEntities.KAVAT.get(), bounds, other -> {
            if (!other.isAlive() || other.isTame()) return false;
            double dx = other.getX() - x;
            double dz = other.getZ() - z;
            return dx * dx + dz * dz <= UNDERGROUND_SPACING * UNDERGROUND_SPACING
                    && isUnderground(level, other.blockPosition());
        }, found, 1);
        return !found.isEmpty();
    }

    static int coat(ServerLevelAccessor world, BlockPos pos, RandomSource rng) {
        ServerLevel level = world.getLevel();
        var biome = world.getBiome(pos);
        if (level.dimension() == Level.END)
            return biome.is(Biomes.THE_END) ? 9 : 10;
        if (level.dimension() == Level.NETHER) {
            if (world instanceof ServerLevel live && isWitherSpawnSite(live, pos))
                return 8;
            if (biome.is(Biomes.BASALT_DELTAS))
                return 12;
            if (biome.is(Biomes.CRIMSON_FOREST) || biome.is(Biomes.WARPED_FOREST))
                return 13;
        }
        if (biome.is(Biomes.LUSH_CAVES))
            return 11;
        if (biome.value().getPrecipitationAt(pos, world.getSeaLevel()) == Biome.Precipitation.SNOW
                && pos.getY()
                        >= world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                   pos.getX(), pos.getZ())
                                - 1)
            return 7;
        if (level.dimension() == Level.OVERWORLD && pos.getY() >= world.getHeight(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1) {
            if (biome.is(Biomes.CHERRY_GROVE))
                return 14;
            if (biome.is(Biomes.DESERT))
                return 15;
        }
        return rng.nextInt(7);
    }

    static boolean isWitherSpawnSite(ServerLevel level, BlockPos pos) {
        var structures = level.structureManager();
        boolean withers = NaturalSpawner.isInNetherFortressBounds(pos, level, MobCategory.MONSTER, structures)
                || level.getChunkSource().getGenerator().getMobsAt(level, structures, MobCategory.MONSTER, pos)
                        .unwrap().stream().anyMatch(entry -> entry.value().type() == EntityTypes.WITHER_SKELETON);
        var bounds = EntityTypes.WITHER_SKELETON.getDimensions().makeBoundingBox(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos));
        return withers && !level.getBlockCollisions(null, bounds).iterator().hasNext();
    }
}
