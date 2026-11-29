package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class CoralOilCoatings extends SavedData {
    private static final Codec<CoralOilCoatings> CODEC = Codec.LONG_STREAM.fieldOf("Positions").codec()
            .xmap(positions -> new CoralOilCoatings(new LongOpenHashSet(positions.toArray())),
                    coatings -> coatings.coated.longStream());
    private static final SavedDataType<CoralOilCoatings> STORAGE = new SavedDataType<>("yagens_mobs_coral_oil",
            () -> new CoralOilCoatings(new LongOpenHashSet()), CODEC, null);
    private final LongSet coated;

    private CoralOilCoatings(LongSet coated) {
        this.coated = coated;
    }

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
}
