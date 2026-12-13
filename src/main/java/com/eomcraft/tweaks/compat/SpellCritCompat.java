package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.server.CritAttributes;
import com.gametechbc.spelllib.events.SpellCritEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;

/**
 * Spell crits (GTBCS Spell Lib) use Brutality's crit attributes instead of gtbcs_spell_lib:spell_crit_chance/_damage.
 * Both mods use the same formulas (chance = attribute - 1, damage x attribute), so the values carry over directly.
 * Runs at HIGHEST so other mods' SpellCritEvent bonuses (addCritChance, multiplyCritDamage...) still stack on top.
 */
public final class SpellCritCompat {
    private SpellCritCompat() {
    }

    public static void register() {
        if (ModList.get().isLoaded("gtbcs_spell_lib")) {
            Impl.register();
        }
    }

    private static final class Impl {
        static void register() {
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, SpellCritEvent.Pre.class, Impl::onSpellCrit);
        }

        private static void onSpellCrit(SpellCritEvent.Pre event) {
            LivingEntity caster = event.getCaster();
            if (caster == null || CritAttributes.chance() == null || CritAttributes.damage() == null) {
                return;
            }
            event.setCritChance(CritAttributes.value(caster, CritAttributes.chance(), 1.0) - 1.0);
            event.setCritDamage(CritAttributes.value(caster, CritAttributes.damage(), 1.0));
        }
    }
}
