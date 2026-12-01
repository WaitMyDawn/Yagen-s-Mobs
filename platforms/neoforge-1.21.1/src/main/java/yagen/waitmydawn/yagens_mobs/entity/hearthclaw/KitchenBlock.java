package yagen.waitmydawn.yagens_mobs.entity.hearthclaw;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

final class KitchenBlock extends AbstractFurnaceBlock {
    private static final MapCodec<KitchenBlock> CODEC = simpleCodec(KitchenBlock::new);
    static final BooleanProperty WORKING = BooleanProperty.create("working");

    KitchenBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(LIT) || state.getValue(WORKING) ? 13 : 0));
        registerDefaultState(defaultBlockState().setValue(WORKING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WORKING);
    }

    @Override
    protected MapCodec<KitchenBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KitchenEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, HearthclawCrabs.KITCHEN_ENTITY.get(), KitchenEntity::tick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof KitchenEntity kitchen)
            KitchenAwards.assignInitialSteward(kitchen, player.getUUID());
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof KitchenEntity kitchen) {
            kitchen.openPage(server, KitchenMenus.CRAFT);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if ((state.getValue(WORKING) || state.getValue(LIT)) && random.nextInt(10) == 0) {
            level.playLocalSound(pos.getX() + .5, pos.getY() + .4, pos.getZ() + .5, SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.BLOCKS, .55F + random.nextFloat() * .2F, .85F + random.nextFloat() * .2F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!level.isClientSide && !state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof KitchenEntity kitchen) {
            kitchen.dropContents();
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
