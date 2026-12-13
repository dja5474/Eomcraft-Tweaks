package com.eomcraft.tweaks.worldgen;

import com.eomcraft.tweaks.ParryConfig;
import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.slf4j.Logger;

@EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.MOD)
public final class StructureSpacingPack {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] REQUIRED_MODS = new String[]{"lithostitched"};

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            for (String mod : REQUIRED_MODS) {
                if (!ModList.get().isLoaded(mod)) {
                    LOGGER.info("Structure spacing datapack off: {} is not installed", mod);
                    return;
                }
            }

            Path root = ModList.get().getModFileById("eomcraft_tweaks").getFile().findResource(new String[]{"datapacks", "structure_spacing"});
            event.addRepositorySource(
                consumer -> {
                    if (enabled()) {
                        Pack pack = Pack.readMetaAndCreate(
                            "eomcraft_tweaks:structure_spacing",
                            Component.literal("Eomcraft Structure Spacing"),
                            true,
                            id -> new PathPackResources(id, root, true),
                            PackType.SERVER_DATA,
                            Position.TOP,
                            PackSource.BUILT_IN
                        );
                        if (pack != null) {
                            consumer.accept(pack);
                        }
                    }
                }
            );
        }
    }

    private static boolean enabled() {
        try {
            return (Boolean)ParryConfig.STRUCTURE_SPACING.get();
        } catch (IllegalStateException notLoadedYet) {
            return (Boolean)ParryConfig.STRUCTURE_SPACING.getDefault();
        }
    }

    private StructureSpacingPack() {
    }

    @EventBusSubscriber(modid = "eomcraft_tweaks", bus = Bus.FORGE)
    public static final class Report {
        @SubscribeEvent
        public static void onServerStarted(ServerStartedEvent event) {
            Registry<StructureSet> sets = event.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
            sets.entrySet()
                .forEach(
                    entry -> {
                        if (((ResourceKey)entry.getKey()).location().getNamespace().equals("eomcraft_tweaks")) {
                            List<Holder<Structure>> mine = ((StructureSet)entry.getValue()).structures().stream().map(s -> s.structure()).toList();
                            long elsewhere = sets.entrySet()
                                .stream()
                                .filter(other -> !((ResourceKey)other.getKey()).equals(entry.getKey()))
                                .flatMap(other -> ((StructureSet)other.getValue()).structures().stream())
                                .filter(s -> mine.contains(s.structure()))
                                .count();
                            StructureSpacingPack.LOGGER
                                .info(
                                    "Structure spacing set {}: {} structures{}",
                                    new Object[]{
                                        ((ResourceKey)entry.getKey()).location(),
                                        mine.size(),
                                        elsewhere == 0L ? "" : ", " + elsewhere + " still also in their own set"
                                    }
                                );
                        }
                    }
                );
        }
    }
}
