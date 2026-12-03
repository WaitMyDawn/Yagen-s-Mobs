package yagen.waitmydawn.yagens_mobs.entity.weaverspider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

final class WeaverEggBlock extends BaseEntityBlock {
    private static final VoxelShape OUTLINE = Block.box(5, 0, 4, 9, 7, 8);

    WeaverEggBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WeaverEgg(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WeaverSpiders.EGG_ENTITY.get(), WeaverEgg::tick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack source) {
        super.setPlacedBy(level, pos, state, placer, source);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WeaverEgg egg) egg.restoreFromItem(source);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof WeaverEgg egg) {
            popResource(level, pos, egg.pack());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Nullable
    static WeaverEgg lay(ServerLevel level, BlockPos origin) {
        var state = WeaverSpiders.EGG_BLOCK.get().defaultBlockState();
        for (var candidate : BlockPos.withinManhattan(origin, 2, 1, 2)) {
            BlockPos floor = candidate.below();
            if (!level.hasChunkAt(candidate) || !level.isEmptyBlock(candidate)
                    || !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) continue;
            if (level.setBlockAndUpdate(candidate, state) && level.getBlockEntity(candidate) instanceof WeaverEgg egg) return egg;
        }
        return null;
    }
}
