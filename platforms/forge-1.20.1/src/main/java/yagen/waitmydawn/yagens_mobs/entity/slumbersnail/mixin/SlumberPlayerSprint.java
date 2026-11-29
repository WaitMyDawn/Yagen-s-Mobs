package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberStatus;

@Mixin(LivingEntity.class)
abstract class SlumberPlayerSprint {
    @ModifyVariable(method = "setSprinting", at = @At("HEAD"), argsOnly = true)
    private boolean slumber$preventSprint(boolean sprinting) {
        return sprinting && !((Object) this instanceof Player player && SlumberStatus.sleeping(player));
    }

    @Inject(method = "onEffectAdded", at = @At("HEAD"))
    private void slumber$stopCurrentSprint(MobEffectInstance effect, @Nullable Entity source, CallbackInfo callback) {
        // This hook also runs when the effect is installed by a clientbound packet.
        if (SlumberStatus.isSlumber(effect)) {
            if ((Object) this instanceof Player player) player.setSprinting(false);
            SlumberStatus.onSleepStarted((LivingEntity) (Object) this);
        }
    }
}
