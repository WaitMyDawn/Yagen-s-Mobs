package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlateContents;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlateRenderer;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate.ServingPlates;

public final class HearthclawClient {
    private HearthclawClient() {}

    public static void register() {
        BlockRenderLayerMap.putBlock(HearthclawCrabs.KITCHEN, ChunkSectionLayer.CUTOUT);
        EntityRenderers.register(HearthclawCrabs.TYPE, HearthclawRenderer::new);
        BlockEntityRenderers.register(HearthclawCrabs.CABINET_ENTITY.get(), FoodCabinetRenderer::new);
        BlockEntityRenderers.register(ServingPlates.ENTITY, ServingPlateRenderer::new);
        ServingPlateContents.register();
        FoodCabinetRenderer.registerModels();
        KitchenScreens.register();
        KitchenControls.register();
    }
}
