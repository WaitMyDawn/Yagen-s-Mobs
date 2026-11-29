package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnail;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnails;

public final class SlumberSnailRenderer extends GeoEntityRenderer<SlumberSnail> {
    private SlumberSnailRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .42F;
    }

    public static void register() {
        EntityRendererRegistry.register(SlumberSnails.TYPE, SlumberSnailRenderer::new);
        EntityRendererRegistry.register(SlumberSnails.CLOUD, NoopRenderer::new);
    }

    @Override
    protected float getDeathMaxRotation(SlumberSnail entity) {
        return 0;
    }

    private static final class Model extends GeoModel<SlumberSnail> {
        @Override
        public ResourceLocation getModelResource(SlumberSnail entity) {
            return SlumberSnails.id("geo/entity/slumber_snail.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(SlumberSnail entity) {
            return SlumberSnails.id("textures/entity/slumber_snail.png");
        }

        @Override
        public ResourceLocation getAnimationResource(SlumberSnail entity) {
            return SlumberSnails.id("animations/entity/slumber_snail.animation.json");
        }
    }
}
