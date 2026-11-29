package yagen.waitmydawn.yagens_mobs.entity.weasel;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;

final class WeaselPostPlatform {
    private WeaselPostPlatform() {}

    static boolean canPickFeathers(ServerLevel level, SnowcacheWeasel mob) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    static void addTravelTicket(ServerLevel level, TicketType<UUID> type, ChunkPos chunk, UUID worker) {
        level.getChunkSource().addRegionTicket(type, chunk, 2, worker);
    }

    static void releaseTravelTicket(ServerLevel level, TicketType<UUID> type, ChunkPos chunk, UUID worker) {
        level.getChunkSource().removeRegionTicket(type, chunk, 2, worker);
    }
}
