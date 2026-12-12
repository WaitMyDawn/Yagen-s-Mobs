package yagen.waitmydawn.yagens_mobs.compat;

import com.mojang.serialization.Codec;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class NativeSavedData {
    private NativeSavedData() {}

    public static <T extends SavedData> SavedDataType<T> type(String key, Supplier<T> constructor, Codec<T> codec) {
        return new SavedDataType<>(Identifier.withDefaultNamespace(key), constructor, codec);
    }

    public static <T extends SavedData> SavedDataType<T> type(String key, Supplier<T> constructor,
            BiFunction<CompoundTag, HolderLookup.Provider, T> read, Writer<T> write) {
        // Default-namespace keys preserve the original data filenames during world upgrades.
        return new SavedDataType<>(Identifier.withDefaultNamespace(key), level -> constructor.get(), level -> {
            var registries = level.registryAccess();
            return CompoundTag.CODEC.xmap(tag -> read.apply(tag, registries),
                    data -> write.save(data, new CompoundTag(), registries));
        });
    }

    @FunctionalInterface
    public interface Writer<T> {
        CompoundTag save(T data, CompoundTag tag, HolderLookup.Provider registries);
    }
}
