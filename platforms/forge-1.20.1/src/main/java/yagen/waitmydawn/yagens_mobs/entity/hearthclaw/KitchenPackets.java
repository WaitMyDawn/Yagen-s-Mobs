package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client.KitchenControls;

public final class KitchenPackets {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(HearthclawCrabs.id("hearthclaw"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private KitchenPackets() {}

    static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::write).decoder(Request::read)
                .consumerMainThread((request, context) -> handle(request, context.get().getSender())).add();
        CHANNEL.messageBuilder(Status.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Status::write).decoder(Status::read)
                .consumerMainThread((status, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> KitchenControls.accept(status))).add();
    }

    public static void send(Request packet) {
        CHANNEL.sendToServer(packet);
    }

    static void send(ServerPlayer player, Status packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    private static void handle(Request request, ServerPlayer player) {
        if (player == null || player.isSpectator() || player.containerMenu.containerId != request.container()
                || !(player.containerMenu instanceof KitchenMenus.Page page)) return;
        KitchenEntity kitchen = page.context().kitchen();
        if (kitchen == null || !kitchen.stillValid(player) || !kitchen.canOpen(player)) return;
        switch (request.operation()) {
            case Request.TURN -> {
                if (KitchenMenus.pageAvailable(request.number())) kitchen.openPage(player, request.number());
            }
            case Request.TOGGLE -> {
                kitchen.toggleBusiness();
                if (kitchen.isOpen()) kitchen.assignInitialSteward(player.getUUID());
            }
            case Request.LIMIT -> kitchen.setLimit(request.number());
            case Request.DISH -> {
                ResourceLocation recipe = ResourceLocation.tryParse(request.value());
                if (recipe != null && KitchenRecipes.canOrder(player.level(), recipe)) kitchen.setOrder(recipe);
            }
            case Request.CLEAR -> kitchen.setOrder(null);
            default -> { }
        }
    }

    public record Request(int container, int operation, int number, String value) {
        public static final int TURN = 0, TOGGLE = 1, LIMIT = 2, DISH = 3, CLEAR = 4;

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(container);
            buffer.writeVarInt(operation);
            buffer.writeVarInt(number);
            buffer.writeUtf(value, 256);
        }

        static Request read(FriendlyByteBuf buffer) {
            return new Request(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(256));
        }
    }

    public record Status(int container, KitchenMenus.View view) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(container);
            view.write(buffer);
        }

        static Status read(FriendlyByteBuf buffer) {
            return new Status(buffer.readVarInt(), KitchenMenus.View.read(buffer));
        }
    }
}

