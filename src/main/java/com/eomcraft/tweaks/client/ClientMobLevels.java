package com.eomcraft.tweaks.client;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * 서버가 보내 준 몹 레벨(엔티티 id → 레벨). 이름표를 그릴 때마다 조회하므로 박싱 없는 맵을 쓰고,
 * 엔티티가 사라지면 지워서 오래 플레이해도 쌓이지 않게 한다.
 */
@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class ClientMobLevels {
    private static final Int2IntOpenHashMap LEVELS = new Int2IntOpenHashMap();
    private static final Int2ObjectOpenHashMap<Component> LABELS = new Int2ObjectOpenHashMap<>();

    public static void set(int entityId, int level) {
        if (level > 0) {
            LEVELS.put(entityId, level);
        } else {
            LEVELS.remove(entityId);
        }
    }

    public static int get(Entity entity) {
        return LEVELS.get(entity.getId());
    }

    /** "Lv. N" 글자. 레벨마다 한 번만 만든다. */
    public static Component label(int level) {
        Component label = LABELS.get(level);
        if (label == null) {
            label = Component.translatable("entity.eomcraft_tweaks.level", level);
            LABELS.put(level, label);
        }
        return label;
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            LEVELS.remove(event.getEntity().getId());
        }
    }

    @SubscribeEvent
    public static void onLogout(LoggingOut event) {
        LEVELS.clear();
        LABELS.clear();
    }

    private ClientMobLevels() {
    }
}
