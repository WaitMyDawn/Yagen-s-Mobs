package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class CoralOilCoatings extends SavedData {
    private static final String DATA_KEY = "yagens_mobs_coral_oil";
    private static final Factory<CoralOilCoatings> FACTORY = new Factory<>(
            CoralOilCoatings::new, CoralOilCoatings::load, null);
    private final LongSet coated = new LongOpenHashSet();

    private CoralOilCoatings() {}

    public static CoralOilCoatings get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_KEY);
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

    private static CoralOilCoatings load(CompoundTag tag, HolderLookup.Provider registries) {
        var coatings = new CoralOilCoatings();
        for (long pos : tag.getLongArray("Positions")) coatings.coated.add(pos);
        return coatings;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Positions", coated.toLongArray());
        return tag;
    }
}
