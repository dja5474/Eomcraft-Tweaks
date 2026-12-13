package com.eomcraft.tweaks.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class ClientMobLevels {
    private static final Map<Integer, Integer> LEVELS = new HashMap<>();

    public static void set(int entityId, int level) {
        if (level > 0) {
            LEVELS.put(entityId, level);
        } else {
            LEVELS.remove(entityId);
        }
    }

    public static int get(Entity entity) {
        return LEVELS.getOrDefault(entity.getId(), 0);
    }

    public static Component label(int level) {
        return Component.translatable("entity.eomcraft_tweaks.level", new Object[]{level});
    }

    @SubscribeEvent
    public static void onLogout(LoggingOut event) {
        LEVELS.clear();
    }

    private ClientMobLevels() {
    }
}
