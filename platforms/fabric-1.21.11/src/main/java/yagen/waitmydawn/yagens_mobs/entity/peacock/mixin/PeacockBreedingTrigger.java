package yagen.waitmydawn.yagens_mobs.entity.peacock.mixin;

import net.minecraft.advancements.criterion.BredAnimalsTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.peacock.FanBreedingAdvancement;

@Mixin(BredAnimalsTrigger.class)
abstract class PeacockBreedingTrigger {
    // The vanilla breeding criterion is shared by live births and egg-laying species.
    @Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/animal/Animal;Lnet/minecraft/world/entity/animal/Animal;Lnet/minecraft/world/entity/AgeableMob;)V",
            at = @At("RETURN"))
    private void yagensMobs$fanBreeding(ServerPlayer player, Animal parent, Animal partner, @Nullable AgeableMob child,
                                       CallbackInfo callback) {
        FanBreedingAdvancement.onBreeding(player, parent, partner);
    }
}
