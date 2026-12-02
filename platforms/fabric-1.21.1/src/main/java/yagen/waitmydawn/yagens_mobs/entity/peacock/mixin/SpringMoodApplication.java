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
import yagen.waitmydawn.yagens_mobs.entity.peacock.SpringMood;

@Mixin(LivingEntity.class)
abstract class SpringMoodApplication {
    @WrapMethod(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z")
    private boolean yagensMobs$applySpringMood(MobEffectInstance effect, @Nullable Entity source, Operation<Boolean> apply) {
        var target = (LivingEntity) (Object) this;
        if (!(target.level() instanceof ServerLevel) || !SpringMood.isSpringMood(effect)) return apply.call(effect, source);
        if (!(target instanceof Animal animal) || !SpringMood.ready(animal) || !apply.call(effect, source)) return false;
        SpringMood.beginLove(animal, effect, source);
        return true;
    }
}
