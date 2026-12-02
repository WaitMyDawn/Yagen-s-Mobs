package yagen.waitmydawn.yagens_mobs.entity.peacock.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacocks;
import yagen.waitmydawn.yagens_mobs.entity.peacock.SpringMood;

@Mixin(LivingEntity.class)
abstract class SpringMoodApplication {
    @WrapMethod(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z")
    private boolean yagensMobs$applySpringMood(MobEffectInstance incoming, @Nullable Entity source, Operation<Boolean> apply) {
        var target = (LivingEntity) (Object) this;
        if (!incoming.getEffect().is(Peacocks.SPRING_MOOD.key()) || !(target.level() instanceof ServerLevel)) {
            return apply.call(incoming, source);
        }
        if (!(target instanceof Animal animal) || !SpringMood.ready(animal) || !apply.call(incoming, source)) return false;
        SpringMood.beginLove(animal, incoming, source);
        return true;
    }
}
