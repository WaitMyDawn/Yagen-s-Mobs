package yagen.waitmydawn.yagens_mobs.entity.weaverspider.client;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import yagen.waitmydawn.yagens_mobs.client.GeoAppearance;
import yagen.waitmydawn.yagens_mobs.client.GeckoLivingRenderer;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverPattern;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpider;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpiders;

public final class WeaverSpiderRenderer extends GeckoLivingRenderer<WeaverSpider> {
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
