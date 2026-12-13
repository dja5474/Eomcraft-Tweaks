package com.eomcraft.tweaks.mixin;

import com.eomcraft.tweaks.refine.NaturalGrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Item.class)
public class ItemMixin {
    @Inject(method = "onCraftedBy", at = @At("HEAD"))
    private void eomcraft_tweaks$grade(ItemStack stack, Level level, Player player, CallbackInfo ci) {
        if (!level.isClientSide) {
            NaturalGrades.grade(stack, player.getRandom());
        }
    }
}
