package yagen.waitmydawn.yagens_mobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenButterflies;
import yagen.waitmydawn.yagens_mobs.entity.weasel.SnowcacheWeasels;
import yagen.waitmydawn.yagens_mobs.registries.ModEntities;

@Mixin(NaturalSpawner.class)
abstract class SurfaceSpawnFallback {
    @Unique
    private static final double yagensMobs$RABBIT_RADIUS = 16.0;

    @Shadow
    private static boolean isRightDistanceToPlayerAndSpawnPoint(
            ServerLevel level, ChunkAccess chunk, BlockPos.MutableBlockPos pos, double distance) {
        throw new AssertionError();
    }

    @WrapOperation(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;"
            + "Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;isValidSpawnPostitionForType(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/biome/MobSpawnSettings$SpawnerData;Lnet/minecraft/core/BlockPos$MutableBlockPos;D)Z"))
    private static boolean yagensMobs$trySurface(ServerLevel level, MobCategory category, StructureManager structures,
                                                 ChunkGenerator generator, MobSpawnSettings.SpawnerData entry,
                                                 BlockPos.MutableBlockPos pos, double distance, Operation<Boolean> original,
                                                 @Local(argsOnly = true) ChunkAccess chunk,
                                                 @Local(ordinal = 2) LocalDoubleRef distanceForMob) {
        if (original.call(level, category, structures, generator, entry, pos, distance)) return true;
        EntityType<?> type = entry.type;
        if (!yagensMobs$usesSurfaceFallback(type) || level.dimensionType().hasCeiling()) return false;
        if (type == ModEntities.VELOCIPOD.get() && level.getRandom().nextInt(4) != 0) return false;

        var surfaceChunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()));
        if (surfaceChunk == null) return false;
        int height = surfaceChunk.getHeight(SpawnPlacements.getHeightmapType(type), pos.getX(), pos.getZ()) + 1;
        BlockPos.MutableBlockPos surface = yagensMobs$surfacePosition(level, type, pos.atY(height)).mutable();
        if (!level.isInWorldBounds(surface) || surface.getY() == pos.getY()) return false;
        if (type == LumenButterflies.TYPE.get() && (!level.getBlockState(surface.below()).is(Blocks.GRASS_BLOCK)
                || !level.getBlockState(surface).is(BlockTags.FLOWERS))) return false;

        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        var player = level.getNearestPlayer(x, surface.getY(), z, -1.0, false);
        if (player == null) return false;
        double surfaceDistance = player.distanceToSqr(x, surface.getY(), z);
        if (!isRightDistanceToPlayerAndSpawnPoint(level, chunk, surface, surfaceDistance)
                || !original.call(level, category, structures, generator, entry, surface, surfaceDistance)) return false;
        if (type == SnowcacheWeasels.TYPE.get() && !yagensMobs$hasNearbyRabbit(level, x, z)) return false;

        // The spawn filter and the final entity check must use the fallback position and distance.
        pos.setY(surface.getY());
        distanceForMob.set(surfaceDistance);
        return true;
    }

    @Unique
    private static BlockPos yagensMobs$surfacePosition(ServerLevel level, EntityType<?> type, BlockPos surface) {
        return SpawnPlacements.getPlacementType(type).adjustSpawnPosition(level, surface);
    }

    @Unique
    private static boolean yagensMobs$hasNearbyRabbit(ServerLevel level, double x, double z) {
        double radius = yagensMobs$RABBIT_RADIUS;
        // Proximity is horizontal. The spatial index queries loaded entity sections and stops at the first live rabbit.
        var bounds = new AABB(x - radius, level.getMinBuildHeight(), z - radius,
                x + radius, level.getMaxBuildHeight(), z + radius);
        var rabbits = new ArrayList<Rabbit>(1);
        level.getEntities(EntityType.RABBIT, bounds, rabbit -> {
            double dx = rabbit.getX() - x;
            double dz = rabbit.getZ() - z;
            return rabbit.isAlive() && dx * dx + dz * dz <= radius * radius;
        }, rabbits, 1);
        return !rabbits.isEmpty();
    }

    @WrapOperation(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;"
            + "Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;moveTo(DDDFF)V"))
    private static void yagensMobs$placeAtValidatedHeight(Mob mob, double x, double y, double z, float yaw, float pitch,
                                                         Operation<Void> original,
                                                         @Local BlockPos.MutableBlockPos validated) {
        if (yagensMobs$usesSurfaceFallback(mob.getType())) y = validated.getY();
        original.call(mob, x, y, z, yaw, pitch);
    }

    @Unique
    private static boolean yagensMobs$usesSurfaceFallback(EntityType<?> type) {
        return type == ModEntities.DESERT_SKATE.get() || type == SnowcacheWeasels.TYPE.get()
                || type == ModEntities.VELOCIPOD.get() || type == LumenButterflies.TYPE.get();
    }
}
