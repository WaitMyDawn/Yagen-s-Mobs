package yagen.waitmydawn.yagens_mobs.entity.weaverspider.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.MonocleSnapshot;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverPattern;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpider;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpiders;

public final class WeaverSpiderRenderer extends GeoEntityRenderer<WeaverSpider> {
    private WeaverSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .50F;
    }

    public static void register() {
        EntityRendererRegistry.register(WeaverSpiders.TYPE, WeaverSpiderRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(MonocleSnapshot.TYPE,
                (payload, context) -> context.client().execute(() -> WeaverMonocleView.open(payload.pages())));
    }

    @Override
    protected void applyRotations(WeaverSpider spider, PoseStack stack, float age, float yaw, float partialTick, float scale) {
        if (!spider.hasSurfacePose()) {
            super.applyRotations(spider, stack, age, yaw, partialTick, scale);
            return;
        }
        var pose = spider.renderSurfacePose(partialTick);
        float up = Math.abs(pose.transform(new Vector3f(0, 1, 0)).y);
        float radius = Mth.lerp(up, spider.getBbWidth() * .5F, spider.getBbHeight() * .5F);
        stack.translate(0, spider.getBbHeight() * .5F, 0);
        stack.mulPose(pose);
        stack.translate(0, -radius, 0);
    }

    private record Appearance(ResourceLocation geo, ResourceLocation texture) {}

    private static final class Model extends GeoModel<WeaverSpider> {
        private static final Map<WeaverPattern, Appearance> ADULT = appearances("adult");
        private static final Map<WeaverPattern, Appearance> YOUNG = appearances("juvenile");
        private static final ResourceLocation ADULT_ANIMATION = animation("adult");
        private static final ResourceLocation YOUNG_ANIMATION = animation("juvenile");

        private static ResourceLocation animation(String age) {
            return WeaverSpiders.id("animations/entity/weaver_spider/" + age + ".animation.json");
        }

        private static Map<WeaverPattern, Appearance> appearances(String age) {
            var assets = new EnumMap<WeaverPattern, Appearance>(WeaverPattern.class);
            for (var pattern : WeaverPattern.values()) {
                String path = "entity/weaver_spider/weaver_spider_" + pattern.id() + "_" + age;
                assets.put(pattern, new Appearance(WeaverSpiders.id("geo/" + path + ".geo.json"),
                        WeaverSpiders.id("textures/" + path + ".png")));
            }
            return assets;
        }

        private Appearance appearance(WeaverSpider spider) {
            return (spider.isBaby() ? YOUNG : ADULT).get(spider.pattern());
        }

        @Override
        public ResourceLocation getModelResource(WeaverSpider spider) {
            return appearance(spider).geo();
        }

        @Override
        public ResourceLocation getTextureResource(WeaverSpider spider) {
            return appearance(spider).texture();
        }

        @Override
        public ResourceLocation getAnimationResource(WeaverSpider spider) {
            return spider.isBaby() ? YOUNG_ANIMATION : ADULT_ANIMATION;
        }
    }
}
