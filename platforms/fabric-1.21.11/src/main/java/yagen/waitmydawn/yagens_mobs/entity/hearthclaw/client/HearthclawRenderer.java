package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Either;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.builtin.BlockAndItemGeoLayer;
import yagen.waitmydawn.yagens_mobs.client.GeckoLivingRenderer;
import yagen.waitmydawn.yagens_mobs.client.GeoAppearance;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrab;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

public final class HearthclawRenderer extends GeckoLivingRenderer<HearthclawCrab> {
    private static final Identifier BUBBLE = HearthclawCrabs.id("textures/entity/hearthclaw_offer_bubble.png");
    private static final Identifier MODEL = HearthclawCrabs.id("entity/hearthclaw_crab");
    private static final Identifier[] TEXTURES = java.util.stream.IntStream.rangeClosed(0, 5)
            .mapToObj(stage -> HearthclawCrabs.id("textures/entity/hearthclaw_crab"
                    + (stage == 5 ? "" : "_stage_" + stage) + ".png")).toArray(Identifier[]::new);
    private static final float SIZE = .37F;
    private static final float EXTENSION = .185F;
    private static final DataTicket<Pose> POSE = DataTicket.create("yagens_mobs:hearthclaw_pose", Pose.class);
    private static final DataTicket<ItemStack> HELD = DataTicket.create("yagens_mobs:hearthclaw_held", ItemStack.class);

    private record Bubble(ItemStackRenderState icon, int count) {}
    private record Pose(float walk, boolean chef, float height, float progress, Bubble dish, Bubble contribution) {}

    public HearthclawRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        withRenderLayer(new BlockAndItemGeoLayer<HearthclawCrab, Void, State>(this) {
            @Override
            protected List<RenderData<State>> getRelevantBones(State state, BakedGeoModel model) {
                var held = state.getGeckolibData(HELD);
                return held == null || held.isEmpty() ? List.of() : List.of(
                        new RenderData<>("food_socket_left", ItemDisplayContext.GROUND, (bone, pass) -> Either.left(held)));
            }

            @Override
            public void addRenderData(HearthclawCrab crab, Void related, State state, float partialTick) {
                state.addGeckolibData(HELD, crab.carried().copy());
            }

            @Override
            protected void submitItemStackRender(PoseStack poses, GeoBone bone, ItemStack stack, ItemDisplayContext display,
                    State state, SubmitNodeCollector nodes, CameraRenderState camera, int light, int overlay, int seed) {
                poses.pushPose();
                poses.scale(.25F, .25F, .25F);
                poses.mulPose(Axis.XP.rotationDegrees(25));
                super.submitItemStackRender(poses, bone, stack, display, state, nodes, camera, light, overlay, seed);
                poses.popPose();
            }
        });
    }

    @Override protected float getShadowRadius(State state) { return state.isBaby ? .23F : .42F; }

    @Override
    public void addRenderData(HearthclawCrab crab, Void related, State state, float tick) {
        super.addRenderData(crab, related, state, tick);
        boolean offers = state.distanceToCameraSq <= 20 * 20 && !crab.isInvisible() && !crab.isDeadOrDying();
        state.addGeckolibData(POSE, new Pose(crab.renderWalkYaw(tick), crab.isChef(), crab.getBbHeight() + .43F,
                crab.cookingProgress(tick), offers ? icon(crab, crab.offerDish()) : null,
                offers ? icon(crab, crab.offerContribution()) : null));
    }

    private Bubble icon(HearthclawCrab crab, ItemStack stack) {
        if (stack.isEmpty()) return null;
        var model = new ItemStackRenderState();
        itemModelResolver.updateForLiving(model, stack, ItemDisplayContext.GUI, crab);
        return new Bubble(model, stack.getCount());
    }

    @Override
    protected void applyRotations(RenderPassInfo<State> pass, PoseStack poses, float yaw) {
        var pose = pass.getGeckolibData(POSE);
        super.applyRotations(pass, poses, yaw + (pose != null ? pose.walk() : 0));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<State> pass, BoneSnapshots bones) {
        var pose = pass.getGeckolibData(POSE);
        if (pose != null) bones.get("chef_hat").ifPresent(bone -> bone.skipRender(!pose.chef()));
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        super.submit(state, poses, nodes, camera);
        var pose = state.getGeckolibData(POSE);
        if (pose == null || pose.dish() == null) return;
        poses.pushPose();
        poses.translate(0, pose.height(), 0);
        poses.mulPose(camera.orientation);
        bubble(pose.dish(), pose.contribution() == null ? 0 : -.213F, pose.progress(), poses, nodes);
        if (pose.contribution() != null) bubble(pose.contribution(), .213F, -1, poses, nodes);
        poses.popPose();
    }

    private static void bubble(Bubble bubble, float offset, float progress, PoseStack poses, SubmitNodeCollector nodes) {
        poses.pushPose();
        poses.translate(offset, 0, 0);
        boolean left = progress >= 0 && ClientConfigs.HEARTHCLAW_PROGRESS_POSITION.get() == ClientConfigs.ProgressPosition.LEFT;
        nodes.submitCustomGeometry(poses, RenderTypes.entityCutoutNoCull(BUBBLE), (pose, vertices) -> {
            if (left) {
                float first = 6 / 32F;
                float last = 7 / 32F;
                slice(vertices, pose, 0, first, -EXTENSION, -EXTENSION);
                slice(vertices, pose, first, last, -EXTENSION, 0);
                slice(vertices, pose, last, 1, 0, 0);
            } else {
                slice(vertices, pose, 0, 1, 0, 0);
            }
        });
        if (progress >= 0) {
            poses.pushPose();
            if (left) poses.translate(-.22F, 0, 0);
            float radius = left ? .09F : .153F;
            float width = left ? .029F : .018F;
            nodes.submitCustomGeometry(poses, RenderTypes.debugQuads(), (pose, vertices) -> {
                arc(vertices, pose, 1, radius - width, radius, 0xFF6A5033, .027F);
                arc(vertices, pose, progress, radius - width + .003F, radius - .003F, 0xFFFFCC61, .029F);
            });
            poses.popPose();
        }
        poses.translate(0, .022F, .016F);
        poses.scale(.245F, .245F, .245F);
        bubble.icon().submit(poses, nodes, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        if (bubble.count() > 1) {
            poses.translate(.15, -.29, .52);
            poses.scale(.055F, -.055F, .055F);
            String count = Integer.toString(bubble.count());
            nodes.submitText(poses, 4 - Minecraft.getInstance().font.width(count), 0, FormattedCharSequence.forward(count, net.minecraft.network.chat.Style.EMPTY),
                    false, Font.DisplayMode.NORMAL, LightTexture.FULL_BRIGHT, 0xFF3A2E20, 0, 0);
        }
        poses.popPose();
    }

    private static void slice(VertexConsumer vertices, PoseStack.Pose pose, float u0, float u1, float left, float right) {
        float half = SIZE / 2;
        float x0 = u0 * SIZE - half + left;
        float x1 = u1 * SIZE - half + right;
        vertex(vertices, pose, x0, -half, u0, 1);
        vertex(vertices, pose, x1, -half, u1, 1);
        vertex(vertices, pose, x1, half, u1, 0);
        vertex(vertices, pose, x0, half, u0, 0);
    }

    private static void arc(VertexConsumer vertices, PoseStack.Pose pose, float fraction, float inner, float outer, int color, float depth) {
        int segments = 40;
        float end = fraction * segments;
        for (int index = 0; index < end; index++) {
            double a = index * Math.TAU / segments;
            double b = Math.min(index + 1, end) * Math.TAU / segments;
            ringVertex(vertices, pose, a, inner, color, depth);
            ringVertex(vertices, pose, a, outer, color, depth);
            ringVertex(vertices, pose, b, outer, color, depth);
            ringVertex(vertices, pose, b, inner, color, depth);
        }
    }

    private static void ringVertex(VertexConsumer vertices, PoseStack.Pose pose, double angle, float radius, int color, float depth) {
        vertices.addVertex(pose, (float) Math.sin(angle) * radius, .022F + (float) Math.cos(angle) * radius, depth).setColor(color);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v) {
        vertices.addVertex(pose, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    private static final class Model extends GeoAppearance<HearthclawCrab> {
        @Override public Identifier selectModel(HearthclawCrab crab) { return MODEL; }
        @Override public Identifier selectTexture(HearthclawCrab crab) { return TEXTURES[crab.stage()]; }
        @Override public Identifier getAnimationResource(HearthclawCrab crab) { return MODEL; }
    }
}
