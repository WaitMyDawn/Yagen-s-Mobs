package yagen.waitmydawn.yagens_mobs.entity.slumbersnail.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnail;
import yagen.waitmydawn.yagens_mobs.entity.slumbersnail.SlumberSnails;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SlumberSnailRenderer extends GeoEntityRenderer<SlumberSnail> {
    private SlumberSnailRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .42F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SlumberSnails.TYPE.get(), SlumberSnailRenderer::new);
        event.registerEntityRenderer(SlumberSnails.CLOUD.get(), NoopRenderer::new);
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
