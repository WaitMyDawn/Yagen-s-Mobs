package yagen.waitmydawn.yagens_mobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.advancement.CreatureAdvancements;

@Mixin(ItemEntity.class)
abstract class CreatureAdvancementItemPickup {
    @WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean yagensmobs$recordCollectorGift(Inventory inventory, ItemStack stack, Operation<Boolean> pickup) {
        int count = stack.getCount();
        boolean pickedUp = pickup.call(inventory, stack);
        if (stack.getCount() < count && inventory.player instanceof ServerPlayer player) {
            CreatureAdvancements.pickUpCollectorGift(player, (ItemEntity) (Object) this);
        }
        return pickedUp;
    }
}
