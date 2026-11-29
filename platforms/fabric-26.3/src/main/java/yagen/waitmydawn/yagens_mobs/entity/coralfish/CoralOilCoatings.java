package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class CoralOilCoatings extends SavedData {
    private static final String DATA_KEY = "yagens_mobs_coral_oil";
    private static final SavedDataType<CoralOilCoatings> STORAGE = new SavedDataType<>(
            Identifier.withDefaultNamespace(DATA_KEY), CoralOilCoatings::new,
            CompoundTag.CODEC.xmap(CoralOilCoatings::load, CoralOilCoatings::save), null);
    private final LongSet coated = new LongOpenHashSet();

    private CoralOilCoatings() {}

    public static CoralOilCoatings get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(STORAGE);
    }

    public boolean isCoated(BlockPos pos) {
        return coated.contains(pos.asLong());
    }

    void add(BlockPos pos) {
        if (coated.add(pos.asLong())) setDirty();
    }

    public void remove(BlockPos pos) {
        if (coated.remove(pos.asLong())) setDirty();
    }

    private static CoralOilCoatings load(CompoundTag tag) {
        var coatings = new CoralOilCoatings();
        tag.getLongArray("Positions").ifPresent(positions -> {
            for (long pos : positions) coatings.coated.add(pos);
        });
        return coatings;
    }

    private CompoundTag save() {
        var tag = new CompoundTag();
        tag.putLongArray("Positions", coated.toLongArray());
        return tag;
    }
}
