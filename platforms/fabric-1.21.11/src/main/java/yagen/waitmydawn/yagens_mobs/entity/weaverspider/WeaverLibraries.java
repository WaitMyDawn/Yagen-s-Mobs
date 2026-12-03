package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

final class WeaverLibraries extends SavedData {
    private static final String DATA_KEY = "yagens_mobs_weaver_libraries";
    private static final Codec<WeaverLibraries> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG_STREAM.optionalFieldOf("PopulatedLibraries")
                    .forGetter(data -> java.util.Optional.of(java.util.Arrays.stream(data.populated.toLongArray())))
    ).apply(instance, rooms -> {
        var visits = new WeaverLibraries();
        rooms.ifPresent(positions -> positions.forEach(visits.populated::add));
        return visits;
    }));
    private static final SavedDataType<WeaverLibraries> STORAGE = new SavedDataType<>(DATA_KEY, WeaverLibraries::new, CODEC, null);
    private final LongSet populated = new LongOpenHashSet();
    private final Long2LongOpenHashMap retryAt = new Long2LongOpenHashMap();

    private WeaverLibraries() {}

    static void visit(ServerPlayer player) {
        if (player.tickCount % 5 != 0
                || !player.isAlive() || player.isSpectator()) return;
        var level = player.level();
        if (level.dimension() != Level.OVERWORLD || !ServerConfigs.WEAVER_SPIDER.canSpawn()
                || !level.getGameRules().get(GameRules.SPAWN_MOBS)) return;

        BlockPos pos = player.blockPosition();
        var stronghold = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(BuiltinStructures.STRONGHOLD).map(holder -> holder.value()).orElse(null);
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (stronghold == null || chunk == null || chunk.getReferencesForStructure(stronghold).isEmpty()) return;
        var start = level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(BuiltinStructures.STRONGHOLD));
        if (!start.isValid()) return;

        for (var piece : start.getPieces()) {
            var room = piece.getBoundingBox();
            if (piece.getType() != StructurePieceType.STRONGHOLD_LIBRARY || !room.isInside(pos)) continue;
            var visits = level.getDataStorage().computeIfAbsent(STORAGE);
            long key = BlockPos.asLong(room.minX(), room.minY(), room.minZ());
            long now = level.getGameTime();
            if (visits.populated.contains(key) || now < visits.retryAt.get(key)) return;
            if (populate(level, room, pos)) {
                visits.populated.add(key);
                visits.retryAt.remove(key);
                visits.setDirty();
            } else {
                // An obstructed room stays eligible. Throttle rescans while players remain inside.
                visits.retryAt.values().removeIf(expiry -> expiry <= now);
                visits.retryAt.put(key, now + 100);
            }
            return;
        }
    }

    private static boolean populate(ServerLevel level, BoundingBox room, BlockPos visitor) {
        var settings = ServerConfigs.WEAVER_SPIDER;
        int min = settings.minGroupSize().get();
        int remaining = min + level.random.nextInt(settings.maxGroupCount() - min + 1);
        int planned = remaining;
        for (var pos : BlockPos.withinManhattan(visitor, room.getXSpan() - 1, room.getYSpan() - 1, room.getZSpan() - 1)) {
            if (room.isInside(pos) && spawnResident(level, pos) && --remaining == 0) break;
        }
        return remaining < planned;
    }

    private static boolean spawnResident(ServerLevel level, BlockPos pos) {
        var type = WeaverSpiders.TYPE;
        if (!level.hasChunkAt(pos) || !level.isEmptyBlock(pos) || !SpawnPlacements.isSpawnPositionOk(type, level, pos)
                || !SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.STRUCTURE, pos, level.random)) return false;
        var bounds = type.getSpawnAABB(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noBlockCollision(null, bounds)
                || !level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity.isAlive() && !entity.isSpectator()).isEmpty())
            return false;

        // The library's initial residents are a fixed encounter outside the natural spawning budget.
        var spider = type.create(level, Mob::setPersistenceRequired, pos, EntitySpawnReason.STRUCTURE, false, false);
        return spider != null && level.addFreshEntity(spider);
    }

}
