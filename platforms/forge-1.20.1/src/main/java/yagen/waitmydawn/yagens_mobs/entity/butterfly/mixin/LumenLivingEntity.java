package yagen.waitmydawn.yagens_mobs.entity.butterfly.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.yagens_mobs.entity.butterfly.LumenSwarm;
import yagen.waitmydawn.yagens_mobs.entity.kavat.Kavat;

@Mixin(LivingEntity.class)
abstract class LumenLivingEntity {
    @Shadow protected @Nullable Player lastHurtByPlayer;
    @Unique private @Nullable Kavat lumen$kavatKiller;

    @WrapOperation(method = "dropAllDeathLoot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;dropExperience()V"))
    private void lumen$rememberKavatKiller(LivingEntity entity, Operation<Void> drop, DamageSource source) {
        // Forge's experience hook exposes the last player credited with a hit. Scope the actual Kavat killer to this drop.
        Kavat previous = lumen$kavatKiller;
        lumen$kavatKiller = source.getEntity() instanceof Kavat kavat ? kavat : null;
        try {
            drop.call(entity);
        } finally {
            lumen$kavatKiller = previous;
        }
    }

    @WrapOperation(method = "dropExperience", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"))
    private void lumen$routeXp(ServerLevel level, Vec3 position, int xp, Operation<Void> award) {
        int remaining = LumenSwarm.routeExperience(level, (LivingEntity) (Object) this,
                lumen$kavatKiller != null ? lumen$kavatKiller : lastHurtByPlayer, xp);
        if (remaining > 0) award.call(level, position, remaining);
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"), cancellable = true)
    private void lumen$totem(DamageSource source, CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValue() && LumenSwarm.protectFromDeath((LivingEntity) (Object) this, source)) {
            callback.setReturnValue(true);
        }
    }
}
