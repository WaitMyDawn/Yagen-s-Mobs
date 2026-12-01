package yagen.waitmydawn.yagens_mobs.entity.hearthclaw.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import yagen.waitmydawn.yagens_mobs.config.ClientConfigs;
import yagen.waitmydawn.yagens_mobs.core.ModIdentity;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrab;
import yagen.waitmydawn.yagens_mobs.entity.hearthclaw.HearthclawCrabs;

@EventBusSubscriber(modid = ModIdentity.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HearthclawRenderer extends GeoEntityRenderer<HearthclawCrab> {
    private static final ResourceLocation BUBBLE = HearthclawCrabs.id("textures/entity/hearthclaw_offer_bubble.png");
    private static final ResourceLocation[] TEXTURES = java.util.stream.IntStream.rangeClosed(0, 5)
            .mapToObj(stage -> HearthclawCrabs.id("textures/entity/hearthclaw_crab"
                    + (stage == 5 ? "" : "_stage_" + stage) + ".png")).toArray(ResourceLocation[]::new);
    private static final float BUBBLE_SIZE = .37F;
    private static final float ITEM_SIZE = .245F;
    private static final float PROGRESS_OFFSET = .22F;
    private static final float PROGRESS_BUBBLE_EXTENSION = .185F;

    private HearthclawRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .42F;
        addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override protected ItemStack getStackForBone(GeoBone bone, HearthclawCrab crab) {
                return bone.getName().equals("food_socket_left") ? crab.carried() : null;
            }

            @Override
            protected void renderStackForBone(PoseStack poses, GeoBone bone, ItemStack stack, HearthclawCrab crab,
                                             MultiBufferSource buffers, float partialTick, int light, int overlay) {
                poses.pushPose();
                poses.scale(.25F, .25F, .25F);
                poses.mulPose(Axis.XP.rotationDegrees(25));
                super.renderStackForBone(poses, bone, stack, crab, buffers, partialTick, light, overlay);
                poses.popPose();
            }
        });
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HearthclawCrabs.TYPE.get(), HearthclawRenderer::new);
    }

    @Override
    protected void applyRotations(HearthclawCrab crab, PoseStack poses, float age, float yaw, float partialTick) {
        super.applyRotations(crab, poses, age, yaw + crab.renderWalkYaw(partialTick), partialTick);
    }

    @Override
    public void render(HearthclawCrab crab, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        withScale(crab.getScale());
        shadowRadius = .42F * crab.getScale();
        super.render(crab, yaw, partialTick, poses, buffers, light);
        if (crab.offerDish().isEmpty() || entityRenderDispatcher.distanceToSqr(crab) > 20 * 20
                || crab.isInvisible() || crab.isDeadOrDying()) return;
        poses.pushPose();
        poses.translate(0, crab.getBbHeight() + .43, 0);
        poses.mulPose(entityRenderDispatcher.cameraOrientation());
        // The 1.20.1 camera's local +Z points away from the viewer. The icon layers use +Z toward the viewer.
        poses.mulPose(Axis.YP.rotationDegrees(180));
        boolean contributes = !crab.offerContribution().isEmpty();
        bubble(crab, crab.offerDish(), contributes ? -.213F : 0, crab.cookingProgress(partialTick), poses, buffers);
        if (contributes) bubble(crab, crab.offerContribution(), .213F, -1, poses, buffers);
        poses.popPose();
    }

    private void bubble(HearthclawCrab crab, ItemStack stack, float offset, float progress, PoseStack poses, MultiBufferSource buffers) {
        poses.pushPose();
        poses.translate(offset, 0, 0);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(BUBBLE));
        PoseStack.Pose pose = poses.last();
        boolean left = progress >= 0 && ClientConfigs.HEARTHCLAW_PROGRESS_POSITION.get() == ClientConfigs.CookingProgressPosition.LEFT;
        if (left) {
            // Stretch an unbroken column of the parchment so the border and pointer stay at their original scale.
            float first = 6 / 32F;
            float last = 7 / 32F;
            bubbleSlice(vertices, pose, 0, first, -PROGRESS_BUBBLE_EXTENSION, -PROGRESS_BUBBLE_EXTENSION);
            bubbleSlice(vertices, pose, first, last, -PROGRESS_BUBBLE_EXTENSION, 0);
            bubbleSlice(vertices, pose, last, 1, 0, 0);
        } else {
            bubbleSlice(vertices, pose, 0, 1, 0, 0);
        }
        if (progress >= 0) drawProgress(buffers, poses, progress, left);
        poses.translate(0, .022, .016);
        poses.scale(ITEM_SIZE, ITEM_SIZE, ITEM_SIZE);
        var minecraft = Minecraft.getInstance();
        minecraft.getItemRenderer().renderStatic(stack, ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, poses, buffers, crab.level(), crab.getId());
        if (stack.getCount() > 1) {
            poses.translate(.15, -.29, .52);
            poses.scale(.055F, -.055F, .055F);
            String count = Integer.toString(stack.getCount());
            minecraft.font.drawInBatch(count, 4 - minecraft.font.width(count), 0, 0xFF3A2E20, false,
                    poses.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
        poses.popPose();
    }

    private static void bubbleSlice(VertexConsumer vertices, PoseStack.Pose pose, float u0, float u1, float left, float right) {
        float half = BUBBLE_SIZE / 2;
        float x0 = u0 * BUBBLE_SIZE - half + left;
        float x1 = u1 * BUBBLE_SIZE - half + right;
        vertex(vertices, pose, x0, -half, u0, 1);
        vertex(vertices, pose, x1, -half, u1, 1);
        vertex(vertices, pose, x1, half, u1, 0);
        vertex(vertices, pose, x0, half, u0, 0);
    }

    private static void drawProgress(MultiBufferSource buffers, PoseStack poses, float progress, boolean left) {
        poses.pushPose();
        if (left) poses.translate(-PROGRESS_OFFSET, 0, 0);
        float radius = left ? .09F : .153F;
        float trackWidth = left ? .029F : .018F;
        var ring = buffers.getBuffer(RenderType.debugQuads());
        arc(ring, poses.last(), 1, radius - trackWidth, radius, 0xFF6A5033, .027F);
        arc(ring, poses.last(), progress, radius - trackWidth + .003F, radius - .003F, 0xFFFFCC61, .029F);
        poses.popPose();
    }

    private static void arc(VertexConsumer vertices, PoseStack.Pose pose, float fraction, float inner, float outer,
                            int color, float depth) {
        int segments = 40;
        float end = fraction * segments;
        for (int step = 0; step < end; step++) {
            double a = step * (Math.PI * 2) / segments;
            double b = Math.min(step + 1, end) * (Math.PI * 2) / segments;
            ringVertex(vertices, pose, a, inner, color, depth);
            ringVertex(vertices, pose, a, outer, color, depth);
            ringVertex(vertices, pose, b, outer, color, depth);
            ringVertex(vertices, pose, b, inner, color, depth);
        }
    }

    private static void ringVertex(VertexConsumer vertices, PoseStack.Pose pose, double angle, float radius, int color, float depth) {
        vertices.vertex(pose.pose(), (float) Math.sin(angle) * radius, .022F + (float) Math.cos(angle) * radius, depth)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v) {
        vertices.vertex(pose.pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 0, 1).endVertex();
    }

    private static final class Model extends GeoModel<HearthclawCrab> {
        @Override public ResourceLocation getModelResource(HearthclawCrab crab) {
            return HearthclawCrabs.id("geo/entity/hearthclaw_crab.geo.json");
        }

        @Override public ResourceLocation getTextureResource(HearthclawCrab crab) {
            return TEXTURES[crab.stage()];
        }

        @Override public ResourceLocation getAnimationResource(HearthclawCrab crab) {
            return HearthclawCrabs.id("animations/entity/hearthclaw_crab.animation.json");
        }

        @Override
        public void setCustomAnimations(HearthclawCrab crab, long instanceId, AnimationState<HearthclawCrab> state) {
            super.setCustomAnimations(crab, instanceId, state);
            getBone("chef_hat").ifPresent(bone -> bone.setHidden(!crab.isChef()));
        }
    }
}
