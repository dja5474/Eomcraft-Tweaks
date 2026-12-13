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

public class ParryFlashParticle extends TextureSheetParticle {
    private final float maxSize;
    private static final float TILT = 0.35F;

    protected ParryFlashParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = this.yd = this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 6;
        float scale = xd > 0.0 ? (float)xd : 1.0F;
        this.maxSize = (1.1F + this.random.nextFloat() * 0.3F) * scale;
        this.roll = this.oRoll = 0.35F + (this.random.nextFloat() - 0.5F) * 0.12F;
        this.pickSprite(sprites);
        this.setColor(1.0F, 1.0F, 1.0F);
    }

    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        float t = (float)this.age / this.lifetime;
        this.setColor(1.0F, Mth.lerp(t, 1.0F, 0.88F), Mth.lerp(t, 1.0F, 0.55F));
    }

    public float getQuadSize(float partialTick) {
        float t = (this.age + partialTick) / this.lifetime;
        float grow = Math.min(1.0F, t * 4.0F);
        return this.maxSize * (0.35F + 0.65F * grow) * (1.0F - 0.3F * t);
    }

    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        float t = Math.min(1.0F, (this.age + partialTick) / this.lifetime);
        this.alpha = t < 0.3F ? 1.0F : 1.0F - (t - 0.3F) / 0.7F;
        super.render(buffer, camera, partialTick);
    }

    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new ParryFlashParticle(level, x, y, z, xd, yd, zd, this.sprites);
        }
    }
}
