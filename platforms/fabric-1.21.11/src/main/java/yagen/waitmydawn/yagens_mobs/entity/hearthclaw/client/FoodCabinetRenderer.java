package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.FoodCabinet;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

public final class FoodCabinetRenderer implements BlockEntityRenderer<FoodCabinet, FoodCabinetRenderer.State> {
    private static final ExtraModelKey<BlockStateModel> LEFT = ExtraModelKey.create(() -> "hearthclaw cabinet left door");
    private static final ExtraModelKey<BlockStateModel> RIGHT = ExtraModelKey.create(() -> "hearthclaw cabinet right door");
    private static final float HINGE_DEPTH = 14.56F / 16;
    private static final Direction[] DIRECTIONS = Direction.values();

    public FoodCabinetRenderer(BlockEntityRendererProvider.Context context) {}

    static void registerModels() {
        ModelLoadingPlugin.register(plugin -> {
            plugin.addModel(LEFT, SimpleUnbakedExtraModel.blockStateModel(HearthclawCrabs.id("block/hearthclaw_food_cabinet_door_left")));
            plugin.addModel(RIGHT, SimpleUnbakedExtraModel.blockStateModel(HearthclawCrabs.id("block/hearthclaw_food_cabinet_door_right")));
        });
    }

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float swing;
        int light;
        float[] shades = new float[DIRECTIONS.length];
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(FoodCabinet cabinet, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(cabinet, state, partialTick, camera, overlay);
        var level = cabinet.getLevel();
        if (level == null) return;
        state.facing = cabinet.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        float opening = cabinet.doorProgress(partialTick);
        state.swing = 82F * opening * opening * (3 - 2 * opening);
        state.light = LevelRenderer.getLightColor(level, cabinet.getBlockPos());
        for (Direction direction : DIRECTIONS) {
            state.shades[direction.ordinal()] = level.getShade(direction, true);
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        poses.pushPose();
        poses.rotateAround(Axis.YP.rotationDegrees(-state.facing.toYRot()), .5F, 0, .5F);
        draw(LEFT, 2.47F / 16, -state.swing, state, poses, nodes);
        draw(RIGHT, 13.53F / 16, state.swing, state, poses, nodes);
        poses.popPose();
    }

    private void draw(ExtraModelKey<BlockStateModel> key, float hinge, float swing, State state, PoseStack poses,
                      SubmitNodeCollector nodes) {
        poses.pushPose();
        poses.rotateAround(Axis.YP.rotationDegrees(swing), hinge, 0, HINGE_DEPTH);
        var model = Minecraft.getInstance().getModelManager().getModel(key);
        var parts = model.collectParts(RandomSource.create(42));
        var normalRotation = Axis.YP.rotationDegrees(swing - state.facing.toYRot());
        var shades = state.shades.clone();
        int light = state.light;
        nodes.submitCustomGeometry(poses, RenderTypes.solidMovingBlock(), (pose, vertices) -> {
            for (var part : parts) {
                for (Direction face : DIRECTIONS) renderFace(part.getQuads(face), pose, vertices, normalRotation, shades, light);
                renderFace(part.getQuads(null), pose, vertices, normalRotation, shades, light);
            }
        });
        poses.popPose();
    }

    private static void renderFace(java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads, PoseStack.Pose pose,
                                   com.mojang.blaze3d.vertex.VertexConsumer vertices, org.joml.Quaternionf rotation,
                                   float[] shades, int light) {
        for (var quad : quads) {
            Direction face = quad.direction();
            Vector3f normal = rotation.transform(new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ()));
            float shade = quad.shade() ? shades[Direction.getApproximateNearest(normal.x, normal.y, normal.z).ordinal()] : 1;
            vertices.putBulkData(pose, quad, shade, shade, shade, 1, light, OverlayTexture.NO_OVERLAY);
        }
    }
}
