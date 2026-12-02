package yagen.waitmydawn.yagens_mobs.entity.peacock.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.world.level.ClipContext;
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
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity) null)));
        setBoundingBox(getBoundingBox().inflate(Math.min(10, beam.length())));
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        wave.draw(age + partialTick, camera.getPosition(), camera.rotation(), (center, rotation, scale, opacity) -> {
            vertex(consumer, center, rotation, scale, scale, getU1(), getV1(), opacity);
            vertex(consumer, center, rotation, scale, -scale, getU1(), getV0(), opacity);
            vertex(consumer, center, rotation, -scale, -scale, getU0(), getV0(), opacity);
            vertex(consumer, center, rotation, -scale, scale, getU0(), getV1(), opacity);
        });
    }

    private void vertex(VertexConsumer consumer, Vec3 center, Quaternionf rotation, float x, float y,
                        float u, float v, float opacity) {
        Vector3f point = new Vector3f(x, y, 0).rotate(rotation);
        consumer.vertex(center.x + point.x(), center.y + point.y(), center.z + point.z())
                .uv(u, v).color(1F, 1F, 1F, opacity).uv2(0xF000F0).endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
