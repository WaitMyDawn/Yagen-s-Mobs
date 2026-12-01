package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

final class ServingPlateBlock extends BaseEntityBlock {
    private static final MapCodec<ServingPlateBlock> CODEC = simpleCodec(ServingPlateBlock::new);
    private static final VoxelShape OUTLINE = Block.box(2, 0, 2, 14, 1.75, 14);
    private static final double CENTER_LIMIT = 4.0 / 16;

    ServingPlateBlock(Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<ServingPlateBlock> codec() { return CODEC; }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ServingPlate(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return player.getMainHandItem().isEmpty() ? 1F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        return List.of(entity instanceof ServingPlate plate ? plate.pack() : ServingPlates.ITEM.getDefaultInstance());
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative() && level.getBlockEntity(pos) instanceof ServingPlate plate
                && plate.count() > 0) {
            popResource(level, pos, plate.pack());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!KitchenRecipes.isDish(stack) || !(level.getBlockEntity(pos) instanceof ServingPlate plate)) {
            return InteractionResult.PASS;
        }
        if (plate.space() == 0) return InteractionResult.CONSUME;
        if (!level.isClientSide()) {
            plate.add(stack, 1, player.position());
            stack.consume(1, player);
            plateSound(level, pos);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ServingPlate plate) || plate.count() == 0) return InteractionResult.CONSUME;
        boolean center = hit.getDirection() == Direction.UP
                && Math.abs(hit.getLocation().x - pos.getX() - .5) <= CENTER_LIMIT
                && Math.abs(hit.getLocation().z - pos.getZ() - .5) <= CENTER_LIMIT;
        if (center) {
            eatTop(level, pos, player, plate);
        } else if (!level.isClientSide()) {
            giveItem(player, plate.removeTop());
            plateSound(level, pos);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    private static void eatTop(Level level, BlockPos pos, Player player, ServingPlate plate) {
        ItemStack food = plate.top();
        boolean cookedByCrab = plate.topCookedByCrab();
        var properties = food.get(DataComponents.FOOD);
        if (properties != null) {
            if (level.isClientSide() || !player.canEat(properties.canAlwaysEat())) return;
            ItemStack original = plate.removeTop();
            ItemStack remainder = original.copy().finishUsingItem(level, player);
            if (cookedByCrab) CreatureAdvancements.CRAB_MEAL.award(player);
            if (!remainder.isEmpty() && !ItemStack.isSameItemSameComponents(original, remainder)) {
                giveItem(player, remainder);
            }
        } else if (food.is(Items.CAKE) && !level.isClientSide() && player.canEat(false)) {
            var state = food.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            Integer bites = state.get(CakeBlock.BITES);
            int eaten = bites == null ? 0 : bites;
            player.getFoodData().eat(2, .1F);
            player.awardStat(Stats.EAT_CAKE_SLICE);
            if (cookedByCrab) CreatureAdvancements.CRAB_MEAL.award(player);
            level.gameEvent(player, GameEvent.EAT, pos);
            if (eaten >= CakeBlock.MAX_BITES) {
                plate.removeTop();
            } else {
                ItemStack partial = food.copy();
                partial.set(DataComponents.BLOCK_STATE, state.with(CakeBlock.BITES, eaten + 1));
                plate.replaceTop(partial);
            }
        }
    }

    static void giveItem(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }

    private void plateSound(Level level, BlockPos pos) {
        level.playSound(null, pos, getSoundType(defaultBlockState()).getPlaceSound(),
                SoundSource.BLOCKS, .55F, 1.2F);
    }
}
