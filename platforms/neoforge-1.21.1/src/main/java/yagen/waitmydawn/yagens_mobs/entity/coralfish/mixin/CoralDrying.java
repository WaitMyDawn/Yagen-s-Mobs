package yagen.waitmydawn.yagens_mobs.entity.coralfish.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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

@Mixin({CoralBlock.class, CoralPlantBlock.class, CoralFanBlock.class, CoralWallFanBlock.class})
abstract class CoralDrying {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void yagens_mobs$keepOiledCoralAlive(BlockState state, ServerLevel level, BlockPos pos,
                                              RandomSource random, CallbackInfo callback) {
        if (CoralOilCoatings.get(level).isCoated(pos)) callback.cancel();
    }
}
