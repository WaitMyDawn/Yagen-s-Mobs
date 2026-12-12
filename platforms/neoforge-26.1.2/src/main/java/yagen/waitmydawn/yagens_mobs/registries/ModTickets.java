package yagen.waitmydawn.yagens_mobs.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.TicketType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public final class ModTickets {
    private static final DeferredRegister<TicketType> TYPES = DeferredRegister.create(Registries.TICKET_TYPE, ModIdentity.ID);

    public static final DeferredHolder<TicketType, TicketType> WEASEL_TRAVEL = timed("weasel_post_travel", 60);
    public static final DeferredHolder<TicketType, TicketType> WEASEL_PROBE = timed("weasel_post_probe", 40);
    public static final DeferredHolder<TicketType, TicketType> COMPANION_RECALL = timed("companion_recall", 100);

    private ModTickets() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    private static DeferredHolder<TicketType, TicketType> timed(String id, long timeout) {
        return TYPES.register(id, () -> new TicketType(timeout, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION
                | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    }
}
