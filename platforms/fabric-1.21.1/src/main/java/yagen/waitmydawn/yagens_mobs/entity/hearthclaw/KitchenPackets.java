package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.entity.player.Player;

public final class KitchenPackets {
    private KitchenPackets() {}

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Status.TYPE, Status.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> {
            ServerPlayer player = context.player();
            if (player.isSpectator()
                    || player.containerMenu.containerId != request.container()
                    || !(player.containerMenu instanceof KitchenMenus.Page page)) return;
            KitchenEntity kitchen = page.context().kitchen();
            if (kitchen == null || !kitchen.stillValid(player) || !kitchen.canOpen(player)) return;
            switch (request.operation()) {
                case Request.TURN -> {
                    if (KitchenMenus.pageAvailable(request.number())) {
                        kitchen.openPage(player, request.number());
                    }
                }
                case Request.TOGGLE -> {
                    kitchen.toggleBusiness();
                    if (kitchen.isOpen()) KitchenAwards.assignInitialSteward(kitchen, player.getUUID());
                }
                case Request.LIMIT -> kitchen.setLimit(request.number());
                case Request.DISH -> {
                    ResourceLocation recipe = ResourceLocation.tryParse(request.value());
                    if (recipe != null && KitchenRecipes.canOrder(player.level(), recipe)) kitchen.setOrder(recipe);
                }
                case Request.CLEAR -> kitchen.setOrder(null);
                default -> { }
            }
        });
    }

    public static void apply(Status status, Player player) {
        if (player.containerMenu.containerId == status.container() && player.containerMenu instanceof KitchenMenus.Page page) {
            page.context().accept(status.view());
        }
    }

    public record Request(int container, int operation, int number, String value) implements CustomPacketPayload {
        public static final int TURN = 0, TOGGLE = 1, LIMIT = 2, DISH = 3, CLEAR = 4;
        static final Type<Request> TYPE = new Type<>(HearthclawCrabs.id("hearthclaw_request"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Request::container, ByteBufCodecs.VAR_INT, Request::operation,
                ByteBufCodecs.VAR_INT, Request::number, ByteBufCodecs.stringUtf8(256), Request::value, Request::new);

        @Override public Type<Request> type() { return TYPE; }
    }

    public record Status(int container, KitchenMenus.View view) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(HearthclawCrabs.id("hearthclaw_status"));
        static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.of(
                (buffer, data) -> { buffer.writeVarInt(data.container()); data.view().write(buffer); },
                buffer -> new Status(buffer.readVarInt(), KitchenMenus.View.read(buffer)));

        @Override public Type<Status> type() { return TYPE; }
    }
}
