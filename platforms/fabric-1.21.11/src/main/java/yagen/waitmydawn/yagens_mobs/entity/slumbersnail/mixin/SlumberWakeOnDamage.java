package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberStatus;

@Mixin(LivingEntity.class)
abstract class SlumberWakeOnDamage {
    // Player overrides the damage calculation but still delegates the outer damage call.
    @WrapMethod(method = "hurtServer")
    private boolean slumber$wakeOnAcceptedDamage(ServerLevel level, DamageSource source, float damage, Operation<Boolean> apply) {
        var target = (LivingEntity) (Object) this;
        if (!SlumberStatus.sleeping(target)) {
            return apply.call(level, source, damage);
        }
        float health = target.getHealth();
        float absorption = target.getAbsorptionAmount();
        boolean accepted = apply.call(level, source, damage);
        if (target.getHealth() < health || target.getAbsorptionAmount() < absorption) {
            SlumberStatus.wakeOnHit(target, source);
        }
        return accepted;
    }
}
