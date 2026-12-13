package com.eomcraft.tweaks.client.pet;

import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.PetPackets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

public final class ClientPets {
    private static PetPackets.Sync state = new PetPackets.Sync(List.of(), null, List.of(), 0);
    private static boolean received = false;
    /** GUI 미리보기용 클라이언트 엔티티. null 값은 "만들 수 없음"을 뜻한다. */
    private static final Map<UUID, LivingEntity> PREVIEWS = new HashMap<>();

    public static PetPackets.Sync state() {
        return state;
    }

    public static boolean received() {
        return received;
    }

    public static void update(PetPackets.Sync newState) {
        state = newState;
        received = true;
        PREVIEWS.clear();
        if (Minecraft.getInstance().screen instanceof PetScreen screen) {
            screen.rebuild();
        }
    }

    public static void open() {
        received = false;
        Minecraft.getInstance().setScreen(new PetScreen());
        send(PetPackets.Kind.REFRESH, null, "");
    }

    public static void send(PetPackets.Kind kind, UUID entry, String arg) {
        ParryNetwork.sendToServer(new PetPackets.Action(kind, entry, arg));
    }

    public static Component displayName(String type, String name) {
        if (!name.isEmpty()) {
            return Component.literal(name);
        }
        return typeName(type);
    }

    public static Component typeName(String type) {
        return EntityType.byString(type).map(EntityType::getDescription).orElse(Component.literal(type));
    }

    public static LivingEntity preview(PetPackets.Entry entry) {
        if (PREVIEWS.containsKey(entry.id())) {
            return PREVIEWS.get(entry.id());
        }

        LivingEntity living = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            try {
                Entity entity = EntityType.byString(entry.type()).map(t -> t.create(mc.level)).orElse(null);
                if (entity instanceof LivingEntity l) {
                    if (entry.data() != null) {
                        l.load(entry.data().copy());
                    }
                    l.setCustomName(null);
                    living = l;
                }
            } catch (Throwable ignored) {
                living = null;
            }
        }
        PREVIEWS.put(entry.id(), living);
        return living;
    }

    public static void reset() {
        state = new PetPackets.Sync(List.of(), null, List.of(), 0);
        received = false;
        PREVIEWS.clear();
    }

    private ClientPets() {
    }
}
