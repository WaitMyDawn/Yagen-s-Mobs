package yagen.waitmydawn.yagens_mobs.entity.coralfish.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import yagen.waitmydawn.yagens_mobs.client.GeoAppearance;
import yagen.waitmydawn.yagens_mobs.client.GeckoLivingRenderer;
import yagen.waitmydawn.yagens_mobs.client.RenderPose;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFish;
import yagen.waitmydawn.yagens_mobs.entity.coralfish.CoralFishes;

public final class CoralFishRenderer extends GeckoLivingRenderer<CoralFish> {
    private static final DataTicket<Orientation> ORIENTATION =
            DataTicket.create("yagens_mobs:coral_fish_orientation", Orientation.class);

    private CoralFishRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
    }

    public static void register() {
        EntityRendererRegistry.register(CoralFishes.TYPE, CoralFishRenderer::new);
    }

    @Override
    public void addRenderData(CoralFish fish, Void related, State state, float partialTick) {
        super.addRenderData(fish, related, state, partialTick);
        float yaw = Mth.rotLerp(partialTick, fish.yRotO, fish.getYRot());
        float pitch = fish.isInWater() && fish.isAlive() ? Mth.rotLerp(partialTick, fish.xRotO, fish.getXRot()) : 0;
        state.addGeckolibData(ORIENTATION, new Orientation(yaw, pitch, fish.getAgeScale()));
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<State> pass, float width, float height) {
        float scale = pass.getGeckolibData(ORIENTATION).scale();
        super.scaleModelForRender(pass, width * scale, height * scale);
    }

    @Override
    protected float getShadowRadius(State state) {
        return state.isBaby ? .12F : .24F;
    }

    @Override
    protected void applyRotations(RenderPassInfo<State> pass, PoseStack poses, float yaw) {
        var orientation = pass.getGeckolibData(ORIENTATION);
        super.applyRotations(pass, poses, orientation.yaw());
        RenderPose.rotate(poses, Axis.XP.rotationDegrees(Mth.clamp(-orientation.pitch(), -38, 38)));
    }

    private record Orientation(float yaw, float pitch, float scale) {}

    private static final class Model extends GeoAppearance<CoralFish> {
        @Override
        protected Identifier selectModel(CoralFish fish) {
            return fish.variant().model();
        }

        @Override
        protected Identifier selectTexture(CoralFish fish) {
            return fish.variant().texture();
        }

        @Override
        public Identifier getAnimationResource(CoralFish fish) {
            return CoralFishes.id("entity/coral_fish");
        }
    }
}
