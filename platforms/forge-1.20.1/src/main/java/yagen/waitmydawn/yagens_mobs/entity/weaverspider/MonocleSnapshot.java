package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.client.WeaverMonocleView;

public record MonocleSnapshot(List<Component> pages) {
    private static final int MAX_PAGES = 256;
    private static final int ENTRIES_PER_PAGE = 4;
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            WeaverSpiders.id("weaver_spider_stock"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    static void register() {
        CHANNEL.messageBuilder(MonocleSnapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MonocleSnapshot::encode).decoder(MonocleSnapshot::decode)
                .consumerMainThread((payload, context) ->
                        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WeaverMonocleView.open(payload.pages())))
                .add();
    }

    private void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(pages.size());
        for (Component page : pages) buffer.writeComponent(page);
    }

    private static MonocleSnapshot decode(FriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        if (size < 0 || size > MAX_PAGES) throw new IllegalArgumentException("Invalid Weaver Spider stock page count");
        List<Component> pages = new ArrayList<>(size);
        for (int i = 0; i < size; i++) pages.add(buffer.readComponent());
        return new MonocleSnapshot(List.copyOf(pages));
    }

    static void send(ServerPlayer player, WeaverSpider spider) {
        var entries = spider.points().entrySet().stream()
                .sorted(Map.Entry.<ResourceLocation, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .toList();
        List<Component> pages = new ArrayList<>();
        var page = Component.empty().append(spider.getDisplayName().copy().withStyle(ChatFormatting.BOLD)).append("\n");
        var specialist = spider.specialist();
        if (specialist != null) {
            var label = spider.enchantment(specialist).map(enchantment -> Component.translatable(enchantment.getDescriptionId()))
                    .orElseGet(() -> Component.literal(specialist.toString()));
            page.append(Component.translatable("weaver_spider.monocle.specialist", label).withStyle(ChatFormatting.DARK_PURPLE))
                    .append("\n");
        }
        if (entries.isEmpty()) page.append(Component.translatable("weaver_spider.monocle.empty"));
        int shown = Math.min(entries.size(), (MAX_PAGES - 1) * ENTRIES_PER_PAGE + 3);
        for (int i = 0; i < shown; i++) {
            if (i == 3 || i > 3 && (i - 3) % ENTRIES_PER_PAGE == 0) {
                pages.add(page);
                page = Component.empty();
            }
            var entry = entries.get(i);
            var enchant = spider.enchantment(entry.getKey());
            var label = enchant.map(enchantment -> Component.translatable(enchantment.getDescriptionId()))
                    .orElseGet(() -> Component.literal(entry.getKey().toString()));
            page.append(Component.translatable("weaver_spider.monocle.points", label, entry.getValue())).append("\n");
            if (enchant.isPresent()) {
                var value = enchant.orElseThrow();
                int best = EnchantmentStock.bestLevel(entry.getValue(), value.getMaxLevel());
                if (best > 0) page.append(Component.translatable("weaver_spider.monocle.maximum", value.getFullname(best))
                        .withStyle(ChatFormatting.DARK_GRAY)).append("\n");
            }
        }
        if (entries.size() > shown) page.append(Component.translatable("weaver_spider.monocle.more", entries.size() - shown));
        pages.add(page);
        var baits = spider.activeBaits();
        if (!baits.isEmpty() && pages.size() < MAX_PAGES) {
            var effects = Component.empty().append(Component.translatable("weaver_spider.bait.active").withStyle(ChatFormatting.BOLD)).append("\n\n");
            if (baits.getBoolean("Unbinding")) effects.append(Component.translatable("item.yagens_mobs.unbinding_thread_bait")).append("\n");
            if (baits.getBoolean("Reserve")) effects.append(Component.translatable("item.yagens_mobs.reserve_thread_bait")).append("\n");
            if (baits.getBoolean("DoubleWeave")) effects.append(Component.translatable("item.yagens_mobs.double_weave_thread_bait")).append("\n");
            int bonus = baits.getInt("Breakthrough");
            if (bonus > 0) effects.append(Component.translatable("weaver_spider.bait.active_breakthrough", bonus));
            pages.add(effects);
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MonocleSnapshot(List.copyOf(pages)));
    }

}
