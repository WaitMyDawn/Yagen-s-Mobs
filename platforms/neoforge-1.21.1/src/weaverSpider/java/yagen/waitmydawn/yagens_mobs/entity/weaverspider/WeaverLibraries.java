package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yagen.waitmydawn.yagens_mobs.config.ServerConfigs;

final class WeaverLibraries extends SavedData {
    private static final String DATA_KEY = "yagens_mobs_weaver_libraries";
    private static final Factory<WeaverLibraries> FACTORY =
            new Factory<>(WeaverLibraries::new, WeaverLibraries::load, null);
    private final LongSet populated = new LongOpenHashSet();
    private final Long2LongOpenHashMap retryAt = new Long2LongOpenHashMap();

    private WeaverLibraries() {}

    static void visit(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0
                || !player.isAlive() || player.isSpectator()) return;
        var level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || !ServerConfigs.WEAVER_SPIDER.canSpawn()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;

        BlockPos pos = player.blockPosition();
        var stronghold = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.STRONGHOLD);
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (stronghold == null || chunk == null || chunk.getReferencesForStructure(stronghold).isEmpty()) return;
        var start = level.structureManager().getStructureWithPieceAt(pos, stronghold);
        if (!start.isValid()) return;

        for (var piece : start.getPieces()) {
            var room = piece.getBoundingBox();
            if (piece.getType() != StructurePieceType.STRONGHOLD_LIBRARY || !room.isInside(pos)) continue;
            var visits = level.getDataStorage().computeIfAbsent(FACTORY, DATA_KEY);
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
        var type = WeaverSpiders.TYPE.get();
        if (!level.hasChunkAt(pos) || !level.isEmptyBlock(pos) || !SpawnPlacements.isSpawnPositionOk(type, level, pos)
                || !SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.STRUCTURE, pos, level.random)) return false;
        var bounds = type.getSpawnAABB(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        if (!level.getWorldBorder().isWithinBounds(bounds) || !level.noBlockCollision(null, bounds)
                || !level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity.isAlive() && !entity.isSpectator()).isEmpty())
            return false;

        // The library's initial residents are a fixed encounter outside the natural spawning budget.
        var spider = type.create(level, Mob::setPersistenceRequired, pos, MobSpawnType.STRUCTURE, false, false);
        return spider != null && level.addFreshEntity(spider);
    }

    private static WeaverLibraries load(CompoundTag tag, HolderLookup.Provider registries) {
        var visits = new WeaverLibraries();
        for (long room : tag.getLongArray("PopulatedLibraries")) visits.populated.add(room);
        return visits;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("PopulatedLibraries", populated.toLongArray());
        return tag;
    }
}
