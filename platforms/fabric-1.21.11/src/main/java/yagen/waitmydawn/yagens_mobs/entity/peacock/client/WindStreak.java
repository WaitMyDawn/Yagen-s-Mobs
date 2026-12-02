package yagen.waitmydawn.yagens_mobs.entity.peacock.client;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

final class WindStreak extends SingleQuadParticle {
    private final WindWave wave;

    WindStreak(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, RandomSource random) {
        super(level, x, y, z, sprites.get(random));
        lifetime = WindWave.LIFETIME;
        hasPhysics = false;
        Vec3 origin = new Vec3(x, y, z);
        Vec3 beam = new Vec3(dx, dy, dz);
        wave = new WindWave(origin, beam, end -> level.clip(new ClipContext(origin, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())));
        setBoundingBox(getBoundingBox().inflate(Math.min(10, beam.length())));
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        wave.draw(age + partialTick, camera.position(), camera.rotation(), (center, rotation, scale, opacity) -> {
            quadSize = scale;
            setAlpha(opacity);
            extractRotatedQuad(state, rotation, (float) center.x, (float) center.y, (float) center.z, partialTick);
        });
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
