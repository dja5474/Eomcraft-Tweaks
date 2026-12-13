package com.eomcraft.tweaks.bossrush;

import com.eomcraft.tweaks.EomcraftTweaks;
import com.eomcraft.tweaks.level.LevelConfig;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

@EventBusSubscriber(modid = "eomcraft_tweaks")
public final class BossOrder extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static List<BossOrder.Boss> bosses = List.of();
    private static List<JsonObject> raw = List.of();
    private static boolean sorted;

    private BossOrder() {
        super(new Gson(), "boss_rush");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new BossOrder());
    }

    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement order = files.get(EomcraftTweaks.id("order"));
        List<JsonObject> entries = new ArrayList<>();
        if (order != null && order.isJsonObject()) {
            for (JsonElement e : GsonHelper.getAsJsonArray(order.getAsJsonObject(), "bosses", new JsonArray())) {
                if (e.isJsonObject()) {
                    entries.add(e.getAsJsonObject());
                }
            }
        }

        raw = entries;
        sorted = false;
        LOGGER.info("Boss rush: {} bosses listed, {} installed", entries.size(), bosses().size());
    }

    public static synchronized List<BossOrder.Boss> bosses() {
        if (!sorted) {
            List<BossOrder.Boss> list = new ArrayList<>();

            for (JsonObject entry : raw) {
                EntityType<?> type = type(GsonHelper.getAsString(entry, "entity", ""));
                if (type != null) {
                    int level = entry.has("level") ? GsonHelper.getAsInt(entry, "level") : fixedLevel(type);
                    Set<EntityType<?>> phases = new HashSet<>();

                    for (JsonElement p : GsonHelper.getAsJsonArray(entry, "phases", new JsonArray())) {
                        EntityType<?> phase = type(p.getAsString());
                        if (phase != null) {
                            phases.add(phase);
                        }
                    }

                    list.add(new BossOrder.Boss(type, level, entry.has("level"), Set.copyOf(phases)));
                }
            }

            list.sort(Comparator.comparingInt(BossOrder.Boss::level));
            bosses = List.copyOf(list);
            sorted = true;
        }

        return bosses;
    }

    public static synchronized void invalidate() {
        sorted = false;
    }

    private static int fixedLevel(EntityType<?> type) {
        try {
            return LevelConfig.fixedLevel(ForgeRegistries.ENTITY_TYPES.getKey(type));
        } catch (IllegalStateException notLoaded) {
            return 0;
        }
    }

    private static EntityType<?> type(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key != null && ForgeRegistries.ENTITY_TYPES.containsKey(key) ? (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(key) : null;
    }

    public record Boss(EntityType<?> type, int level, boolean rushLevel, Set<EntityType<?>> phases) {
        public boolean matches(EntityType<?> other) {
            return this.type == other || this.phases.contains(other);
        }
    }
}
