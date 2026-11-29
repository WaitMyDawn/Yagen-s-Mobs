package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.mixin;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberStatus;

@Mixin(Mob.class)
abstract class SlumberMobAi {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void slumber$pauseGoals(CallbackInfo callback) {
        var mob = (Mob) (Object) this;
        if (SlumberStatus.sleeping(mob)) {
            // Leave gravity, knockback, fire and the normal entity tick active.
            SlumberStatus.stopMovement(mob);
            callback.cancel();
        }
    }
}
