package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class CoralOilCoatings extends SavedData {
    private static final String DATA_KEY = "yagens_mobs_coral_oil";
    private final LongSet coated = new LongOpenHashSet();

    private CoralOilCoatings() {}

    public static CoralOilCoatings get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CoralOilCoatings::load, CoralOilCoatings::new, DATA_KEY);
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
        for (long pos : tag.getLongArray("Positions")) coatings.coated.add(pos);
        return coatings;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Positions", coated.toLongArray());
        return tag;
    }
}
