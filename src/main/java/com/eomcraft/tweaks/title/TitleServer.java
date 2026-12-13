package com.eomcraft.tweaks.title;

import com.eomcraft.tweaks.compat.FtbQuestsCompat;
import com.eomcraft.tweaks.network.ParryNetwork;
import com.eomcraft.tweaks.network.TitlePackets;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.NameFormat;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.TabListNameFormat;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
public final class TitleServer {
    private static final String TAG = "eomcraft_tweaks_title";
    private static final String QUEST = "quest";
    private static final String NAME = "name";

    public static void init() {
        FtbQuestsCompat.onTitleEarned(TitleServer::onEarned);
    }

    private static void onEarned(ServerPlayer player, FtbQuestsCompat.Earned title) {
        player.sendSystemMessage(
            Component.translatable(
                "party.eomcraft_tweaks.title_earned", new Object[]{prefixed(title.name(), Component.empty()).copy().withStyle(ChatFormatting.GOLD)}
            )
        );
        sendList(player);
    }

    public static void handle(ServerPlayer player, TitlePackets.Action.Kind kind, long questId) {
        switch (kind) {
            case SELECT:
                FtbQuestsCompat.earnedTitles(player)
                    .stream()
                    .filter(title -> title.questId() == questId)
                    .findFirst()
                    .ifPresent(title -> setTitle(player, title.questId(), title.name()));
                break;
            case CLEAR:
                setTitle(player, 0L, null);
            case REFRESH:
        }

        sendList(player);
    }

    private static void sendList(ServerPlayer player) {
        List<TitlePackets.Entry> titles = FtbQuestsCompat.earnedTitles(player)
            .stream()
            .map(title -> new TitlePackets.Entry(title.questId(), title.name()))
            .toList();
        ParryNetwork.sendTo(player, new TitlePackets.Owned(FtbQuestsCompat.isLoaded(), titles, data(player).getLong("quest")));
    }

    private static void setTitle(ServerPlayer player, long questId, Component name) {
        store(player, questId, name);
        ParryNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new TitlePackets.PlayerTitle(player.getUUID(), name));
    }

    private static void store(ServerPlayer player, long questId, Component name) {
        CompoundTag data = data(player);
        data.putLong("quest", name == null ? 0L : questId);
        data.putString("name", name == null ? "" : Serializer.toJson(name));
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    public static Component titleOf(ServerPlayer player) {
        String json = data(player).getString("name");
        if (json.isEmpty()) {
            return null;
        }

        try {
            return Serializer.fromJson(json);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static Component nameWithoutTitle(ServerPlayer player) {
        return PlayerTeam.formatNameForTeam(player.getTeam(), player.getName());
    }

    public static Component bracketed(Component title) {
        return Component.empty().withStyle(ChatFormatting.GOLD).append(Component.literal("[")).append(title).append(Component.literal("]"));
    }

    public static Component prefixed(Component title, Component name) {
        return (Component)(title == null
            ? name
            : Component.empty()
                .append(Component.empty().withStyle(ChatFormatting.GOLD).append(Component.literal("<")).append(title).append(Component.literal(">")))
                .append(" ")
                .append(name));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        Component title = titleOf(player);
        if (title != null) {
            event.setCanceled(true);
            Component line = Component.empty()
                .append(bracketed(title))
                .append(" ")
                .append(Component.translatable("chat.type.text", new Object[]{player.getName(), event.getMessage()}));
            player.server.getPlayerList().broadcastSystemMessage(line, false);
        }
    }

    @SubscribeEvent
    public static void onNameFormat(NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setDisplayname(prefixed(titleOf(player), event.getDisplayname()));
        }
    }

    @SubscribeEvent
    public static void onTabListNameFormat(TabListNameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Component title = titleOf(player);
            if (title == null) {
                return;
            }

            Component name = event.getDisplayName() != null ? event.getDisplayName() : player.getName();
            event.setDisplayName(prefixed(title, name));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            long quest = data(player).getLong("quest");
            if (quest != 0L && FtbQuestsCompat.isLoaded()) {
                Optional<FtbQuestsCompat.Earned> earned = FtbQuestsCompat.earnedTitles(player).stream().filter(titlex -> titlex.questId() == quest).findFirst();
                store(player, quest, earned.map(FtbQuestsCompat.Earned::name).orElse(null));
            }

            sendList(player);
            ParryNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new TitlePackets.PlayerTitle(player.getUUID(), titleOf(player)));

            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                Component title = titleOf(other);
                if (other != player && title != null) {
                    ParryNetwork.sendTo(player, new TitlePackets.PlayerTitle(other.getUUID(), title));
                }
            }
        }
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains("eomcraft_tweaks_title")) {
            root.put("eomcraft_tweaks_title", new CompoundTag());
        }

        return root.getCompound("eomcraft_tweaks_title");
    }

    private TitleServer() {
    }
}
