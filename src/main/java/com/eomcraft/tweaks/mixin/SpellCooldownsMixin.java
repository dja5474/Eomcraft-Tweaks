package com.eomcraft.tweaks.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.spell_engine.internals.cost.SpellCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Spell Engine puts a spell's cooldown on the hosting item too (cost.cooldown.hosting_item, default true), which blocks
 * the weapon's own right click (bow draw, shield, ...) for the whole spell cooldown. Skip that: the spell keeps its own
 * cooldown (SpellCooldownManager), the weapon stays usable.
 */
@Pseudo
@Mixin(value = SpellCooldowns.class, remap = false)
public abstract class SpellCooldownsMixin {
    @Redirect(method = "imposeCooldown", remap = false, require = 0,
              at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V", remap = true))
    private static void eomcraft_tweaks$noItemCooldown(ItemCooldowns cooldowns, Item item, int ticks) {
    }
}
