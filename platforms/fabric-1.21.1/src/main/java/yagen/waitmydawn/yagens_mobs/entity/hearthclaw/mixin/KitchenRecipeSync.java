package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenRecipes;

@Mixin(ClientPacketListener.class)
abstract class KitchenRecipeSync {
    @Inject(method = "handleUpdateRecipes", at = @At("RETURN"))
    private void yagens$refreshKitchen(ClientboundUpdateRecipesPacket packet, CallbackInfo callback) {
        KitchenRecipes.invalidate(((ClientPacketListener) (Object) this).getRecipeManager());
    }
}
