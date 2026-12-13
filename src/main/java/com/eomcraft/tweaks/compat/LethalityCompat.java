package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.server.HurtCooldownBypass;
import com.eomcraft.tweaks.server.WeaponProjectiles;
import net.daphne.lethality.entity.DevilsPitchforkEntity;
import net.daphne.lethality.entity.DevilsScytheEntity;
import net.daphne.lethality.entity.GaelSkullEntity;
import net.daphne.lethality.util.ModUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class LethalityCompat {
    private static final boolean LOADED = ModList.get().isLoaded("lethality");

    public static boolean isLoaded() {
        return LOADED;
    }

    public static void playHexedBurst(ServerLevel level, LivingEntity target) {
        if (LOADED) {
            LethalityCompat.Impl.playHexed(level, target);
        } else {
            level.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY(0.5), target.getZ(), 30, 0.4, 0.6, 0.4, 0.1);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
    }

    public static void shootVolley(WeaponProjectiles.Volley volley, Player player, ItemStack weapon, float damageMultiplier) {
        if (LOADED) {
            LethalityCompat.Impl.shootVolley(volley, player, weapon, damageMultiplier);
        }
    }

    private LethalityCompat() {
    }

    private static final class Impl {
        private static final float SPEED = 1.75F;
        private static final float INACCURACY = 0.5F;

        static void playHexed(ServerLevel level, LivingEntity target) {
            ModUtils.playHexedParticlesAndSound(level, target.getX(), target.getY(), target.getZ());
        }

        static void shootVolley(WeaponProjectiles.Volley volley, Player player, ItemStack weapon, float damageMultiplier) {
            Level level = player.level();
            float damage = ModUtils.getItemAttackDamage(weapon) * damageMultiplier;
            double x = player.getX();
            double y = player.getY() + 0.25;
            double z = player.getZ();
            switch (volley) {
                case GAELS_GREATSWORD:
                    for (float yaw : new float[]{0.0F, -12.5F, 12.5F}) {
                        shoot(level, player, new GaelSkullEntity(level, x, y, z, damage), yaw);
                    }
                    break;
                case DEVILS_DEVASTATION:
                    for (float yaw : new float[]{0.0F, -25.0F, 25.0F}) {
                        shoot(level, player, new DevilsScytheEntity(level, x, y, z, damage), yaw);
                    }

                    for (float yaw : new float[]{-12.5F, 12.5F}) {
                        shoot(level, player, new DevilsPitchforkEntity(level, x, y, z, damage + 2.0F), yaw);
                    }
            }

            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("terramity", "crescent_moonblade_wave"));
            if (sound != null) {
                level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.5F, Mth.randomBetween(player.getRandom(), 1.1F, 1.3F));
            }
        }

        private static void shoot(Level level, Player player, AbstractHurtingProjectile projectile, float yawOffset) {
            projectile.setDeltaMovement(player.getLookAngle());
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0F, 1.75F, 0.5F);
            projectile.setOwner(player);
            HurtCooldownBypass.mark(projectile);
            level.addFreshEntity(projectile);
        }
    }
}
