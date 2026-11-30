package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.lighting.FlatQuadLighter;
import net.neoforged.neoforge.client.model.lighting.QuadLighter;
import net.neoforged.neoforge.client.model.lighting.SmoothQuadLighter;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.FoodCabinet;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT)
public final class FoodCabinetRenderer implements BlockEntityRenderer<FoodCabinet> {
    private static final ModelResourceLocation LEFT = doorModel("left");
    private static final ModelResourceLocation RIGHT = doorModel("right");
    private static final float OPEN_ANGLE = 82F;
    private static final float HINGE_DEPTH = 14.56F / 16;
    private static final Direction[] FACES = Direction.values();
    private final QuadLighter smoothLight = new SmoothQuadLighter(Minecraft.getInstance().getBlockColors());
    private final QuadLighter flatLight = new FlatQuadLighter(Minecraft.getInstance().getBlockColors());
    private final RandomSource random = RandomSource.create(42);
    private final Matrix4f orientation = new Matrix4f();
    private final Matrix4f hingeTransform = new Matrix4f();
    private final int[] lightingVertices = new int[4 * IQuadTransformer.STRIDE];
    private final Vector3f position = new Vector3f();

    private FoodCabinetRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelResourceLocation doorModel(String side) {
        return ModelResourceLocation.standalone(HearthclawCrabs.id("block/hearthclaw_food_cabinet_door_" + side));
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        event.register(LEFT);
        event.register(RIGHT);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HearthclawCrabs.CABINET_ENTITY.get(), FoodCabinetRenderer::new);
    }

    @Override
    public void render(FoodCabinet cabinet, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var level = cabinet.getLevel();
        if (level == null) return;
        var state = cabinet.getBlockState();
        var lighter = Minecraft.useAmbientOcclusion() ? smoothLight : flatLight;
        lighter.reset();
        lighter.setup(level, cabinet.getBlockPos(), state);
        float t = cabinet.doorProgress(partialTick);
        float swing = OPEN_ANGLE * t * t * (3 - 2 * t);
        float direction = state.getValue(HorizontalDirectionalBlock.FACING).toYRot();
        orientation.translation(.5F, 0, .5F).rotateY(-direction * Mth.DEG_TO_RAD).translate(-.5F, 0, -.5F);
        var buffer = buffers.getBuffer(RenderType.cutout());
        drawDoor(LEFT, 2.47F / 16, -swing, poses, buffer, lighter, overlay);
        drawDoor(RIGHT, 13.53F / 16, swing, poses, buffer, lighter, overlay);
    }

    private void drawDoor(ModelResourceLocation id, float hinge, float angle, PoseStack poses,
                          VertexConsumer buffer, QuadLighter lighter, int overlay) {
        hingeTransform.set(orientation).translate(hinge, 0, HINGE_DEPTH)
                .rotateY(angle * Mth.DEG_TO_RAD).translate(-hinge, 0, -HINGE_DEPTH);
        poses.pushPose();
        poses.mulPose(hingeTransform);
        var baked = Minecraft.getInstance().getModelManager().getModel(id);
        for (Direction face : FACES) {
            random.setSeed(42);
            for (BakedQuad quad : baked.getQuads(null, face, random, ModelData.EMPTY, RenderType.cutout())) {
                drawLitQuad(quad, poses.last(), buffer, lighter, overlay);
            }
        }
        random.setSeed(42);
        for (BakedQuad quad : baked.getQuads(null, null, random, ModelData.EMPTY, RenderType.cutout())) {
            drawLitQuad(quad, poses.last(), buffer, lighter, overlay);
        }
        poses.popPose();
    }

    private void drawLitQuad(BakedQuad quad, PoseStack.Pose pose, VertexConsumer buffer, QuadLighter lighter, int overlay) {
        // Light samples use world-facing geometry relative to the block, before the camera pose is applied.
        System.arraycopy(quad.getVertices(), 0, lightingVertices, 0, lightingVertices.length);
        for (int vertex = 0; vertex < 4; vertex++) {
            int offset = vertex * IQuadTransformer.STRIDE;
            int xyz = offset + IQuadTransformer.POSITION;
            position.set(Float.intBitsToFloat(lightingVertices[xyz]), Float.intBitsToFloat(lightingVertices[xyz + 1]),
                    Float.intBitsToFloat(lightingVertices[xyz + 2]));
            hingeTransform.transformPosition(position);
            lightingVertices[xyz] = Float.floatToRawIntBits(position.x);
            lightingVertices[xyz + 1] = Float.floatToRawIntBits(position.y);
            lightingVertices[xyz + 2] = Float.floatToRawIntBits(position.z);
            lightingVertices[offset + IQuadTransformer.NORMAL] = 0;
        }
        lighter.computeLightingForQuad(lightingVertices, quad.isShade());
        buffer.putBulkData(pose, quad, lighter.getComputedBrightness(), 1, 1, 1, 1,
                lighter.getComputedLightmap(), overlay, true);
    }
}
