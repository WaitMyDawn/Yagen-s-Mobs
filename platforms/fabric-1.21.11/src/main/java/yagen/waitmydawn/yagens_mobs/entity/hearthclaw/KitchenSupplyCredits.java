package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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

    void write(ValueOutput output) {
        if (credits.isEmpty()) return;
        var entries = output.childrenList(SAVE_KEY);
        credits.forEach((index, credit) -> {
            var entry = entries.addChild();
            entry.putInt("Slot", index);
            entry.store("Suppliers", UUIDUtil.CODEC.listOf(), credit.suppliers);
        });
    }

    void read(ValueInput input, Container cabinet) {
        credits.clear();
        for (var entry : input.childrenListOrEmpty(SAVE_KEY)) {
            int index = entry.getIntOr("Slot", -1);
            if (index < 0 || index >= cabinet.getContainerSize()) continue;
            var stack = cabinet.getItem(index);
            if (stack.isEmpty()) continue;
            var credit = new SlotCredit(stack);
            for (UUID supplier : entry.listOrEmpty("Suppliers", UUIDUtil.CODEC)) {
                if (credit.suppliers.size() >= stack.getCount()) break;
                credit.suppliers.add(supplier);
            }
            if (!credit.suppliers.isEmpty()) credits.put(index, credit);
        }
    }
}
