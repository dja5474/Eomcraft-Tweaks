package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.bossrush.BossRushTicketItem;
import net.minecraft.server.level.ServerPlayer;
import net.spell_engine.api.spell.event.SpellHandlers;
import net.spell_engine.api.spell.event.SpellHandlers.ImpactResult;

public final class SpellEngineCompat {
    public static final String MOD_ID = "spell_engine";

    public static void init() {
        SpellHandlers.registerCustomImpact(EomcraftTweaks.id("boss_rush_enter"), (spell, power, caster, target, context) -> {
            boolean entered = caster instanceof ServerPlayer player && BossRushTicketItem.enterFromCast(player);
            return new ImpactResult(entered, false);
        });
    }

    private SpellEngineCompat() {
    }
}
