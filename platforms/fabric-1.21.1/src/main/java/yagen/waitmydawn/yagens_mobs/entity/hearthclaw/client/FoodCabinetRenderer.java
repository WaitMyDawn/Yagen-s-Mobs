package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.FoodCabinet;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

public final class FoodCabinetRenderer implements BlockEntityRenderer<FoodCabinet> {
    private static final ResourceLocation LEFT = doorModel("left");
    private static final ResourceLocation RIGHT = doorModel("right");
    private static final float OPEN_ANGLE = 82F;
    private static final float HINGE_DEPTH = 14.56F / 16;
    private static final Direction[] FACES = Direction.values();
    private final RandomSource random = RandomSource.create(42);
    private final Matrix4f orientation = new Matrix4f();
    private final Matrix4f hingeTransform = new Matrix4f();
    private final Vector3f position = new Vector3f();
    private final Vector3f normal = new Vector3f();
    private final DoorQuads[][][] resting = new DoorQuads[2][FACES.length][2];

    private FoodCabinetRenderer(BlockEntityRendererProvider.Context context) {}

    private static ResourceLocation doorModel(String side) {
        return HearthclawCrabs.id("block/hearthclaw_food_cabinet_door_" + side);
    }

    static void register() {
        ModelLoadingPlugin.register(context -> context.addModels(LEFT, RIGHT));
        BlockEntityRenderers.register(HearthclawCrabs.CABINET_ENTITY.get(), FoodCabinetRenderer::new);
    }

    @Override
    public void render(FoodCabinet cabinet, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (cabinet.getLevel() == null) return;
        float t = cabinet.doorProgress(partialTick);
        float swing = OPEN_ANGLE * t * t * (3 - 2 * t);
        var direction = cabinet.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        orientation.translation(.5F, 0, .5F).rotateY(-direction.toYRot() * Mth.DEG_TO_RAD).translate(-.5F, 0, -.5F);
        var buffer = buffers.getBuffer(RenderType.cutout());
        drawDoor(cabinet, LEFT, 2.47F / 16, -swing, resting[0][direction.ordinal()], poses, buffer, overlay);
        drawDoor(cabinet, RIGHT, 13.53F / 16, swing, resting[1][direction.ordinal()], poses, buffer, overlay);
    }

    private void drawDoor(FoodCabinet cabinet, ResourceLocation id, float hinge, float angle, DoorQuads[] resting,
                          PoseStack poses, VertexConsumer buffer, int overlay) {
        var client = Minecraft.getInstance();
        var baked = ((FabricBakedModelManager) client.getModelManager()).getModel(id);
        int rest = angle == 0 ? 0 : Math.abs(angle) == OPEN_ANGLE ? 1 : -1;
        DoorQuads geometry = rest < 0 ? null : resting[rest];
        if (geometry == null || geometry.delegate() != baked) {
            geometry = doorGeometry(baked, hinge, angle);
            if (rest >= 0) resting[rest] = geometry;
        }
        // Sample light from the transformed geometry at the cabinet's position, even when the geometry is cached.
        client.getBlockRenderer().getModelRenderer().tesselateBlock(cabinet.getLevel(), geometry, cabinet.getBlockState(),
                cabinet.getBlockPos(), poses, buffer, false, random, 42, overlay);
    }

    private DoorQuads doorGeometry(BakedModel baked, float hinge, float angle) {
        hingeTransform.set(orientation).translate(hinge, 0, HINGE_DEPTH)
                .rotateY(angle * Mth.DEG_TO_RAD).translate(-hinge, 0, -HINGE_DEPTH);
        var quads = new ArrayList<BakedQuad>();
        for (Direction face : FACES) {
            random.setSeed(42);
            for (BakedQuad quad : baked.getQuads(null, face, random)) quads.add(transform(quad));
        }
        random.setSeed(42);
        for (BakedQuad quad : baked.getQuads(null, null, random)) quads.add(transform(quad));
        return new DoorQuads(baked, quads);
    }

    private BakedQuad transform(BakedQuad quad) {
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        for (int vertex = 0; vertex < 4; vertex++) {
            int index = vertex * stride;
            position.set(Float.intBitsToFloat(vertices[index]), Float.intBitsToFloat(vertices[index + 1]),
                    Float.intBitsToFloat(vertices[index + 2]));
            hingeTransform.transformPosition(position);
            vertices[index] = Float.floatToRawIntBits(position.x);
            vertices[index + 1] = Float.floatToRawIntBits(position.y);
            vertices[index + 2] = Float.floatToRawIntBits(position.z);
        }
        Direction original = quad.getDirection();
        normal.set(original.getStepX(), original.getStepY(), original.getStepZ());
        hingeTransform.transformDirection(normal);
        var direction = Direction.getNearest(normal.x, normal.y, normal.z);
        return new BakedQuad(vertices, quad.getTintIndex(), direction, quad.getSprite(), quad.isShade());
    }

    private record DoorQuads(BakedModel delegate, List<BakedQuad> quads) implements BakedModel {
        @Override public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random) {
            return face == null ? quads : List.of();
        }
        @Override public boolean useAmbientOcclusion() { return delegate.useAmbientOcclusion(); }
        @Override public boolean isGui3d() { return delegate.isGui3d(); }
        @Override public boolean usesBlockLight() { return delegate.usesBlockLight(); }
        @Override public boolean isCustomRenderer() { return false; }
        @Override public TextureAtlasSprite getParticleIcon() { return delegate.getParticleIcon(); }
        @Override public ItemTransforms getTransforms() { return delegate.getTransforms(); }
        @Override public ItemOverrides getOverrides() { return delegate.getOverrides(); }
    }
}
