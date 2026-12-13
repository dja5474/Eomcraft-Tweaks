package com.eomcraft.tweaks.mixin;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.spell_engine.client.input.SpellHotbar;
import net.spell_engine.internals.casting.SpellCaster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Spell Engine: while the spell bound to the use key (right click) is on cooldown, the right click goes to the weapon
 * itself (drawing a bow, blocking, ...) instead of being swallowed by the spell hotbar.
 */
@Pseudo
@Mixin(value = SpellHotbar.class, remap = false)
public abstract class SpellHotbarCooldownMixin {
    @Shadow
    private SpellHotbar.Handle handledThisTick;

    @Inject(method = "handleSlotsInternal", at = @At("RETURN"), cancellable = true, require = 0)
    private void eomcraft_tweaks$passUseKeyOnCooldown(LocalPlayer player, List<SpellHotbar.Slot> slots, Options options, List<KeyMapping> other,
                                                      CallbackInfoReturnable<SpellHotbar.Handle> cir) {
        SpellHotbar.Handle handle = cir.getReturnValue();
        if (handle == null || handle.spell() == null || !handle.isUseKey(options)) {
            return;
        }
        Object caster = player;
        if (caster instanceof SpellCaster.Client client && client.isCastingSpell()) {
            return;
        }
        if (caster instanceof SpellCaster.Player spellPlayer && spellPlayer.getCooldownManager().isCoolingDown(handle.spell())) {
            this.handledThisTick = null;
            cir.setReturnValue(null);
        }
    }
}
