package yagen.waitmydawn.yagens_mobs.advancement;

import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

public enum CreatureAdvancements {
    POST_MAIL("post_mail"), ROCK_SILK("rock_silk"), BUBBLE_DIVER("bubble_diver"),
    SKY_RIDER("sky_rider"), BUTTERFLY_XP("butterfly_xp"), ISLAND_ROUTE("island_route"),
    WEASEL_SORT("weasel_sort"), KAVAT_HATCH("kavat_hatch"), COLLECTOR_TRADE("collector_trade"),
    SPORE_BOTTLE("spore_bottle"), REEF_BLOOM("reef_bloom"), CRAB_MEAL("crab_meal"),
    KAVAT_SWARM("kavat_swarm"), WEASEL_MAIL("weasel_mail"), KITCHEN_TEAM("kitchen_team"),
    KAVAT_REVIVE("kavat_revive"), PLATED_DISH("plated_dish"), CHEF_MASTER("chef_master"),
    NINE_DISHES("nine_dishes"), FULL_SERVICE("full_service"), FULL_CHEST("full_chest"),
    SILK_TRAVERSE("silk_traverse"), REEF_COLLECTION("reef_collection"), SLEEPY_CHEF("sleepy_chef"),
    VOID_ESCAPE("void_escape"), RAINBOW_BLOODLINE("rainbow_bloodline"), SHIELD_DEBT("shield_debt"),
    FLAT_ARROW("flat_arrow"), SLIME_BROOD("slime_brood"), BLADDER_DIVE("bladder_dive"),
    NINE_OFFSPRING("nine_offspring", "peacock");

    private static final String CRITERION = "completed";
    private static final String COLLECTOR_GIFT = ModIdentity.ID + ".collector_gift.";
    private final String key;
    private final ResourceLocation id;

    CreatureAdvancements(String key) {
        this(key, "creatures");
    }

    CreatureAdvancements(String key, String group) {
        this.key = key;
        id = ResourceLocation.fromNamespaceAndPath(ModIdentity.ID, group + "/" + key);
    }

    public boolean available(ServerLevel level) {
        return level.getServer().getAdvancements().get(id) != null;
    }

    public void award(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            var advancement = serverPlayer.serverLevel().getServer().getAdvancements().get(id);
            if (advancement != null) award(serverPlayer, advancement, CRITERION);
        }
    }

    public void award(ServerLevel level, UUID owner) {
        award(level, owner, CRITERION);
    }

    public void award(ServerLevel level, UUID owner, String criterion) {
        var advancement = level.getServer().getAdvancements().get(id);
        if (advancement == null || !advancement.value().criteria().containsKey(criterion)) return;
        var player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) award(player, advancement, criterion);
        else Inbox.get(level).add(owner, inboxKey(criterion));
    }

    private String inboxKey(String criterion) {
        // The original single-criterion records use the bare key.
        return CRITERION.equals(criterion) ? key : key + "/" + criterion;
    }

    private static void award(ServerPlayer player, AdvancementHolder advancement, String criterion) {
        if (!player.getAdvancements().getOrStartProgress(advancement).isDone()) {
            player.getAdvancements().award(advancement, criterion);
        }
    }

    public static void markCollectorGift(ItemEntity gift, ServerLevel level, UUID recipient) {
        if (COLLECTOR_TRADE.available(level)) gift.addTag(COLLECTOR_GIFT + recipient);
    }

    public static void pickUpCollectorGift(Player player, ItemEntity gift) {
        String mark = COLLECTOR_GIFT + player.getUUID();
        if (gift.removeTag(mark)) COLLECTOR_TRADE.award(player);
    }

    public static void deliverPending(ServerPlayer player) {
        Inbox inbox = Inbox.get(player.serverLevel());
        String owner = player.getStringUUID();
        if (!inbox.pending.contains(owner, Tag.TAG_COMPOUND)) return;
        var entries = inbox.pending.getCompound(owner);
        for (CreatureAdvancements achievement : values()) {
            var holder = player.serverLevel().getServer().getAdvancements().get(achievement.id);
            if (holder == null) continue;
            for (String criterion : holder.value().criteria().keySet()) {
                String entry = achievement.inboxKey(criterion);
                if (entries.getBoolean(entry)) {
                    award(player, holder, criterion);
                    entries.remove(entry);
                }
            }
        }
        if (entries.isEmpty()) inbox.pending.remove(owner);
        inbox.setDirty();
    }

    private static final class Inbox extends SavedData {
        private static final Factory<Inbox> FACTORY =
                new Factory<>(() -> new Inbox(new CompoundTag()), (tag, lookup) -> new Inbox(tag), null);
        private final CompoundTag pending;

        private Inbox(CompoundTag pending) {
            this.pending = pending;
        }

        static Inbox get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "yagens_mobs_creature_progress");
        }

        void add(UUID owner, String key) {
            String id = owner.toString();
            var entries = pending.getCompound(id);
            if (entries.getBoolean(key)) return;
            entries.putBoolean(key, true);
            pending.put(id, entries);
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            return pending.copy();
        }
    }
}
