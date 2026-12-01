package yagen.waitmydawn.yagens_mobs.entity.coralfish;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import yagen.waitmydawn.yagens_mobs.compat.LegacyItemData;

final class CoralOilItem extends Item {
    private final CoralFishVariant variant;

    CoralOilItem(CoralFishVariant variant, Properties properties) {
        super(properties);
        this.variant = variant;
    }

    CoralFishVariant variant() { return variant; }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var player = context.getPlayer();
        var state = level.getBlockState(pos);
        var alive = variant.revived(state.getBlock());
        if (alive == null || player == null) return InteractionResult.PASS;
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        var restored = alive.withPropertiesOf(state);
        if (!restored.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        var coats = CoralOilCoatings.get(server);
        if (restored == state && coats.isCoated(pos)) return InteractionResult.CONSUME;
        if (restored != state && (!server.setBlock(pos, restored, Block.UPDATE_ALL) || !server.getBlockState(pos).is(alive))) {
            return InteractionResult.FAIL;
        }
        coats.add(pos);
        LegacyItemData.consume(context.getItemInHand(), 1, player);
        server.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, .55F, 1.2F);
        return InteractionResult.CONSUME;
    }
}
