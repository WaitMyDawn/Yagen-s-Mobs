package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberStatus;

@Mixin(LivingEntity.class)
abstract class SlumberEffectApplication {
    @WrapMethod(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z")
    private boolean slumber$applyResistance(MobEffectInstance incoming, @Nullable Entity source, Operation<Boolean> apply) {
        var target = (LivingEntity) (Object) this;
        // Shell exposure has already been scaled against the resistance at first contact.
        if (incoming instanceof SlumberStatus.SprayDose || !SlumberStatus.isSlumber(incoming)
                || !(target.level() instanceof ServerLevel level)) {
            return apply.call(incoming, source);
        }
        if (!SlumberStatus.eligible(target)) return false;

        long[] marks = SlumberStatus.activeMarks(target, level);
        int duration = SlumberStatus.shorten(incoming, marks.length);
        if (duration == 0) return false;
        var instance = incoming;
        // Ingredients and splash potions may share the incoming instance. Scale a private copy.
        if (duration != incoming.getDuration()) {
            instance = new MobEffectInstance(incoming.getEffect(), duration, incoming.getAmplifier(),
                    incoming.isAmbient(), incoming.isVisible(), incoming.showIcon());
            instance.getCures().clear();
            instance.getCures().addAll(incoming.getCures());
        }
        if (!apply.call(instance, source)) return false;
        SlumberStatus.record(target, level, marks);
        return true;
    }
}
