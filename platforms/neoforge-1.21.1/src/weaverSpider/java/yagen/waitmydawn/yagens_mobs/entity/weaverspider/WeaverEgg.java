package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class WeaverEgg extends BlockEntity {
    private static final int INCUBATION_TICKS = 5 * 60 * 20;
    private static final String POINTS = "EnchantmentPoints";
    private static final String HATCH_AT = "HatchAt";
    private static final String REMAINING = "RemainingTicks";
    private CompoundTag inherited = new CompoundTag();
    private long hatchAt = -1;

    WeaverEgg(BlockPos pos, BlockState state) {
        super(WeaverSpiders.EGG_ENTITY.get(), pos, state);
    }

    void store(CompoundTag points) {
        inherited = points;
        if (level instanceof ServerLevel server) hatchAt = server.getGameTime() + INCUBATION_TICKS;
        setChanged();
    }

    static void tick(Level level, BlockPos pos, BlockState state, WeaverEgg egg) {
        if (!(level instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        if (egg.hatchAt < 0) {
            egg.hatchAt = now + INCUBATION_TICKS;
            egg.setChanged();
        }
        // A blocked hatch stays due and retries once a second.
        if (now < egg.hatchAt || (now != egg.hatchAt && now % 20 != 0)) return;
        var young = WeaverSpiders.TYPE.get().create(server);
        if (young == null) return;
        young.setBaby(true);
        young.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, server.random.nextFloat() * 360, 0);
        if (!server.noCollision(young) || server.containsAnyLiquid(young.getBoundingBox())) return;
        young.inheritPoints(egg.inherited);
        if (!server.addFreshEntity(young)) return;
        if (server.getBlockEntity(pos) != egg || !server.removeBlock(pos, false)) {
            young.discard();
            return;
        }
        server.levelEvent(2001, pos, Block.getId(state));
        server.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, .65F, 1.15F);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inherited = tag.getCompound(POINTS);
        hatchAt = tag.contains(HATCH_AT, Tag.TAG_LONG) ? tag.getLong(HATCH_AT) : -1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!inherited.isEmpty()) tag.put(POINTS, inherited.copy());
        if (hatchAt >= 0) tag.putLong(HATCH_AT, hatchAt);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        var itemData = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        inherited = itemData.getCompound(POINTS);
        if (level instanceof ServerLevel server) {
            int remaining = itemData.contains(REMAINING, Tag.TAG_INT)
                    ? Math.clamp(itemData.getInt(REMAINING), 0, INCUBATION_TICKS) : INCUBATION_TICKS;
            hatchAt = server.getGameTime() + remaining;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        var itemData = new CompoundTag();
        if (!inherited.isEmpty()) itemData.put(POINTS, inherited.copy());
        if (level instanceof ServerLevel server && hatchAt >= 0) {
            int remaining = (int) Math.clamp(hatchAt - server.getGameTime(), 0L, INCUBATION_TICKS);
            if (remaining < INCUBATION_TICKS) itemData.putInt(REMAINING, remaining);
        }
        if (!itemData.isEmpty()) components.set(DataComponents.CUSTOM_DATA, CustomData.of(itemData));
    }
}
