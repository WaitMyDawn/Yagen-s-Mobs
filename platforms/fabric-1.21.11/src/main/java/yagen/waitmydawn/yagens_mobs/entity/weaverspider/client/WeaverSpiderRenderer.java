package yagen.waitmydawn.yagens_mobs.entity.weaverspider.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import yagen.waitmydawn.yagens_mobs.client.GeoAppearance;
import yagen.waitmydawn.yagens_mobs.client.GeckoLivingRenderer;
import yagen.waitmydawn.yagens_mobs.client.RenderPose;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverPattern;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpider;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpiders;

public final class WeaverSpiderRenderer extends GeckoLivingRenderer<WeaverSpider> {
    private static final DataTicket<SurfacePose> SURFACE_POSE =
            DataTicket.create("yagens_mobs:weaver_surface_pose", SurfacePose.class);

    private WeaverSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    public static void register() {
        EntityRendererRegistry.register(WeaverSpiders.TYPE, WeaverSpiderRenderer::new);
    }

    @Override
    protected float getShadowRadius(State state) {
        return .50F;
    }

    @Override
    public void addRenderData(WeaverSpider spider, Void related, State state, float partialTick) {
        super.addRenderData(spider, related, state, partialTick);
        if (spider.hasSurfacePose()) {
            var rotation = spider.renderSurfacePose(partialTick);
            float halfHeight = spider.getBbHeight() * .5F;
            float up = Math.abs(rotation.transform(new Vector3f(0, 1, 0)).y);
            float radius = Mth.lerp(up, spider.getBbWidth() * .5F, halfHeight);
            state.addGeckolibData(SURFACE_POSE, new SurfacePose(rotation, halfHeight, radius));
        }
    }

    @Override
    protected void applyRotations(RenderPassInfo<State> pass, PoseStack poses, float yaw) {
        if (!pass.renderState().hasGeckolibData(SURFACE_POSE)) {
            super.applyRotations(pass, poses, yaw);
            return;
        }
        var pose = pass.getGeckolibData(SURFACE_POSE);
        poses.translate(0, pose.halfHeight(), 0);
        RenderPose.rotate(poses, pose.rotation());
        poses.translate(0, -pose.radius(), 0);
    }

    private record SurfacePose(Quaternionf rotation, float halfHeight, float radius) {}

    private record Appearance(Identifier geo, Identifier texture) {}

    private static final class Model extends GeoAppearance<WeaverSpider> {
        private static final Map<WeaverPattern, Appearance> ADULT = appearances("adult");
        private static final Map<WeaverPattern, Appearance> YOUNG = appearances("juvenile");
        private static final Identifier ADULT_ANIMATION = animation("adult");
        private static final Identifier YOUNG_ANIMATION = animation("juvenile");

        private static Identifier animation(String age) {
            return WeaverSpiders.id("entity/weaver_spider/" + age);
        }

        private static Map<WeaverPattern, Appearance> appearances(String age) {
            var assets = new EnumMap<WeaverPattern, Appearance>(WeaverPattern.class);
            for (var pattern : WeaverPattern.values()) {
                String path = "entity/weaver_spider/weaver_spider_" + pattern.id() + "_" + age;
                assets.put(pattern, new Appearance(WeaverSpiders.id(path), WeaverSpiders.id("textures/" + path + ".png")));
            }
            return assets;
        }

        private Appearance appearance(WeaverSpider spider) {
            return (spider.isBaby() ? YOUNG : ADULT).get(spider.pattern());
        }

        @Override protected Identifier selectModel(WeaverSpider spider) { return appearance(spider).geo(); }
        @Override protected Identifier selectTexture(WeaverSpider spider) { return appearance(spider).texture(); }
        @Override public Identifier getAnimationResource(WeaverSpider spider) { return spider.isBaby() ? YOUNG_ANIMATION : ADULT_ANIMATION; }
    }
}
