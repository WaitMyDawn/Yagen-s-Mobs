package yagen.waitmydawn.yagens_mobs.entity.peacock;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

public final class FanBreedingAdvancement {
    private static final int REQUIRED_SPECIES = 9;
    private static final AttachmentType<FanBreedingAdvancement> PROGRESS =
            AttachmentRegistry.create(Peacocks.id("fan_breeding"));
    private final List<Gust> attempts = new ArrayList<>();

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.overworld().getGameTime() % 20 == 0) server.getPlayerList().getPlayers().forEach(FanBreedingAdvancement::expire);
        });
    }

    static void recordGust(ServerLevel level, Player player, List<Animal> parents) {
        if (parents.size() < REQUIRED_SPECIES * 2 || !(player instanceof ServerPlayer serverPlayer)
                || !CreatureAdvancements.NINE_OFFSPRING.available(level)) return;

        Set<EntityType<?>> seen = new HashSet<>();
        Set<EntityType<?>> paired = new HashSet<>();
        Set<UUID> parentsHit = new HashSet<>();
        for (Animal parent : parents) {
            EntityType<?> species = speciesOf(parent);
            if (!seen.add(species)) paired.add(species);
            parentsHit.add(parent.getUUID());
        }
        if (paired.size() < REQUIRED_SPECIES) return;

        long now = level.getGameTime();
        var progress = serverPlayer.getAttachedOrCreate(PROGRESS, FanBreedingAdvancement::new);
        progress.removeExpired(now);
        progress.attempts.add(new Gust(level.dimension(), now + FeatherFan.MOOD_TICKS, parentsHit));
    }

    public static void onBreeding(ServerPlayer player, Animal parent, Animal partner) {
        var progress = player.getAttached(PROGRESS);
        if (progress == null || parent == partner || !stillInGust(parent, player) || !stillInGust(partner, player)) return;

        EntityType<?> species = speciesOf(parent);
        if (species != speciesOf(partner)) return;

        progress.removeExpired(parent.level().getGameTime());
        UUID first = parent.getUUID();
        UUID second = partner.getUUID();
        for (Gust gust : progress.attempts) {
            if (!gust.dimension.equals(parent.level().dimension())
                    || !gust.parents.contains(first) || !gust.parents.contains(second)) continue;
            gust.parents.remove(first);
            gust.parents.remove(second);
            if (gust.bred.add(species) && gust.bred.size() >= REQUIRED_SPECIES) {
                CreatureAdvancements.NINE_OFFSPRING.award(player);
                player.removeAttached(PROGRESS);
                return;
            }
        }
    }

    static void forgetParent(Animal animal) {
        ServerPlayer previous = animal.getLoveCause();
        if (previous == null) return;
        var progress = previous.getAttached(PROGRESS);
        if (progress == null) return;
        UUID id = animal.getUUID();
        progress.attempts.forEach(gust -> gust.parents.remove(id));
    }

    private static boolean stillInGust(Animal animal, ServerPlayer player) {
        // Feeding replaces the short fan window with vanilla's longer love timer.
        return animal.getLoveCause() == player && animal.isInLove() && animal.getInLoveTime() <= FeatherFan.MOOD_TICKS
                && animal.hasEffect(Peacocks.SPRING_MOOD);
    }

    private static void expire(ServerPlayer player) {
        var progress = player.getAttached(PROGRESS);
        if (progress == null) return;
        progress.removeExpired(player.level().getGameTime());
        if (progress.attempts.isEmpty()) player.removeAttached(PROGRESS);
    }

    private void removeExpired(long now) {
        attempts.removeIf(gust -> now >= gust.expiresAt);
    }

    private static EntityType<?> speciesOf(Animal animal) {
        EntityType<?> type = animal.getType();
        return type == EntityType.TRADER_LLAMA ? EntityType.LLAMA : type;
    }

    private static final class Gust {
        final ResourceKey<Level> dimension;
        final long expiresAt;
        final Set<UUID> parents;
        final Set<EntityType<?>> bred = new HashSet<>();

        Gust(ResourceKey<Level> dimension, long expiresAt, Set<UUID> parents) {
            this.dimension = dimension;
            this.expiresAt = expiresAt;
            this.parents = parents;
        }
    }
}
