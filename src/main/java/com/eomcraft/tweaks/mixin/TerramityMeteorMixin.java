package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.GunDamage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 운석포의 고정 폭발 피해(20)를 총의 ranged_weapon:damage 로. 한 틱 늦게 터지므로 람다 안에 있다. */
@Pseudo
@Mixin(targets = {
    "net.mcreator.terramity.procedures.MeteorProjectileHitsBlockProcedure",
    "net.mcreator.terramity.procedures.SafeMeteorProjectileHitsBlockProcedure"
}, remap = false)
public abstract class TerramityMeteorMixin {
    @ModifyConstant(method = "lambda$execute$2", constant = @Constant(floatValue = 20.0F), remap = false, require = 0)
    private static float eomcraft_tweaks$blast(float damage, Entity projectile, double x, double y, double z, LevelAccessor level, Entity entity) {
        return GunDamage.blastDamage(projectile, damage);
    }
}
