package yagen.waitmydawn.yagens_mobs.entity.peacock.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WindStreak extends TextureSheetParticle {
    private final WindWave wave;

    WindStreak(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        lifetime = WindWave.LIFETIME;
        hasPhysics = false;
        Vec3 origin = new Vec3(x, y, z);
        Vec3 beam = new Vec3(dx, dy, dz);
        wave = new WindWave(origin, beam, end -> level.clip(new ClipContext(origin, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())));
        setBoundingBox(getBoundingBox().inflate(Math.min(10, beam.length())));
    }

    // NeoForge's default single-quad render bounds cover only the emitter at the casting point.
    // The staged Fabric 1.21.1 source uses the ordinary particle bounding box directly.
    public AABB getRenderBoundingBox(float partialTick) {
        return getBoundingBox();
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        wave.draw(age + partialTick, camera.getPosition(), camera.rotation(), (center, rotation, scale, opacity) -> {
            quadSize = scale;
            setAlpha(opacity);
            renderRotatedQuad(consumer, rotation, (float) center.x, (float) center.y, (float) center.z, partialTick);
        });
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
