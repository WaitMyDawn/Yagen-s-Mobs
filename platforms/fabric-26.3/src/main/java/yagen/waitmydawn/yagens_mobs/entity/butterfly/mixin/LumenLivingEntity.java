package yagen.waitmydawn.yagens_mobs.entity.butterfly.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenSwarm;
import yagen.waitmydawn.yagens_mobs.entity.kavat.Kavat;

@Mixin(LivingEntity.class)
abstract class LumenLivingEntity {
    @ModifyExpressionValue(method = "dropExperience", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/LivingEntity;lastHurtByPlayerMemoryTime:I"))
    private int lumen$creditTamedKavat(int creditTicks, ServerLevel level, Entity attacker) {
        // Vanilla has pet XP credit for wolves. Apply the same eligibility to a tamed Kavat before routing the award.
        if (creditTicks <= 0 && attacker instanceof Kavat kavat && kavat.isTame() && !kavat.decoy()
                && kavat.getOwner() instanceof ServerPlayer owner && owner.level() == kavat.level()) {
            return 1;
        }
        return creditTicks;
    }

    @WrapOperation(method = "dropExperience", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
    private void lumen$routeXp(ServerLevel level, Vec3 position, int xp, Operation<Void> award, ServerLevel hurtLevel, Entity attacker) {
        int remaining = LumenSwarm.routeExperience(level, (LivingEntity) (Object) this, attacker, xp);
        if (remaining > 0) {
            award.call(level, position, remaining);
        }
    }

    @ModifyVariable(method = "actuallyHurt", at = @At(value = "LOAD", ordinal = 1), index = 3,
            slice = @Slice(from = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/world/entity/LivingEntity;setAbsorptionAmount(F)V")))
    private float lumen$shieldHealth(float finalDamage, ServerLevel level, DamageSource source) {
        return LumenSwarm.shield((LivingEntity) (Object) this, source, finalDamage);
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"), cancellable = true)
    private void lumen$totem(DamageSource source, CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValue() && (LumenSwarm.protectFromDeath((LivingEntity) (Object) this, source) || yagen.waitmydawn.yagens_mobs.entity.kavat.KavatCombat.rescue((LivingEntity)(Object)this, source))) {
            callback.setReturnValue(true);
        }
    }
}
