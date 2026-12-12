package yagen.waitmydawn.yagens_mobs.entity.weasel;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.EventHooks;
import yagen.waitmydawn.yagens_mobs.registries.ModTickets;

final class WeaselPostPlatform {
    private WeaselPostPlatform() {}

    static boolean canPickFeathers(ServerLevel level, SnowcacheWeasel mob) {
        return EventHooks.canEntityGrief(level, mob);
    }

    static void addTravelTicket(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource().addTicketWithRadius(ModTickets.WEASEL_TRAVEL.get(), chunk, 2);
    }
}
