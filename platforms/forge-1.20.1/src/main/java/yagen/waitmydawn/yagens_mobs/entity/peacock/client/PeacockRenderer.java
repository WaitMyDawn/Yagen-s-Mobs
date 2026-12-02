package yagen.waitmydawn.yagens_mobs.entity.peacock.client;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacock;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacocks;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PeacockRenderer extends GeoEntityRenderer<Peacock> {
    private PeacockRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .34F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Peacocks.TYPE.get(), PeacockRenderer::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Peacocks.GUST.get(), sprites ->
                (option, level, x, y, z, dx, dy, dz) -> new WindStreak(level, x, y, z, dx, dy, dz, sprites));
    }

    @Override
    public boolean shouldRender(Peacock bird, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return super.shouldRender(bird, frustum, cameraX, cameraY, cameraZ)
                || bird.isMale() && !bird.isBaby() && bird.shouldRender(cameraX, cameraY, cameraZ)
                && frustum.isVisible(bird.getBoundingBox().inflate(bird.showsTrain() ? 1.4 : 1.05));
    }

    private enum Variant {
        MALE("peacock_male"), FEMALE("peacock_female"), JUVENILE("peacock_juvenile");

        final ResourceLocation model;
        final ResourceLocation texture;
        final ResourceLocation animations;

        Variant(String name) {
            model = Peacocks.id("geo/entity/" + name + ".geo.json");
            texture = Peacocks.id("textures/entity/" + name + ".png");
            animations = Peacocks.id("animations/entity/" + name + ".animation.json");
        }

        static Variant of(Peacock entity) {
            return entity.isBaby() ? JUVENILE : entity.isMale() ? MALE : FEMALE;
        }
    }

    private static final class Model extends GeoModel<Peacock> {
        @Override public ResourceLocation getModelResource(Peacock entity) { return Variant.of(entity).model; }
        @Override public ResourceLocation getTextureResource(Peacock entity) { return Variant.of(entity).texture; }
        @Override public ResourceLocation getAnimationResource(Peacock entity) { return Variant.of(entity).animations; }
    }
}
