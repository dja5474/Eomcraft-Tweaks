package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.GunDamage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 로켓의 고정 폭발 피해(16)를 총의 ranged_weapon:damage 로. */
@Pseudo
@Mixin(targets = {
    "net.mcreator.terramity.procedures.RocketProjectileProjectileHitsBlockProcedure",
    "net.mcreator.terramity.procedures.SafeRocketProjectileProjectileHitsBlockProcedure"
}, remap = false)
public abstract class TerramityRocketMixin {
    @ModifyConstant(method = "execute", constant = @Constant(floatValue = 16.0F), remap = false, require = 0)
    private static float eomcraft_tweaks$blast(float damage, LevelAccessor level, double x, double y, double z, Entity entity, Entity projectile) {
        return GunDamage.blastDamage(projectile, damage);
    }
}
