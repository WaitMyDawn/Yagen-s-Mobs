package yagen.waitmydawn.yagens_mobs.entity.weasel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

final class WeaselPostLinks extends SavedData {
    private static final Factory<WeaselPostLinks> FACTORY = new Factory<>(WeaselPostLinks::new, WeaselPostLinks::load, null);
    private final Map<Worker, Link> links = new HashMap<>();

    private record Worker(UUID owner, UUID weasel) {}
    record Link(BlockPos column, UUID stationId) {}

    static WeaselPostLinks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "yagens_mobs_weasel_posts");
    }

    @Nullable Link get(UUID owner, UUID weasel) {
        return links.get(new Worker(owner, weasel));
    }

    boolean bind(UUID owner, UUID weasel, BlockPos column, UUID stationId) {
        var next = new Link(column.immutable(), stationId);
        if (next.equals(links.put(new Worker(owner, weasel), next))) return false;
        setDirty();
        return true;
    }

    private static WeaselPostLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new WeaselPostLinks();
        for (Tag value : tag.getList("Links", Tag.TAG_COMPOUND)) {
            var item = (CompoundTag) value;
            if (item.hasUUID("Owner") && item.hasUUID("Weasel") && item.hasUUID("Station") && item.contains("Column", Tag.TAG_LONG)) {
                data.links.put(new Worker(item.getUUID("Owner"), item.getUUID("Weasel")),
                        new Link(BlockPos.of(item.getLong("Column")), item.getUUID("Station")));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var values = new ListTag();
        links.forEach((worker, link) -> {
            var value = new CompoundTag();
            value.putUUID("Owner", worker.owner());
            value.putUUID("Weasel", worker.weasel());
            value.putUUID("Station", link.stationId());
            value.putLong("Column", link.column().asLong());
            values.add(value);
        });
        tag.put("Links", values);
        return tag;
    }
}
