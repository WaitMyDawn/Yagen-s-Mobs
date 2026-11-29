package yagen.waitmydawn.yagens_mobs.entity.weasel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.compat.SaveTag;

final class WeaselPostLinks extends SavedData {
    private static final SavedDataType<WeaselPostLinks> STORAGE = WeaselPlatform.savedDataType(
            "yagens_mobs_weasel_posts", WeaselPostLinks::new,
            CompoundTag.CODEC.xmap(WeaselPostLinks::load, WeaselPostLinks::save));
    private final Map<Worker, Link> links = new HashMap<>();

    private record Worker(UUID owner, UUID weasel) {}
    record Link(BlockPos column, UUID stationId) {}

    static WeaselPostLinks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(STORAGE);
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

    private static WeaselPostLinks load(CompoundTag tag) {
        var data = new WeaselPostLinks();
        for (Tag value : tag.getListOrEmpty("Links")) {
            if (!(value instanceof CompoundTag item)) continue;
            var owner = SaveTag.id(item, "Owner");
            var weasel = SaveTag.id(item, "Weasel");
            var station = SaveTag.id(item, "Station");
            var column = item.getLong("Column");
            if (owner.isPresent() && weasel.isPresent() && station.isPresent() && column.isPresent()) {
                data.links.put(new Worker(owner.get(), weasel.get()), new Link(BlockPos.of(column.get()), station.get()));
            }
        }
        return data;
    }

    private CompoundTag save() {
        var tag = new CompoundTag();
        var values = new ListTag();
        links.forEach((worker, link) -> {
            var value = new CompoundTag();
            SaveTag.putId(value, "Owner", worker.owner());
            SaveTag.putId(value, "Weasel", worker.weasel());
            SaveTag.putId(value, "Station", link.stationId());
            value.putLong("Column", link.column().asLong());
            values.add(value);
        });
        tag.put("Links", values);
        return tag;
    }
}
