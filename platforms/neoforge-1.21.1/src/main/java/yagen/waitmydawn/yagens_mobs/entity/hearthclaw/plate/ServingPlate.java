package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ServingPlate extends BlockEntity {
    static final int CAPACITY = 9;
    private static final String YAW_TAG = "FoodYaws";
    private static final String COOKED_TAG = "YagensCookedPortions";
    private final NonNullList<ItemStack> foods = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);
    private final float[] yaws = new float[CAPACITY];
    private int cookedPortions;
    private int count;

    boolean topCookedByCrab() { return count > 0 && (cookedPortions & (1 << (count - 1))) != 0; }

    ServingPlate(BlockPos pos, BlockState state) {
        super(ServingPlates.ENTITY.get(), pos, state);
    }

    public int count() {
        return count;
    }

    public ItemStack food(int index) {
        return foods.get(index);
    }

    public float foodYaw(int index) {
        return yaws[index];
    }

    ItemStack top() {
        return count == 0 ? ItemStack.EMPTY : foods.get(count - 1);
    }

    boolean hasNineChefDishes() {
        if (count != CAPACITY || cookedPortions != (1 << CAPACITY) - 1) return false;
        var dishes = new HashSet<Item>();
        for (var stack : foods) if (!dishes.add(stack.getItem())) return false;
        return true;
    }

    int space() {
        return CAPACITY - count;
    }

    void add(ItemStack stack, int units, Vec3 source) {
        add(stack, units, source, false);
    }

    void add(ItemStack stack, int units, Vec3 source, boolean cooked) {
        double dx = source.x - worldPosition.getX() - .5;
        double dz = source.z - worldPosition.getZ() - .5;
        float yaw = (float) Math.atan2(dx, dz);
        for (int i = 0; i < units; i++) {
            yaws[count] = yaw;
            if (cooked) cookedPortions |= 1 << count;
            foods.set(count++, stack.copyWithCount(1));
        }
        changedContents();
    }

    ItemStack removeTop() {
        ItemStack stack = foods.set(--count, ItemStack.EMPTY);
        cookedPortions &= ~(1 << count);
        changedContents();
        return stack;
    }

    void replaceTop(ItemStack stack) {
        foods.set(count - 1, stack);
        changedContents();
    }

    ItemStack pack() {
        var stack = new ItemStack(ServingPlates.ITEM.get());
        if (count > 0) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(foods));
            stack.set(ServingPlates.FOOD_YAWS.get(), savedYaws());
            stack.set(DataComponents.MAX_STACK_SIZE, 1);
            if (cookedPortions != 0) CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(COOKED_TAG, cookedPortions));
        }
        return stack;
    }

    private void changedContents() {
        setChanged();
        if (level != null && !level.isClientSide) {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private List<Float> savedYaws() {
        var values = new ArrayList<Float>(count);
        for (int i = 0; i < count; i++) values.add(yaws[i]);
        return List.copyOf(values);
    }

    private void load(NonNullList<ItemStack> stacks, IntToDoubleFunction yawAtSlot) {
        foods.clear();
        count = 0;
        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack stack = stacks.get(slot);
            if (stack.isEmpty()) continue;
            float yaw = (float) yawAtSlot.applyAsDouble(slot);
            for (int i = 0; i < stack.getCount() && count < CAPACITY; i++) {
                yaws[count] = Float.isFinite(yaw) ? yaw : 0;
                foods.set(count++, stack.copyWithCount(1));
            }
            if (count == CAPACITY) break;
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var saved = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, saved, registries);
        ListTag angles = tag.getList(YAW_TAG, Tag.TAG_FLOAT);
        load(saved, slot -> slot < angles.size() ? angles.getFloat(slot) : 0);
        cookedPortions = tag.getInt(COOKED_TAG) & ((1 << count) - 1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, foods, registries);
        if (cookedPortions != 0) tag.putInt(COOKED_TAG, cookedPortions);
        if (count > 0) {
            var angles = new ListTag();
            for (int i = 0; i < count; i++) angles.add(FloatTag.valueOf(yaws[i]));
            tag.put(YAW_TAG, angles);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        var saved = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);
        input.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(saved);
        List<Float> angles = input.getOrDefault(ServingPlates.FOOD_YAWS.get(), List.of());
        load(saved, slot -> slot < angles.size() ? angles.get(slot) : 0);
        cookedPortions = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getInt(COOKED_TAG) & ((1 << count) - 1);
        changedContents();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (count > 0) {
            components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(foods));
            components.set(ServingPlates.FOOD_YAWS.get(), savedYaws());
            components.set(DataComponents.MAX_STACK_SIZE, 1);
            if (cookedPortions != 0) {
                var tag = new CompoundTag();
                tag.putInt(COOKED_TAG, cookedPortions);
                components.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Items");
        tag.remove(YAW_TAG);
        tag.remove(COOKED_TAG);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
