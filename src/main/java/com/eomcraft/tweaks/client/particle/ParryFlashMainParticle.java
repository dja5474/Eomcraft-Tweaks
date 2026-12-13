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

public class ParryFlashMainParticle extends TextureSheetParticle {
    private static final int LIFETIME = 4;
    private final SpriteSet sprites;

    protected ParryFlashMainParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = this.yd = this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 4;
        float scale = xd > 0.0 ? (float)xd : 1.0F;
        this.quadSize = 1.6F * scale;
        this.setColor(1.0F, 1.0F, 1.0F);
        this.setSprite(sprites.get(0, 5));
    }

    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        float t = Math.min(0.999F, (this.age + partialTick) / this.lifetime);
        this.setSprite(this.sprites.get((int)(t * 6.0F), 5));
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
            return new ParryFlashMainParticle(level, x, y, z, xd, yd, zd, this.sprites);
        }
    }
}
