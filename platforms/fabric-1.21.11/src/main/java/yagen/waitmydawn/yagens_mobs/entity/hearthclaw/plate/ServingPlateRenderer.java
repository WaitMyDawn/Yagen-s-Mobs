package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.plate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;

public final class ServingPlateRenderer implements BlockEntityRenderer<ServingPlate, ServingPlateRenderer.State> {
    private static final float ICON_SIZE = .40F;
    private static final float FAN_STEP = ICON_SIZE / 8F;
    private static final float FAN_DEPTH_STEP = .009F;
    private static final float UPRIGHT_BASE = .078F;
    private final ItemModelResolver items;

    public ServingPlateRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState[] icons = new ItemStackRenderState[ServingPlate.CAPACITY];
        private final float[] yaws = new float[ServingPlate.CAPACITY];
        private int count;
        private Vec3 view = Vec3.ZERO;
        private boolean upright;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ServingPlate plate, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(plate, state, partialTick, camera, overlay);
        state.count = plate.count();
        state.upright = ClientConfigs.HEARTHCLAW_PLATE_DISPLAY.get() == ClientConfigs.PlateDisplay.UPRIGHT;
        state.view = camera.subtract(Vec3.atBottomCenterOf(plate.getBlockPos()).add(0, .25, 0));
        for (int i = 0; i < state.count; i++) {
            if (state.icons[i] == null) state.icons[i] = new ItemStackRenderState();
            items.updateForTopItem(state.icons[i], plate.food(i), ItemDisplayContext.GUI, plate.getLevel(), null, i);
            state.yaws[i] = plate.foodYaw(i);
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        if (state.count == 0) return;
        poses.pushPose();
        if (state.upright) {
            double horizontal = Math.hypot(state.view.x, state.view.z);
            float yaw;
            if (horizontal < 1E-5) {
                var right = camera.orientation.transform(new Vector3f(1, 0, 0));
                yaw = (float) Math.atan2(-right.z, right.x);
            } else {
                yaw = (float) Math.atan2(state.view.x, state.view.z);
            }
            float pitch = (float) Math.atan2(Math.max(0, state.view.y), horizontal);
            float fanDepth = (state.count - 1) * FAN_DEPTH_STEP;
            // Keep the lower edge near the dish as the row tilts toward a camera above it.
            float height = UPRIGHT_BASE + ICON_SIZE * .45F * Mth.cos(pitch) + fanDepth * Mth.sin(pitch);
            poses.translate(.5F, height, .5F);
            poses.mulPose(Axis.YP.rotation(yaw));
            poses.mulPose(Axis.XP.rotation(-pitch));
        } else {
            poses.translate(.5F, .088F, .5F);
            poses.mulPose(Axis.XP.rotationDegrees(-90));
        }
        for (int i = 0; i < state.count; i++) {
            poses.pushPose();
            if (state.upright) {
                int behind = state.count - 1 - i;
                int band = (behind + 1) / 2;
                float side = (behind % 2 == 1 ? -1 : 1) * band * FAN_STEP;
                poses.translate(side, 0, -behind * FAN_DEPTH_STEP);
            } else {
                poses.translate(0, 0, i * .022F);
                poses.mulPose(Axis.ZP.rotation(state.yaws[i]));
            }
            poses.scale(ICON_SIZE, ICON_SIZE, ICON_SIZE);
            state.icons[i].submit(poses, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poses.popPose();
        }
        poses.popPose();
    }
}
