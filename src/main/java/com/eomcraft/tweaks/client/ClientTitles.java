package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.client.party.PartyScreen;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.TitlePackets;
import com.eomcraft.tweaks.title.TitleServer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.entity.player.PlayerEvent.NameFormat;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE, value = Dist.CLIENT)
public final class ClientTitles {
    private static final Map<UUID, Component> TITLES = new HashMap<>();
    private static TitlePackets.Owned owned = new TitlePackets.Owned(true, List.of(), 0L);
    private static boolean received = false;

    public static TitlePackets.Owned owned() {
        return owned;
    }

    public static boolean received() {
        return received;
    }

    public static void updateList(TitlePackets.Owned newOwned) {
        owned = newOwned;
        received = true;
        if (Minecraft.getInstance().screen instanceof PartyScreen screen) {
            screen.rebuild();
        }
    }

    public static void setTitle(UUID player, Component title) {
        if (title == null) {
            TITLES.remove(player);
        } else {
            TITLES.put(player, title);
        }

        ClientLevel level = Minecraft.getInstance().level;
        Player entity = level == null ? null : level.getPlayerByUUID(player);
        if (entity != null) {
            entity.refreshDisplayName();
        }
    }

    public static void refresh() {
        send(TitlePackets.Action.Kind.REFRESH, 0L);
    }

    public static void send(TitlePackets.Action.Kind kind, long questId) {
        ParryNetwork.sendToServer(new TitlePackets.Action(kind, questId));
    }

    public static Component get(UUID player) {
        return TITLES.get(player);
    }

    @SubscribeEvent
    public static void onNameFormat(NameFormat event) {
        if (event.getEntity() instanceof AbstractClientPlayer player && player == Minecraft.getInstance().player) {
            event.setDisplayname(TitleServer.prefixed(TITLES.get(player.getUUID()), event.getDisplayname()));
        }
    }

    @SubscribeEvent
    public static void onLogout(LoggingOut event) {
        TITLES.clear();
        received = false;
    }

    private ClientTitles() {
    }
}
