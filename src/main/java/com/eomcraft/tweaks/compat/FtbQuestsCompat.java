package com.eomcraft.tweaks.compat;

import com.eomcraft.tweaks.ParryConfig;
import dev.architectury.event.EventActor;
import dev.architectury.event.EventResult;
import dev.ftb.mods.ftbquests.events.ObjectCompletedEvent;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

public final class FtbQuestsCompat {
    private static final boolean LOADED = ModList.get().isLoaded("ftbquests");

    public static boolean isLoaded() {
        return LOADED;
    }

    public static List<FtbQuestsCompat.Earned> earnedTitles(ServerPlayer player) {
        return LOADED ? FtbQuestsCompat.Impl.earnedTitles(player) : List.of();
    }

    public static void onTitleEarned(BiConsumer<ServerPlayer, FtbQuestsCompat.Earned> listener) {
        if (LOADED) {
            FtbQuestsCompat.Impl.onTitleEarned(listener);
        }
    }

    private FtbQuestsCompat() {
    }

    public record Earned(long questId, Component name) {
    }

    private static final class Impl {
        static void onTitleEarned(BiConsumer<ServerPlayer, FtbQuestsCompat.Earned> listener) {
            ObjectCompletedEvent.QUEST.register((ObjectCompletedEvent.QuestEvent event) -> {
                Quest quest = event.getQuest();
                Component name = givesTitle(quest) ? titleOf(quest) : null;
                if (name != null) {
                    FtbQuestsCompat.Earned earned = new FtbQuestsCompat.Earned(quest.id, name);

                    for (ServerPlayer player : event.getOnlineMembers()) {
                        listener.accept(player, earned);
                    }
                }

                return EventResult.pass();
            });
        }

        static Component titleOf(Quest quest) {
            String raw = quest.getRawTitle().trim();
            if (raw.isEmpty()) {
                return null;
            }

            if (raw.startsWith("[") || raw.startsWith("{\"")) {
                try {
                    Component json = Serializer.fromJson(raw);
                    if (json != null) {
                        return json;
                    }
                } catch (RuntimeException var3) {
                }
            }

            return raw.matches("\\{[A-Za-z0-9_.:-]+}")
                ? Component.translatable(raw.substring(1, raw.length() - 1))
                : Component.literal(raw.replaceAll("(?<!\\\\)&([0-9a-fk-orA-FK-OR])", "§$1").replace("\\&", "&"));
        }

        static List<FtbQuestsCompat.Earned> earnedTitles(ServerPlayer player) {
            List<FtbQuestsCompat.Earned> titles = new ArrayList<>();
            ServerQuestFile file = ServerQuestFile.INSTANCE;
            if (file == null) {
                return titles;
            }

            TeamData data = file.getOrCreateTeamData(player);
            if (data == null) {
                return titles;
            }

            file.forAllQuests(quest -> {
                if (givesTitle(quest) && data.isCompleted(quest)) {
                    Component name = titleOf(quest);
                    if (name != null) {
                        titles.add(new FtbQuestsCompat.Earned(quest.id, name));
                    }
                }
            });
            return titles;
        }

        static boolean givesTitle(Quest quest) {
            if ((Boolean)ParryConfig.TITLE_ALL_QUESTS.get()) {
                return true;
            }

            String tag = (String)ParryConfig.TITLE_QUEST_TAG.get();
            return !tag.isEmpty() && quest.getTags().contains(tag)
                ? true
                : ParryConfig.TITLE_QUESTS.get().stream().anyMatch(id -> id.equalsIgnoreCase(quest.getCodeString()));
        }
    }
}
