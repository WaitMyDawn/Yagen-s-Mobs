package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.RenderType;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.KitchenPackets;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlateRenderer;

public final class HearthclawClient {
    private HearthclawClient() {}

    public static void register() {
        HearthclawRenderer.register();
        FoodCabinetRenderer.register();
        ServingPlateRenderer.register();
        KitchenScreens.register();
        KitchenControls.register();
        BlockRenderLayerMap.INSTANCE.putBlock(HearthclawCrabs.KITCHEN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(HearthclawCrabs.CABINET.get(), RenderType.cutout());
        ClientPlayNetworking.registerGlobalReceiver(KitchenPackets.Status.TYPE,
                (status, context) -> KitchenPackets.apply(status, context.player()));
    }
}
