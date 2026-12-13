package com.eomcraft.tweaks.pet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class PetEvents {

    // ---- 소환수 무적

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide && PetStorage.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!event.getEntity().level().isClientSide && PetStorage.isSummon(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }

        if (PetStorage.isSummon(entity)) {
            // /kill, 공허 등 무적을 무시하는 피해도 막는다.
            event.setCanceled(true);
            entity.setHealth(entity.getMaxHealth());
            if (entity.getY() < entity.level().getMinBuildHeight()) {
                ServerPlayer owner = PetStorage.owner(entity);
                if (owner != null && owner.level() == entity.level()) {
                    entity.teleportTo(owner.getX(), owner.getY(), owner.getZ());
                    entity.fallDistance = 0.0F;
                }
            }
        } else if (entity instanceof ServerPlayer player) {
            PetStorage.recall(player, false);
        }
    }

    // ---- 소환 상태 관리

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent event) {
        if (event.phase == Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 10 == 0) {
            PetStorage.tick(player);
        }
    }

    /** 이전 세션에 청크와 함께 저장된 소환수 복사본은 월드에 들어오지 못하게 한다(복제 방지). */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (!event.getLevel().isClientSide && PetStorage.isSummon(entity) && !PetStorage.isTracked(entity)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide
            && event.getEntity() instanceof LivingEntity living
            && living.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK
            && PetStorage.isSummon(living)) {
            PetStorage.onUnloaded(living);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PetStorage.recall(player, false);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && PetStorage.recall(player, false)) {
            PetStorage.sync(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PetStorage.clear();
    }

    private PetEvents() {
    }
}
