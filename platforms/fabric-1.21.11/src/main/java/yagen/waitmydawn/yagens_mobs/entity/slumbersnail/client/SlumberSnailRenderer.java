package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.client;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import yagen.waitmydawn.yagens_mobs.client.GeoAppearance;
import yagen.waitmydawn.yagens_mobs.client.GeckoLivingRenderer;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnail;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnails;

public final class SlumberSnailRenderer extends GeckoLivingRenderer<SlumberSnail> {
    private SlumberSnailRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    public static void register() {
        EntityRendererRegistry.register(SlumberSnails.TYPE, SlumberSnailRenderer::new);
        EntityRendererRegistry.register(SlumberSnails.CLOUD, NoopRenderer::new);
    }

    @Override
    protected float getShadowRadius(State state) {
        return .42F;
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0;
    }

    private static final class Model extends GeoAppearance<SlumberSnail> {
        @Override
        protected Identifier selectModel(SlumberSnail snail) {
            return SlumberSnails.id("entity/slumber_snail");
        }

        @Override
        protected Identifier selectTexture(SlumberSnail snail) {
            return SlumberSnails.id("textures/entity/slumber_snail.png");
        }

        @Override
        public Identifier getAnimationResource(SlumberSnail snail) {
            return SlumberSnails.id("entity/slumber_snail");
        }
    }
}

