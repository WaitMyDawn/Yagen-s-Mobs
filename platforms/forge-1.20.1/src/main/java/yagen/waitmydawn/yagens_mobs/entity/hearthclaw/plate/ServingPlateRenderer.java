package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.EntityRenderersEvent;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ServingPlateRenderer implements BlockEntityRenderer<ServingPlate> {
    private static final float ICON_SIZE = .40F;
    private static final float FAN_STEP = ICON_SIZE / 8F;
    private static final float FAN_DEPTH_STEP = .009F;
    private static final float UPRIGHT_BASE = .078F;
    private final net.minecraft.client.renderer.entity.ItemRenderer items;

    private ServingPlateRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ServingPlates.ENTITY.get(), ServingPlateRenderer::new);
    }

    @Override
    public void render(ServingPlate plate, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (plate.count() == 0) return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        boolean upright = ClientConfigs.HEARTHCLAW_PLATE_DISPLAY.get() == ClientConfigs.PlateDisplay.UPRIGHT;
        pose.pushPose();
        if (upright) {
            Vec3 center = Vec3.atBottomCenterOf(plate.getBlockPos()).add(0, .25, 0);
            Vec3 view = camera.getPosition().subtract(center);
            double horizontal = Math.hypot(view.x, view.z);
            float yaw = horizontal < 1E-5 ? -camera.getYRot() * Mth.DEG_TO_RAD : (float) Math.atan2(view.x, view.z);
            float pitch = (float) Math.atan2(Math.max(0, view.y), horizontal);
            float fanDepth = (plate.count() - 1) * FAN_DEPTH_STEP;
            // Keep the lower edge near the dish as the row tilts toward a camera above it.
            float height = UPRIGHT_BASE + ICON_SIZE * .45F * Mth.cos(pitch) + fanDepth * Mth.sin(pitch);
            pose.translate(.5, height, .5);
            pose.mulPose(Axis.YP.rotation(yaw));
            pose.mulPose(Axis.XP.rotation(-pitch));
        } else {
            pose.translate(.5, .088, .5);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
        }
        for (int i = 0; i < plate.count(); i++) {
            pose.pushPose();
            if (upright) {
                int behind = plate.count() - 1 - i;
                int band = (behind + 1) / 2;
                float side = (behind % 2 == 1 ? -1 : 1) * band * FAN_STEP;
                pose.translate(side, 0, -behind * FAN_DEPTH_STEP);
            } else {
                pose.translate(0, 0, i * .022);
                pose.mulPose(Axis.ZP.rotation(plate.foodYaw(i)));
            }
            pose.scale(ICON_SIZE, ICON_SIZE, ICON_SIZE);
            items.renderStatic(plate.food(i), ItemDisplayContext.GUI, light, overlay, pose, buffers, plate.getLevel(), i);
            pose.popPose();
        }
        pose.popPose();
    }
}
