package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

public final class KitchenSupplyCredits {
    public interface Holder {
        KitchenSupplyCredits supplyCredits();
    }

    private static final String SAVE_KEY = "WeaselSupplies";
    private final Map<Integer, SlotCredit> credits = new HashMap<>();

    private static final class SlotCredit {
        private final ItemStack sample;
        private final List<UUID> suppliers = new ArrayList<>();

        SlotCredit(ItemStack stack) {
            sample = stack.copyWithCount(1);
        }
    }

    public static @Nullable KitchenSupplyCredits of(@Nullable Container container) {
        return container instanceof Holder holder ? holder.supplyCredits() : null;
    }

    public void add(FoodCabinet cabinet, int slot, UUID supplier, int count) {
        if (!(cabinet.getLevel() instanceof ServerLevel level) || !CreatureAdvancements.KITCHEN_TEAM.available(level)) return;
        ItemStack stack = cabinet.getItem(slot);
        SlotCredit credit = credits.computeIfAbsent(slot, ignored -> new SlotCredit(stack));
        for (int i = 0; i < count; i++) credit.suppliers.add(supplier);
        cabinet.setChanged();
    }

    void reconcile(Container cabinet) {
        credits.entrySet().removeIf(entry -> {
            ItemStack stack = cabinet.getItem(entry.getKey());
            SlotCredit credit = entry.getValue();
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, credit.sample)) return true;
            trim(credit.suppliers, stack.getCount());
            return credit.suppliers.isEmpty();
        });
    }

    void clear() { credits.clear(); }

    boolean has(int slot) { return credits.containsKey(slot); }

    void consume(int slot, ItemStack before, int used, ItemStack after, Set<UUID> cookedFor) {
        SlotCredit credit = credits.get(slot);
        if (credit == null || !ItemStack.isSameItemSameComponents(before, credit.sample)) return;
        trim(credit.suppliers, before.getCount());
        // Ordinary stock is used first, then attributed units in deposit order. Keep the
        // accounting separate from item components so provenance never changes stack matching.
        int unmarked = before.getCount() - credit.suppliers.size();
        int claimed = Math.min(credit.suppliers.size(), Math.max(0, used - unmarked));
        cookedFor.addAll(credit.suppliers.subList(0, claimed));
        credit.suppliers.subList(0, claimed).clear();
        if (after.isEmpty() || !ItemStack.isSameItemSameComponents(after, credit.sample) || credit.suppliers.isEmpty())
            credits.remove(slot);
    }

    private static void trim(List<UUID> suppliers, int count) {
        if (suppliers.size() > count) suppliers.subList(0, suppliers.size() - count).clear();
    }

    void write(CompoundTag tag) {
        if (credits.isEmpty()) return;
        var entries = new ListTag();
        credits.forEach((index, credit) -> {
            var entry = new CompoundTag();
            entry.putInt("Slot", index);
            var suppliers = new ListTag();
            credit.suppliers.forEach(id -> suppliers.add(NbtUtils.createUUID(id)));
            entry.put("Suppliers", suppliers);
            entries.add(entry);
        });
        tag.put(SAVE_KEY, entries);
    }

    void read(CompoundTag tag, Container cabinet) {
        credits.clear();
        for (Tag saved : tag.getList(SAVE_KEY, Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) saved;
            int index = entry.getInt("Slot");
            if (index < 0 || index >= cabinet.getContainerSize() || cabinet.getItem(index).isEmpty()) continue;
            var stack = cabinet.getItem(index);
            var credit = new SlotCredit(stack);
            for (Tag supplier : entry.getList("Suppliers", Tag.TAG_INT_ARRAY)) {
                if (credit.suppliers.size() >= stack.getCount()) break;
                if (supplier instanceof net.minecraft.nbt.IntArrayTag array && array.size() == 4)
                    credit.suppliers.add(NbtUtils.loadUUID(supplier));
            }
            if (!credit.suppliers.isEmpty()) credits.put(index, credit);
        }
    }
}
