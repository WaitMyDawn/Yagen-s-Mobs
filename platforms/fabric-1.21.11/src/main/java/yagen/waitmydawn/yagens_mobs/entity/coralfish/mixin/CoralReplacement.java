package yagen.waitmydawn.yagens_mobs.entity.coralfish.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.CoralBlock;
import net.minecraft.world.level.block.CoralFanBlock;
import net.minecraft.world.level.block.CoralPlantBlock;
import net.minecraft.world.level.block.CoralWallFanBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralOilCoatings;

@Mixin(ServerLevel.class)
abstract class CoralReplacement {
    @Inject(method = "updatePOIOnBlockStateChange", at = @At("HEAD"))
    private void yagens_mobs$discardCoatOnRemoval(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo callback) {
        var oldBlock = oldState.getBlock();
        if (oldBlock != newState.getBlock()
                && (oldBlock instanceof CoralBlock || oldBlock instanceof CoralPlantBlock
                || oldBlock instanceof CoralFanBlock || oldBlock instanceof CoralWallFanBlock)) {
            CoralOilCoatings.get((ServerLevel) (Object) this).remove(pos);
        }
    }
}
