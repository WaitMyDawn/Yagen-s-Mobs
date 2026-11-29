package yagen.waitmydawn.yagens_mobs.entity.coralfish.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFish;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFishes;

public final class CoralFishRenderer extends GeoEntityRenderer<CoralFish> {
    private CoralFishRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    public static void register() {
        EntityRendererRegistry.register(CoralFishes.TYPE, CoralFishRenderer::new);
    }

    @Override
    public void render(CoralFish fish, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        float scale = fish.getAgeScale();
        shadowRadius = .24F * scale;
        poses.pushPose();
        poses.scale(scale, scale, scale);
        super.render(fish, yaw, partialTick, poses, buffers, light);
        poses.popPose();
    }

    @Override
    protected void applyRotations(CoralFish fish, PoseStack poses, float age, float yaw, float partialTick, float scale) {
        super.applyRotations(fish, poses, age, Mth.rotLerp(partialTick, fish.yRotO, fish.getYRot()), partialTick, scale);
        if (fish.isInWater() && fish.isAlive()) {
            float pitch = Mth.rotLerp(partialTick, fish.xRotO, fish.getXRot());
            poses.mulPose(Axis.XP.rotationDegrees(Mth.clamp(-pitch, -38, 38)));
        }
    }

    private static final class Model extends GeoModel<CoralFish> {
        private static final ResourceLocation ANIMATION = CoralFishes.id("animations/entity/coral_fish.animation.json");

        @Override
        public ResourceLocation getModelResource(CoralFish fish) {
            return fish.variant().model();
        }

        @Override
        public ResourceLocation getTextureResource(CoralFish fish) {
            return fish.variant().texture();
        }

        @Override
        public ResourceLocation getAnimationResource(CoralFish fish) {
            return ANIMATION;
        }
    }
}
