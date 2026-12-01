package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

public final class KitchenAwards {
    public interface Stewardship {
        @Nullable UUID steward();
        void assignInitialSteward(UUID player);
    }

    private KitchenAwards() {}

    public static @Nullable UUID steward(@Nullable BlockEntity kitchen) {
        return kitchen instanceof Stewardship record ? record.steward() : null;
    }

    static void assignInitialSteward(BlockEntity entity, UUID owner) {
        if (entity instanceof Stewardship kitchen) kitchen.assignInitialSteward(owner);
    }

    static final class BatchBoost {
        private final Set<UUID> owners = new HashSet<>();

        void contributed(@Nullable UUID owner) {
            if (owner != null) owners.add(owner);
        }
    }

    static void served(ServerLevel level, @Nullable UUID steward, Set<UUID> weasels, @Nullable BatchBoost boost) {
        if (steward != null) CreatureAdvancements.PLATED_DISH.award(level, steward);
        if (weasels.isEmpty() || boost == null) return;
        var team = new HashSet<>(weasels);
        team.addAll(boost.owners);
        if (steward != null) team.add(steward);
        team.forEach(player -> CreatureAdvancements.FULL_SERVICE.award(level, player));
    }

    static final class ChefTraining {
        private static final String KEY = "KitchenTraining";
        private static final int REQUIRED_BATCHES = 32;
        private final Map<UUID, Integer> batches = new HashMap<>();

        void produced(ServerLevel level, @Nullable UUID steward, boolean reachedMasterStage) {
            if (!CreatureAdvancements.CHEF_MASTER.available(level)) return;
            if (steward != null && batches.getOrDefault(steward, 0) < REQUIRED_BATCHES)
                batches.merge(steward, 1, Integer::sum);
            if (reachedMasterStage) {
                batches.forEach((owner, count) -> {
                    if (count >= REQUIRED_BATCHES) CreatureAdvancements.CHEF_MASTER.award(level, owner);
                });
                batches.clear();
            }
        }

        void save(CompoundTag tag) {
            if (batches.isEmpty()) return;
            var contribution = new CompoundTag();
            batches.forEach((owner, count) -> contribution.putInt(owner.toString(), count));
            tag.put(KEY, contribution);
        }

        void load(CompoundTag tag, boolean mastered) {
            batches.clear();
            if (mastered) return;
            var contribution = tag.getCompoundOrEmpty(KEY);
            for (String key : contribution.keySet()) {
                int value = contribution.getIntOr(key, 0);
                if (value <= 0) continue;
                try {
                    batches.put(UUID.fromString(key), Math.min(value, REQUIRED_BATCHES));
                } catch (IllegalArgumentException ignored) {
                    // A malformed owner identifier does not invalidate the crab's training.
                }
            }
        }
    }
}
