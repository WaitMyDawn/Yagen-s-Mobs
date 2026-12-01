package yagen.waitmydawn.yagens_mobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.salvage.VoidEscape;

@Mixin(BlockItem.class)
abstract class CreatureAdvancementBlockPlacement {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void yagensmobs$recordVoidEscapeBlock(Block block, Level level, BlockPos pos, BlockState state,
                                                LivingEntity placer, ItemStack stack, Operation<Void> place) {
        place.call(block, level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && level.getBlockState(pos).is(block)) {
            VoidEscape.placed(player, pos, block);
        }
    }
}
