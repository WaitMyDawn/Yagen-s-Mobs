package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberShellItem;

@Mixin(LivingEntity.class)
abstract class SlumberShellStop {
    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void slumber$finishShellSpray(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            var usedShell = player.getUseItem();
            if (usedShell.getItem() instanceof SlumberShellItem) {
                SlumberShellItem.stopSpraying(player, usedShell);
            }
        }
    }
}
