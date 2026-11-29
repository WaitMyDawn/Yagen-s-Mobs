package yagen.waitmydawn.yagens_mobs.entity.weasel;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.EventHooks;

final class WeaselPostPlatform {
    private WeaselPostPlatform() {}

    static boolean canPickFeathers(ServerLevel level, SnowcacheWeasel mob) {
        return EventHooks.canEntityGrief(level, mob);
    }

    static void addTravelTicket(ServerLevel level, TicketType<UUID> type, ChunkPos chunk, UUID worker) {
        level.getChunkSource().addRegionTicket(type, chunk, 2, worker, true);
    }

    static void releaseTravelTicket(ServerLevel level, TicketType<UUID> type, ChunkPos chunk, UUID worker) {
        level.getChunkSource().removeRegionTicket(type, chunk, 2, worker, true);
    }
}
