package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenEntity;

@Mixin(ServerPlayer.class)
abstract class KitchenPageTurn {
    @WrapWithCondition(method = "closeContainer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private boolean yagens$closeOnlyOnServer(ServerGamePacketListenerImpl connection, Packet<?> packet) {
        // Keep the current screen visible until the replacement arrives. Vanilla still closes the old server menu.
        return !KitchenEntity.replacingPage((ServerPlayer) (Object) this);
    }
}
