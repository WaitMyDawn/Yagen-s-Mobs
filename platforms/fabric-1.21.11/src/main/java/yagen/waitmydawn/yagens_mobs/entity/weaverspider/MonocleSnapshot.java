package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public record MonocleSnapshot(List<Component> pages) implements CustomPacketPayload {
    public static final Type<MonocleSnapshot> TYPE = new Type<>(WeaverSpiders.id("weaver_spider_stock"));
    private static final int MAX_PAGES = 256;
    private static final int ENTRIES_PER_PAGE = 4;
    private static final StreamCodec<RegistryFriendlyByteBuf, MonocleSnapshot> CODEC =
            ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_PAGES))
                    .map(MonocleSnapshot::new, MonocleSnapshot::pages);

    static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
    }

    static void send(ServerPlayer player, WeaverSpider spider) {
        var entries = spider.points().entrySet().stream()
                .sorted(Map.Entry.<Identifier, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .toList();
        List<Component> pages = new ArrayList<>();
        var page = Component.empty().append(spider.getDisplayName().copy().withStyle(ChatFormatting.BOLD)).append("\n");
        var specialist = spider.specialist();
        if (specialist != null) {
            var label = spider.enchantment(specialist).map(Holder::value).map(Enchantment::description)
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
            var label = enchant.map(Holder::value).map(Enchantment::description)
                    .orElseGet(() -> Component.literal(entry.getKey().toString()));
            page.append(Component.translatable("weaver_spider.monocle.points", label, entry.getValue())).append("\n");
            if (enchant.isPresent()) {
                var holder = enchant.orElseThrow();
                int best = EnchantmentStock.bestLevel(entry.getValue(), holder.value().getMaxLevel());
                if (best > 0) page.append(Component.translatable("weaver_spider.monocle.maximum", Enchantment.getFullname(holder, best))
                        .withStyle(ChatFormatting.DARK_GRAY)).append("\n");
            }
        }
        if (entries.size() > shown) page.append(Component.translatable("weaver_spider.monocle.more", entries.size() - shown));
        pages.add(page);
        var baits = spider.activeBaits();
        if (!baits.isEmpty() && pages.size() < MAX_PAGES) {
            var effects = Component.empty().append(Component.translatable("weaver_spider.bait.active").withStyle(ChatFormatting.BOLD)).append("\n\n");
            if (baits.getBooleanOr("Unbinding", false)) effects.append(Component.translatable("item.yagens_mobs.unbinding_thread_bait")).append("\n");
            if (baits.getBooleanOr("Reserve", false)) effects.append(Component.translatable("item.yagens_mobs.reserve_thread_bait")).append("\n");
            if (baits.getBooleanOr("DoubleWeave", false)) effects.append(Component.translatable("item.yagens_mobs.double_weave_thread_bait")).append("\n");
            int bonus = baits.getIntOr("Breakthrough", 0);
            if (bonus > 0) effects.append(Component.translatable("weaver_spider.bait.active_breakthrough", bonus));
            pages.add(effects);
        }
        if (ServerPlayNetworking.canSend(player, TYPE)) ServerPlayNetworking.send(player, new MonocleSnapshot(List.copyOf(pages)));
    }

    @Override
    public Type<MonocleSnapshot> type() {
        return TYPE;
    }
}
