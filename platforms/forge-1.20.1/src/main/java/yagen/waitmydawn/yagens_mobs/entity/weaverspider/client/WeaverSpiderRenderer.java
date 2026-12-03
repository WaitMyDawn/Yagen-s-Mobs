package yagen.waitmydawn.yagens_mobs.entity.weaverspider.client;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverPattern;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpider;
import yagen.waitmydawn.yagens_mobs.entity.weaverspider.WeaverSpiders;

@Mod.EventBusSubscriber(modid = ModIdentity.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WeaverSpiderRenderer extends GeoEntityRenderer<WeaverSpider> {
    private WeaverSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .50F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WeaverSpiders.TYPE.get(), WeaverSpiderRenderer::new);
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
