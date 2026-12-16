package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.server.GunDamage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** 레일건(40)과 Fortune's Favor 의 행성 파괴 광선(70) 피해를 총의 ranged_weapon:damage 로. */
@Pseudo
@Mixin(targets = {
    "net.mcreator.terramity.procedures.RailgunLaserProcedure",
    "net.mcreator.terramity.procedures.PlanetBusterLaserProcedure"
}, remap = false)
public abstract class TerramityBeamMixin {
    @ModifyConstant(method = "execute", constant = {@Constant(doubleValue = 40.0D), @Constant(doubleValue = 70.0D)}, remap = false, require = 0)
    private static double eomcraft_tweaks$beam(double damage, LevelAccessor level, double x, double y, double z, Entity entity, ItemStack stack) {
        return GunDamage.beamDamage(entity, stack, damage);
    }
}
