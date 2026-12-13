package com.eomcraft.tweaks.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class ParrySparkParticle extends TextureSheetParticle {
    private static final int FULL_BRIGHT = 15728880;
    private final float width;
    private final float stretch;

    protected ParrySparkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        float boost = 1.0F + this.random.nextFloat() * 0.8F;
        this.xd = xd * boost;
        this.yd = yd * boost + 0.08;
        this.zd = zd * boost;
        this.lifetime = 8 + this.random.nextInt(10);
        this.gravity = 0.9F;
        this.friction = 0.86F;
        this.hasPhysics = true;
        this.width = 0.035F + this.random.nextFloat() * 0.03F;
        this.stretch = 2.2F + this.random.nextFloat() * 1.5F;
        this.pickSprite(sprites);
        this.updateColor(0.0F);
    }

    public void tick() {
        super.tick();
        this.updateColor((float)this.age / this.lifetime);
    }

    private void updateColor(float t) {
        if (t < 0.25F) {
            float k = t / 0.25F;
            this.setColor(1.0F, 1.0F, Mth.lerp(k, 0.95F, 0.45F));
        } else {
            float k = (t - 0.25F) / 0.75F;
            this.setColor(1.0F, Mth.lerp(k, 0.9F, 0.3F), Mth.lerp(k, 0.45F, 0.05F));
        }

        this.alpha = t > 0.7F ? 1.0F - (t - 0.7F) / 0.3F : 1.0F;
    }

    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        float px = (float)(Mth.lerp(partialTick, this.xo, this.x) - cam.x());
        float py = (float)(Mth.lerp(partialTick, this.yo, this.y) - cam.y());
        float pz = (float)(Mth.lerp(partialTick, this.zo, this.z) - cam.z());
        Vector3f head = new Vector3f(px, py, pz);
        Vector3f dir = new Vector3f((float)this.xd, (float)this.yd, (float)this.zd);
        float speed = dir.length();
        if (speed < 1.0E-4F) {
            dir.set(0.0F, 1.0F, 0.0F);
        } else {
            dir.div(speed);
        }

        float life = 1.0F - Math.min(1.0F, (this.age + partialTick) / this.lifetime);
        float len = Math.min(speed * this.stretch, 0.9F) + 0.05F;
        float w = this.width * (0.4F + 0.6F * life);
        Vector3f tail = new Vector3f(dir).mul(-len).add(head);
        Vector3f toCam = new Vector3f(head).negate();
        if (toCam.lengthSquared() < 1.0E-6F) {
            toCam.set(0.0F, 0.0F, 1.0F);
        }

        Vector3f side = new Vector3f(dir).cross(toCam);
        if (side.lengthSquared() < 1.0E-8F) {
            side.set(1.0F, 0.0F, 0.0F);
        }

        side.normalize().mul(w);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTick);
        this.vertex(buffer, head.x + side.x, head.y + side.y, head.z + side.z, u1, v0, light);
        this.vertex(buffer, head.x - side.x, head.y - side.y, head.z - side.z, u0, v0, light);
        this.vertex(buffer, tail.x - side.x, tail.y - side.y, tail.z - side.z, u0, v1, light);
        this.vertex(buffer, tail.x + side.x, tail.y + side.y, tail.z + side.z, u1, v1, light);
        this.vertex(buffer, tail.x + side.x, tail.y + side.y, tail.z + side.z, u1, v1, light);
        this.vertex(buffer, tail.x - side.x, tail.y - side.y, tail.z - side.z, u0, v1, light);
        this.vertex(buffer, head.x - side.x, head.y - side.y, head.z - side.z, u0, v0, light);
        this.vertex(buffer, head.x + side.x, head.y + side.y, head.z + side.z, u1, v0, light);
    }

    private void vertex(VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
        buffer.vertex(x, y, z).uv(u, v).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
    }

    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new ParrySparkParticle(level, x, y, z, xd, yd, zd, this.sprites);
        }
    }
}
