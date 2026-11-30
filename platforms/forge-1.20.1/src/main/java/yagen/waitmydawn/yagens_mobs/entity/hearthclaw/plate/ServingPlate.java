package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ServingPlate extends BlockEntity {
    static final int CAPACITY = 9;
    private static final String YAW_TAG = "FoodYaws";
    private final NonNullList<ItemStack> foods = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);
    private final float[] yaws = new float[CAPACITY];
    private int count;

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

    int space() {
        return CAPACITY - count;
    }

    void add(ItemStack stack, int units, Vec3 source) {
        double dx = source.x - worldPosition.getX() - .5;
        double dz = source.z - worldPosition.getZ() - .5;
        float yaw = (float) Math.atan2(dx, dz);
        for (int i = 0; i < units; i++) {
            yaws[count] = yaw;
            foods.set(count++, stack.copyWithCount(1));
        }
        syncContents();
    }

    ItemStack removeTop() {
        ItemStack stack = foods.set(--count, ItemStack.EMPTY);
        syncContents();
        return stack;
    }

    void replaceTop(ItemStack stack) {
        foods.set(count - 1, stack);
        syncContents();
    }

    ItemStack pack() {
        var stack = new ItemStack(ServingPlates.ITEM.get());
        if (count > 0) {
            var data = new CompoundTag();
            saveContents(data);
            BlockItem.setBlockEntityData(stack, ServingPlates.ENTITY.get(), data);
        }
        return stack;
    }

    void syncContents() {
        setChanged();
        if (level != null && !level.isClientSide) {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    static NonNullList<ItemStack> readFoods(CompoundTag tag) {
        var saved = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, saved);
        return saved;
    }

    private void loadContents(CompoundTag tag) {
        var saved = readFoods(tag);
        ListTag angles = tag.getList(YAW_TAG, Tag.TAG_FLOAT);
        foods.clear();
        count = 0;
        for (int slot = 0; slot < saved.size(); slot++) {
            ItemStack stack = saved.get(slot);
            if (stack.isEmpty()) continue;
            float yaw = slot < angles.size() ? angles.getFloat(slot) : 0;
            for (int i = 0; i < stack.getCount() && count < CAPACITY; i++) {
                yaws[count] = Float.isFinite(yaw) ? yaw : 0;
                foods.set(count++, stack.copyWithCount(1));
            }
            if (count == CAPACITY) break;
        }
    }

    private void saveContents(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, foods);
        if (count == 0) return;
        var angles = new ListTag();
        for (int i = 0; i < count; i++) angles.add(FloatTag.valueOf(yaws[i]));
        tag.put(YAW_TAG, angles);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        loadContents(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveContents(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        saveContents(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        loadContents(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) handleUpdateTag(tag);
    }
}
