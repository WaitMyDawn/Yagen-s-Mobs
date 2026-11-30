package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.FoodCabinet;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

public final class FoodCabinetRenderer implements BlockEntityRenderer<FoodCabinet, FoodCabinetRenderer.State> {
    private static final ExtraModelKey<BlockStateModel> LEFT = ExtraModelKey.create(() -> "hearthclaw cabinet left door");
    private static final ExtraModelKey<BlockStateModel> RIGHT = ExtraModelKey.create(() -> "hearthclaw cabinet right door");
    private static final float HINGE_DEPTH = 14.56F / 16F;
    private static final Direction[] DIRECTIONS = Direction.values();
    private final DoorMesh left = new DoorMesh(LEFT);
    private final DoorMesh right = new DoorMesh(RIGHT);

    public FoodCabinetRenderer(BlockEntityRendererProvider.Context context) {}

    static void registerModels() {
        ModelLoadingPlugin.register(plugin -> {
            plugin.addModel(LEFT, SimpleUnbakedExtraModel.blockStateModel(HearthclawCrabs.id("block/hearthclaw_food_cabinet_door_left")));
            plugin.addModel(RIGHT, SimpleUnbakedExtraModel.blockStateModel(HearthclawCrabs.id("block/hearthclaw_food_cabinet_door_right")));
        });
    }

    public static final class State extends BlockEntityRenderState {
        private Direction facing = Direction.NORTH;
        private float swing;
        private CardinalLighting shades = CardinalLighting.DEFAULT;
        private final int[] samples = new int[27];
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(FoodCabinet cabinet, State state, float partialTick, Vec3 camera,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(cabinet, state, partialTick, camera, overlay);
        if (!(cabinet.getLevel() instanceof ClientLevel level)) return;
        state.facing = cabinet.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        float opening = cabinet.doorProgress(partialTick);
        state.swing = 82F * opening * opening * (3 - 2 * opening);
        state.shades = level.cardinalLighting();
        BlockPos pos = cabinet.getBlockPos();
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    sample.set(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
                    state.samples[index(x, y, z)] = LightCoordsUtil.getLightCoords(level, sample);
                }
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        poses.pushPose();
        poses.rotateAround(Axis.YP.rotationDegrees(-state.facing.toYRot()), .5F, 0, .5F);
        Matrix4f orientation = new Matrix4f().translation(.5F, 0, .5F)
                .rotateY(-state.facing.toYRot() * Mth.DEG_TO_RAD).translate(-.5F, 0, -.5F);
        int[] samples = state.samples.clone();
        boolean smooth = Minecraft.getInstance().options.ambientOcclusion().get();
        draw(left, 2.47F / 16F, -state.swing, orientation, samples, state.shades, smooth, poses, nodes);
        draw(right, 13.53F / 16F, state.swing, orientation, samples, state.shades, smooth, poses, nodes);
        poses.popPose();
    }

    private static void draw(DoorMesh mesh, float hinge, float swing, Matrix4f orientation, int[] samples,
                             CardinalLighting shades, boolean smooth, PoseStack poses, SubmitNodeCollector nodes) {
        poses.pushPose();
        poses.rotateAround(Axis.YP.rotationDegrees(swing), hinge, 0, HINGE_DEPTH);
        Matrix4f transform = new Matrix4f(orientation).translate(hinge, 0, HINGE_DEPTH)
                .rotateY(swing * Mth.DEG_TO_RAD).translate(-hinge, 0, -HINGE_DEPTH);
        var quads = mesh.quads();
        nodes.submitCustomGeometry(poses, RenderTypes.solidMovingBlock(), (pose, vertices) -> {
            var lighting = new QuadInstance();
            lighting.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            var normal = new Vector3f();
            var point = new Vector3f();
            for (BakedQuad quad : quads) {
                Direction shadeFace = quad.materialInfo().shadeDirectionOverride();
                if (shadeFace == null) shadeFace = quad.direction();
                transform.transformDirection(normal.set(shadeFace.getStepX(), shadeFace.getStepY(), shadeFace.getStepZ()));
                float shade = normal.x * normal.x * (normal.x >= 0 ? shades.east() : shades.west())
                        + normal.y * normal.y * (normal.y >= 0 ? shades.up() : shades.down())
                        + normal.z * normal.z * (normal.z >= 0 ? shades.south() : shades.north());
                lighting.setColor(ARGB.gray(shade));
                Direction face = quad.direction();
                transform.transformDirection(normal.set(face.getStepX(), face.getStepY(), face.getStepZ()));
                // Sample the rotated face in block space before the camera transform is applied.
                if (smooth) {
                    for (int vertex = 0; vertex < 4; vertex++) {
                        lighting.setLightCoords(vertex, lightAt(transform.transformPosition(point.set(quad.position(vertex))), normal, samples));
                    }
                } else {
                    point.set(quad.position(0)).add(quad.position(2)).mul(.5F);
                    lighting.setLightCoords(lightAt(transform.transformPosition(point), normal, samples));
                }
                vertices.putBakedQuad(pose, quad, lighting);
            }
        });
        poses.popPose();
    }

    private static int lightAt(Vector3f point, Vector3f normal, int[] samples) {
        int x = Mth.clamp(Mth.floor(point.x + normal.x * .03F), -1, 1);
        int y = Mth.clamp(Mth.floor(point.y + normal.y * .03F), -1, 1);
        int z = Mth.clamp(Mth.floor(point.z + normal.z * .03F), -1, 1);
        return samples[index(x, y, z)];
    }

    private static int index(int x, int y, int z) {
        return (x + 1) * 9 + (y + 1) * 3 + z + 1;
    }

    private static final class DoorMesh {
        private final ExtraModelKey<BlockStateModel> key;
        private BlockStateModel model;
        private List<BakedQuad> quads = List.of();

        private DoorMesh(ExtraModelKey<BlockStateModel> key) {
            this.key = key;
        }

        private List<BakedQuad> quads() {
            BlockStateModel current = Minecraft.getInstance().getModelManager().getModel(key);
            if (current == null) return List.of();
            if (current != model) {
                model = current;
                var parts = new ArrayList<BlockStateModelPart>();
                model.collectParts(RandomSource.create(42), parts);
                var result = new ArrayList<BakedQuad>();
                for (BlockStateModelPart part : parts) {
                    for (Direction direction : DIRECTIONS) result.addAll(part.getQuads(direction));
                    result.addAll(part.getQuads(null));
                }
                quads = List.copyOf(result);
            }
            return quads;
        }
    }
}
