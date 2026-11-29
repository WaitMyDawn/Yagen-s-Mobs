package yagen.waitmydawn.yagens_mobs.core;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class SpawnSettingsMigration {
    private SpawnSettingsMigration() {
    }

    public static boolean migrate(Function<String, Object> read, BiConsumer<String, Number> write,
                                  Consumer<String> remove) {
        boolean changed = false;
        for (var spawn : SpawnDefaults.values()) {
            String prefix = "spawns." + spawn.path() + ".";
            int oldDefault = switch (spawn) {
                case DESERT_SKATE -> 2;
                case SLUMBER_SNAIL -> 8;
                default -> -1;
            };
            if (oldDefault >= 0 && read.apply(prefix + "enabled") != null
                    && Integer.valueOf(oldDefault).equals(read.apply(prefix + "weight"))) {
                write.accept(prefix + "weight", spawn.weight());
            }
            changed |= migrateFlag(prefix, "weight", 0, read, write, remove);
        }
        changed |= migrateFlag("spawns.salvage_ray.", "nestChance", 0.0, read, write, remove);
        return changed;
    }

    private static boolean migrateFlag(String prefix, String amountKey, Number zero, Function<String, Object> read,
                                       BiConsumer<String, Number> write, Consumer<String> remove) {
        String enabledKey = prefix + "enabled";
        Object enabled = read.apply(enabledKey);
        if (enabled == null) return false;
        if (Boolean.FALSE.equals(enabled)) write.accept(prefix + amountKey, zero);
        remove.accept(enabledKey);
        return true;
    }
}
