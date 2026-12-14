package com.eomcraft.tweaks.server;

import java.util.UUID;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.Merchant;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * 거래 중인 상인(대화창이 떠 있는 동안 포함)은 제자리에 서서 거래 상대를 쳐다본다.
 * 이동 속도를 0으로 만드는 임시 효과라 저장되지 않고, 거래가 끝나면 바로 풀린다.
 */
@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class TradingFreeze {
    private static final UUID FREEZE_ID = UUID.fromString("6c1f2d0e-7b3a-4f59-9a21-3e8c5d7b1a44");

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Merchant merchant) || mob.level().isClientSide) {
            return;
        }

        Player trading = merchant.getTradingPlayer();
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (trading != null && trading.isAlive() && trading.level() == mob.level()) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(trading);
            if (speed != null && speed.getModifier(FREEZE_ID) == null) {
                speed.addTransientModifier(new AttributeModifier(FREEZE_ID, "Trading freeze", -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        } else if (speed != null && speed.getModifier(FREEZE_ID) != null) {
            speed.removeModifier(FREEZE_ID);
        }
    }

    private TradingFreeze() {
    }
}
