package yagen.waitmydawn.yagens_mobs.entity.peacock.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import yagen.waitmydawn.yagens_mobs.client.GeoAppearance;
import yagen.waitmydawn.yagens_mobs.client.GeckoLivingRenderer;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacock;
import yagen.waitmydawn.yagens_mobs.entity.peacock.Peacocks;

public final class PeacockRenderer extends GeckoLivingRenderer<Peacock> {
    private PeacockRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    public static void register() {
        EntityRendererRegistry.register(Peacocks.TYPE, PeacockRenderer::new);
        ParticleFactoryRegistry.getInstance().register(Peacocks.GUST, sprites ->
                (option, level, x, y, z, dx, dy, dz, random) -> new WindStreak(level, x, y, z, dx, dy, dz, sprites, random));
    }

    @Override
    protected float getShadowRadius(State state) {
        return .34F;
    }

    @Override
    public boolean shouldRender(Peacock bird, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        return super.shouldRender(bird, frustum, cameraX, cameraY, cameraZ)
                || bird.isMale() && !bird.isBaby() && bird.shouldRender(cameraX, cameraY, cameraZ)
                && frustum.isVisible(bird.getBoundingBox().inflate(bird.showsTrain() ? 1.4 : 1.05));
    }

    private enum Variant {
        MALE("peacock_male"), FEMALE("peacock_female"), JUVENILE("peacock_juvenile");

        final Identifier asset;
        final Identifier texture;

        Variant(String name) {
            asset = Peacocks.id("entity/" + name);
            texture = Peacocks.id("textures/entity/" + name + ".png");
        }

        static Variant of(Peacock entity) {
            return entity.isBaby() ? JUVENILE : entity.isMale() ? MALE : FEMALE;
        }
    }

    private static final class Model extends GeoAppearance<Peacock> {
        @Override protected Identifier selectModel(Peacock entity) { return Variant.of(entity).asset; }
        @Override protected Identifier selectTexture(Peacock entity) { return Variant.of(entity).texture; }
        @Override public Identifier getAnimationResource(Peacock entity) { return Variant.of(entity).asset; }
    }
}
