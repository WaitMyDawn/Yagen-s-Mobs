package yagen.waitmydawn.yagens_mobs.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

@Mixin(ItemEntity.class)
abstract class CollectorGiftPickup {
    @Inject(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V"))
    private void yagens$collectorGiftPickedUp(Player player, CallbackInfo ci) {
        CreatureAdvancements.pickUpCollectorGift(player, (ItemEntity) (Object) this);
    }
}
