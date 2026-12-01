package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class KitchenPackets {
    private KitchenPackets() {}

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.playC2S().register(OrderItem.TYPE, OrderItem.CODEC);
        PayloadTypeRegistry.playS2C().register(Status.TYPE, Status.CODEC);
        PayloadTypeRegistry.playS2C().register(Choices.TYPE, Choices.CODEC);
        PayloadTypeRegistry.playS2C().register(Detail.TYPE, Detail.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> {
            var player = context.player();
            var kitchen = openKitchen(player, request.container());
            if (kitchen == null) return;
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
                    Identifier recipe = Identifier.tryParse(request.value());
                    if (recipe != null && KitchenRecipes.canOrder(player.level(), recipe)) kitchen.setOrder(recipe);
                }
                case Request.CLEAR -> kitchen.setOrder(null);
                case Request.CATALOG -> {
                    var choices = KitchenRecipes.choices(player.level());
                    for (int first = 0; first < choices.size(); first += 32) {
                        int end = Math.min(first + 32, choices.size());
                        ServerPlayNetworking.send(player, new Choices(request.container(), choices.subList(first, end), end == choices.size()));
                    }
                    if (choices.isEmpty()) ServerPlayNetworking.send(player, new Choices(request.container(), List.of(), true));
                }
                case Request.DETAIL -> {
                    Identifier recipe = Identifier.tryParse(request.value());
                    if (recipe == null) return;
                    var preview = KitchenRecipes.preview(player.level(), recipe);
                    if (preview != null) ServerPlayNetworking.send(player, new Detail(request.container(), preview));
                }
                default -> { }
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(OrderItem.TYPE, (request, context) -> {
            var player = context.player();
            var kitchen = openKitchen(player, request.container());
            if (kitchen == null || request.dish().isEmpty()) return;
            Identifier recipe = KitchenRecipes.orderFor(player.level(), request.dish(), kitchen.order());
            if (recipe != null) {
                kitchen.setOrder(recipe);
            } else {
                player.displayClientMessage(Component.translatable("screen.yagens_mobs.hearthclaw.drop_unavailable",
                        request.dish().getHoverName()), true);
            }
        });
    }

    private static @Nullable KitchenEntity openKitchen(ServerPlayer player, int container) {
        if (player.isSpectator() || player.containerMenu.containerId != container
                || !(player.containerMenu instanceof KitchenMenus.Page page)) return null;
        var kitchen = page.context().kitchen();
        return kitchen != null && kitchen.stillValid(player) && kitchen.canOpen(player) ? kitchen : null;
    }

    public record OrderItem(int container, ItemStack dish) implements CustomPacketPayload {
        static final Type<OrderItem> TYPE = new Type<>(HearthclawCrabs.id("hearthclaw_order_item"));
        static final StreamCodec<RegistryFriendlyByteBuf, OrderItem> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OrderItem::container, ItemStack.OPTIONAL_STREAM_CODEC, OrderItem::dish, OrderItem::new);

        @Override public Type<OrderItem> type() { return TYPE; }
    }

    public static void acceptStatus(Player player, Status status) {
        if (player.containerMenu.containerId == status.container()
                && player.containerMenu instanceof KitchenMenus.Page page) {
            page.context().accept(status.view());
        }
    }

    public record Request(int container, int operation, int number, String value) implements CustomPacketPayload {
        public static final int TURN = 0, TOGGLE = 1, LIMIT = 2, DISH = 3, CLEAR = 4, CATALOG = 5, DETAIL = 6;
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

    private static final StreamCodec<RegistryFriendlyByteBuf, KitchenRecipes.Choice> CHOICE = StreamCodec.composite(
            Identifier.STREAM_CODEC, KitchenRecipes.Choice::recipe, ItemStack.OPTIONAL_STREAM_CODEC, KitchenRecipes.Choice::dish,
            ByteBufCodecs.stringUtf8(32), KitchenRecipes.Choice::station,
            ByteBufCodecs.VAR_INT, KitchenRecipes.Choice::ingredientCount, KitchenRecipes.Choice::new);

    public record Choices(int container, List<KitchenRecipes.Choice> choices, boolean complete) implements CustomPacketPayload {
        public static final Type<Choices> TYPE = new Type<>(HearthclawCrabs.id("hearthclaw_choices"));
        static final StreamCodec<RegistryFriendlyByteBuf, Choices> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Choices::container, CHOICE.apply(ByteBufCodecs.list(32)), Choices::choices,
                ByteBufCodecs.BOOL, Choices::complete, Choices::new);
        @Override public Type<Choices> type() { return TYPE; }
    }

    public record Detail(int container, KitchenRecipes.Preview preview) implements CustomPacketPayload {
        public static final Type<Detail> TYPE = new Type<>(HearthclawCrabs.id("hearthclaw_preview"));
        private static final StreamCodec<RegistryFriendlyByteBuf, List<List<ItemStack>>> INPUTS =
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.apply(ByteBufCodecs.list(9));
        static final StreamCodec<RegistryFriendlyByteBuf, Detail> CODEC = StreamCodec.of(
                (buffer, data) -> {
                    buffer.writeVarInt(data.container());
                    var preview = data.preview();
                    CHOICE.encode(buffer, preview.choice());
                    buffer.writeByte(preview.columns());
                    buffer.writeByte(preview.rows());
                    buffer.writeBoolean(preview.shapeless());
                    INPUTS.encode(buffer, preview.inputs());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, preview.serving());
                },
                buffer -> {
                    int container = buffer.readVarInt();
                    var choice = CHOICE.decode(buffer);
                    var preview = new KitchenRecipes.Preview(choice, buffer.readUnsignedByte(), buffer.readUnsignedByte(),
                            buffer.readBoolean(), INPUTS.decode(buffer), ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
                    return new Detail(container, preview);
                });
        @Override public Type<Detail> type() { return TYPE; }
    }
}
