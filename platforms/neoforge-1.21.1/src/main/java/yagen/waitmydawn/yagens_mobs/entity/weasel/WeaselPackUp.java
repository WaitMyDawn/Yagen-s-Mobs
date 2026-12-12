package yagen.waitmydawn.yagens_mobs.entity.weasel;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class WeaselPackUp {
    private static final int PAGE_SIZE = 27;
    static final int BATCH_SIZE = 9;

    record Edit(ItemStack packageStack, List<ItemStack> cargo) {}

    private WeaselPackUp() {}

    static boolean isPackage(ItemStack stack) {
        return !stack.isEmpty() && "pack_up:page_container".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    static boolean tidy(ItemStack stack) {
        CompoundTag data = read(stack);
        if (data == null || !(data.get("Pages") instanceof ListTag pages)) return false;
        return !pages.removeIf(WeaselPackUp::emptyPage) || write(stack, data);
    }

    static boolean hasContents(ItemStack stack) {
        CompoundTag data = read(stack);
        if (data == null) return true;
        var raw = data.get("Pages");
        return raw != null && (!(raw instanceof ListTag pages) || pages.stream().anyMatch(page -> !emptyPage(page)));
    }

    static @Nullable Edit unpack(ItemStack original, HolderLookup.Provider registries, ToIntFunction<ItemStack> room) {
        if (!isPackage(original) || original.getCount() != 1) return null;
        ItemStack copy = original.copy();
        var cargo = takeBatch(copy, registries, new SingleItemBudget(room));
        return ItemStack.matches(original, copy) ? null : new Edit(copy, cargo);
    }

    private static final class SingleItemBudget implements ToIntFunction<ItemStack> {
        private final ToIntFunction<ItemStack> room;
        private ItemStack item = ItemStack.EMPTY;
        private int left;

        SingleItemBudget(ToIntFunction<ItemStack> room) {
            this.room = room;
        }

        @Override
        public int applyAsInt(ItemStack stack) {
            if (item.isEmpty()) {
                left = room.applyAsInt(stack);
                if (left <= 0) return 0;
                item = stack;
            }
            if (!ItemStack.isSameItemSameComponents(item, stack)) return 0;
            int taken = Math.min(left, stack.getCount());
            left -= taken;
            return taken;
        }
    }

    static List<ItemStack> takeBatch(ItemStack packageStack, HolderLookup.Provider registries, ToIntFunction<ItemStack> room) {
        if (!isPackage(packageStack)) return List.of();
        CompoundTag data = read(packageStack);
        if (data == null || !(data.get("Pages") instanceof ListTag pages)) return List.of();

        List<ItemStack> batch = new ArrayList<>(BATCH_SIZE);
        scan:
        for (var element : pages) {
            if (!(element instanceof CompoundTag page) || !(page.get("Items") instanceof ListTag items)) continue;
            for (var slots = items.iterator(); slots.hasNext();) {
                if (!(slots.next() instanceof CompoundTag row)) continue;
                int slot = row.contains("Slot") ? row.getInt("Slot") : -1;
                if (slot < 0 || slot >= PAGE_SIZE) continue;
                ItemStack stack = ItemStack.parse(registries, row).orElse(ItemStack.EMPTY);
                if (stack.isEmpty() || !batch.isEmpty()
                        && !WeaselTabs.of(batch.get(0)).equals(WeaselTabs.of(stack))) continue;
                int limit = Math.min(stack.getCount(), stack.getMaxStackSize());
                int taken = Math.min(limit, room.applyAsInt(stack.copyWithCount(limit)));
                if (taken <= 0) continue;
                batch.add(stack.copyWithCount(taken));
                if (taken == stack.getCount()) slots.remove();
                else row.putInt("count", stack.getCount() - taken);
                if (batch.size() == BATCH_SIZE) break scan;
            }
        }
        boolean compacted = pages.removeIf(WeaselPackUp::emptyPage);
        if (batch.isEmpty() && !compacted) return List.of();
        // The package remains the source of truth until the reduced payload has been written.
        return write(packageStack, data) ? batch : List.of();
    }

    private static boolean emptyPage(Object element) {
        return element instanceof CompoundTag page && page.get("Items") instanceof ListTag items && items.isEmpty();
    }

    private static @Nullable CompoundTag read(ItemStack stack) {
        Bridge bridge = OptionalApi.BRIDGE;
        if (bridge == null) return null;
        try {
            // Legacy Pack Up builds may expose the item tag itself.
            return ((CompoundTag) bridge.read().invoke(null, stack)).copy();
        } catch (ReflectiveOperationException | LinkageError exception) {
            LogUtils.getLogger().debug("Could not read Pack Up package data", exception);
            return null;
        }
    }

    private static boolean write(ItemStack stack, CompoundTag data) {
        Bridge bridge = OptionalApi.BRIDGE;
        if (bridge == null) return false;
        try {
            bridge.write().invoke(null, stack, data);
            return true;
        } catch (ReflectiveOperationException | LinkageError exception) {
            LogUtils.getLogger().debug("Could not write Pack Up package data", exception);
            return false;
        }
    }

    private record Bridge(Method read, Method write) {}

    private static final class OptionalApi {
        private static final @Nullable Bridge BRIDGE = resolve();

        private static @Nullable Bridge resolve() {
            try {
                var stackData = Class.forName("yagen.waitmydawn.pack_up.storage.StackData");
                return new Bridge(stackData.getMethod("readBag", ItemStack.class),
                        stackData.getMethod("writeBag", ItemStack.class, CompoundTag.class));
            } catch (ReflectiveOperationException | LinkageError exception) {
                return null;
            }
        }
    }
}
