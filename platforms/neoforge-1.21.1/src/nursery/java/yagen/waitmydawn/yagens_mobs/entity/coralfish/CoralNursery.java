package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

final class CoralNursery extends BlockEntity {
    private static final int STEP_TICKS = 200;
    private static final int LAYER_SIZE = 9;
    private static final int CELLS = 3 * LAYER_SIZE;
    private static final int SCOPE = ((1 << CELLS) - 1) & ~(1 << (2 * LAYER_SIZE + 4));
    private static final String MESSAGE = "message.yagens_mobs.coral_nursery_bed.";

    @Nullable private java.util.UUID seededBy;
    private int pending;
    private CoralFishVariant variant = CoralFishVariant.TUBE;

    CoralNursery(BlockPos pos, BlockState state) {
        super(CoralFishes.NURSERY_ENTITY.get(), pos, state);
    }

    ItemInteractionResult inoculate(ServerLevel level, Player player, ItemStack oil, CoralFishVariant type) {
        var state = getBlockState();
        if (state.getValue(CoralNurseryBlock.GROWING)) return reject(player, "growing");
        if (!state.getValue(BlockStateProperties.WATERLOGGED)) return reject(player, "water");
        if (!areaLoaded(level)) return reject(player, "unloaded");

        int eligible = 0;
        for (int cell = 0; cell < CELLS; cell++) {
            if ((SCOPE & (1 << cell)) == 0) continue;
            BlockPos pos = cellPosition(cell);
            if (!level.isInWorldBounds(pos) || !level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, Direction.UP, oil)) continue;
            if (growthAt(level, type, pos) != null) eligible |= 1 << cell;
        }
        if (eligible == 0) return reject(player, "no_targets");
        if (!level.setBlock(worldPosition, state.setValue(CoralNurseryBlock.GROWING, true), Block.UPDATE_ALL))
            return ItemInteractionResult.FAIL;

        pending = eligible;
        variant = type;
        seededBy = CreatureAdvancements.REEF_COLLECTION.available(level) || CreatureAdvancements.REEF_BLOOM.available(level)
                ? player.getUUID() : null;
        setChanged();
        level.scheduleTick(worldPosition, state.getBlock(), STEP_TICKS);
        oil.consume(1, player);
        level.playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, .55F, 1.2F);
        player.displayClientMessage(Component.translatable(MESSAGE + "seeded", type.reefBlock().getName()), true);
        return ItemInteractionResult.CONSUME;
    }

    private static ItemInteractionResult reject(Player player, String reason) {
        player.displayClientMessage(Component.translatable(MESSAGE + reason), true);
        return ItemInteractionResult.FAIL;
    }

    void grow(ServerLevel level, BlockState state) {
        if (pending != 0 && state.getValue(BlockStateProperties.WATERLOGGED) && areaLoaded(level)) {
            // The lower layers run first so ring plants can use the finished substrate for support.
            while (pending != 0) {
                int cell = Integer.numberOfTrailingZeros(pending);
                pending &= ~(1 << cell);
                BlockPos pos = cellPosition(cell);
                if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)) continue;
                var growth = growthAt(level, variant, pos);
                if (growth == null || !level.setBlock(pos, growth, Block.UPDATE_ALL)
                        || !level.getBlockState(pos).is(growth.getBlock())) continue;
                if (growth.is(variant.reefBlock()) && !touchesWater(level, pos)) {
                    // A coral block buried under the reef has no water face and needs the seed oil to stay live.
                    CoralOilCoatings.get(level).add(pos);
                }
                if (seededBy != null) {
                    String form = growth.is(variant.reefBlock()) ? "block" : growth.is(variant.plant()) ? "plant" : "fan";
                    CreatureAdvancements.REEF_COLLECTION.award(level, seededBy, variant.id() + "_" + form);
                    if (cell >= 2 * LAYER_SIZE) CreatureAdvancements.REEF_BLOOM.award(level, seededBy);
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, growth),
                        pos.getX() + .5, pos.getY() + .65, pos.getZ() + .5, 5, .20, .16, .20, .02);
                break;
            }
            setChanged();
        }
        if (pending == 0) {
            seededBy = null;
            level.setBlock(worldPosition, state.setValue(CoralNurseryBlock.GROWING, false), Block.UPDATE_ALL);
            return;
        }
        level.scheduleTick(worldPosition, state.getBlock(), STEP_TICKS);
    }

    private boolean areaLoaded(ServerLevel level) {
        // Wall fans and buried coral query neighbors just beyond the planting footprint.
        return level.hasChunksAt(worldPosition.offset(-2, -2, -2), worldPosition.offset(2, 0, 2));
    }

    private BlockPos cellPosition(int cell) {
        int offset = cell % LAYER_SIZE;
        return worldPosition.offset(offset % 3 - 1, cell / LAYER_SIZE - 2, offset / 3 - 1);
    }

    private @Nullable BlockState growthAt(ServerLevel level, CoralFishVariant type, BlockPos pos) {
        var existing = level.getBlockState(pos);
        if (pos.getY() < worldPosition.getY()) {
            return existing.is(Blocks.SAND) || existing.is(Blocks.GRAVEL) ? type.reefBlock().defaultBlockState() : null;
        }
        if (!existing.is(Blocks.WATER) || !existing.getFluidState().isSource()) return null;
        var floor = type.plant().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
        if (floor.canSurvive(level, pos)) {
            if (level.random.nextBoolean()) return floor;
            return type.fan().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
        }
        var wall = type.wallFan().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var facing = wall.setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
            if (facing.canSurvive(level, pos)) return facing;
        }
        return null;
    }

    private static boolean touchesWater(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (pending != 0) {
            tag.putInt("PendingCells", pending);
            tag.putString("CoralType", variant.id());
            if (seededBy != null) tag.putUUID("NurserySeeder", seededBy);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        pending = tag.getInt("PendingCells") & SCOPE;
        variant = CoralFishVariant.fromId(tag.getString("CoralType"));
        seededBy = tag.hasUUID("NurserySeeder") ? tag.getUUID("NurserySeeder") : null;
    }
}
