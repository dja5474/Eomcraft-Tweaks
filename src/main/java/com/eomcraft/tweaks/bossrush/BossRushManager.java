package com.eomcraft.tweaks.bossrush;

import com.eomcraft.tweaks.ParryConfig;
import com.eomcraft.tweaks.network.BossRushPackets;
import com.eomcraft.tweaks.network.ParryNetwork;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BossRushManager {
    private static final Map<UUID, BossRushSession> SESSIONS = new HashMap<>();
    static boolean spawning;

    public static BossRushSession get(ServerPlayer player) {
        return SESSIONS.get(player.getUUID());
    }

    public static BossRushSession bySlot(int slot) {
        for (BossRushSession s : SESSIONS.values()) {
            if (s.slot == slot) {
                return s;
            }
        }

        return null;
    }

    public static ServerLevel arena(MinecraftServer server) {
        return server.getLevel(BossRush.ARENA);
    }

    public static Component cannotStart(ServerPlayer player) {
        if (player.level().dimension() == BossRush.ARENA) {
            return Component.translatable("message.eomcraft_tweaks.bossrush.in_arena");
        } else if (SESSIONS.containsKey(player.getUUID())) {
            return Component.translatable("message.eomcraft_tweaks.bossrush.running");
        } else if (arena(player.server) == null) {
            return Component.translatable("message.eomcraft_tweaks.bossrush.no_dimension");
        } else {
            return BossOrder.bosses().isEmpty() ? Component.translatable("message.eomcraft_tweaks.bossrush.no_bosses") : null;
        }
    }

    public static boolean start(ServerPlayer player) {
        if (cannotStart(player) != null) {
            return false;
        }

        ServerLevel arena = arena(player.server);
        int slot = 0;

        while (bySlot(slot) != null) {
            slot++;
        }

        CompoundTag back = new CompoundTag();
        back.putString("dim", player.level().dimension().location().toString());
        back.putDouble("x", player.getX());
        back.putDouble("y", player.getY());
        back.putDouble("z", player.getZ());
        back.putFloat("yRot", player.getYRot());
        back.putFloat("xRot", player.getXRot());
        player.getPersistentData().put("eomcraft_tweaks_bossrush_return", back);
        ArenaGuard.clearEntities(arena, slot);
        ArenaGuard.build(arena, slot);
        BossRushSession session = new BossRushSession(player, slot, BossOrder.bosses(), seconds((Integer)ParryConfig.BOSS_RUSH_TIME_LIMIT.get()));
        session.placeTombstone(arena, null);
        SESSIONS.put(player.getUUID(), session);
        Vec3 at = BossRush.playerSpawn(slot);
        player.stopRiding();
        player.teleportTo(arena, at.x, at.y, at.z, 0.0F, 0.0F);
        player.fallDistance = 0.0F;
        session.sync(player);
        player.displayClientMessage(
            Component.translatable(
                    "message.eomcraft_tweaks.bossrush.welcome", new Object[]{session.bosses.size(), BossRushSession.time(session.remainingTicks)}
                )
                .withStyle(ChatFormatting.LIGHT_PURPLE),
            false
        );
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (!SESSIONS.isEmpty()) {
            ServerLevel arena = arena(server);
            Iterator<BossRushSession> it = SESSIONS.values().iterator();

            while (it.hasNext()) {
                BossRushSession session = it.next();
                ServerPlayer player = server.getPlayerList().getPlayer(session.playerId);
                if (player != null && arena != null) {
                    if (player.level() != arena && session.state != BossRushState.CLEAR && session.state != BossRushState.FAILED) {
                        ArenaGuard.clearEntities(arena, session.slot);
                        it.remove();
                        hideHud(player);
                    } else if (!session.tick(arena, player)) {
                        it.remove();
                        sendBack(player);
                    }
                } else {
                    if (arena != null) {
                        ArenaGuard.clearEntities(arena, session.slot);
                    }

                    it.remove();
                }
            }
        }
    }

    public static void abort(ServerPlayer player, Component reason) {
        BossRushSession session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            ServerLevel arena = arena(player.server);
            if (arena != null) {
                ArenaGuard.clearEntities(arena, session.slot);
            }

            player.displayClientMessage(
                Component.translatable("message.eomcraft_tweaks.bossrush.failed_reason", new Object[]{reason}).withStyle(ChatFormatting.RED), false
            );
            sendBack(player);
        }
    }

    public static void logout(ServerPlayer player) {
        BossRushSession session = SESSIONS.remove(player.getUUID());
        ServerLevel arena = arena(player.server);
        if (session != null && arena != null) {
            ArenaGuard.clearEntities(arena, session.slot);
        }
    }

    public static void sendBack(ServerPlayer player) {
        hideHud(player);
        MinecraftServer server = player.server;
        CompoundTag back = player.getPersistentData().getCompound("eomcraft_tweaks_bossrush_return");
        player.getPersistentData().remove("eomcraft_tweaks_bossrush_return");
        ServerLevel target = null;
        ResourceLocation dim = ResourceLocation.tryParse(back.getString("dim"));
        if (dim != null) {
            target = server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        }

        player.stopRiding();
        player.clearFire();
        player.fallDistance = 0.0F;
        if (target != null && target.dimension() != BossRush.ARENA) {
            player.teleportTo(target, back.getDouble("x"), back.getDouble("y"), back.getDouble("z"), back.getFloat("yRot"), back.getFloat("xRot"));
        } else {
            ServerLevel overworld = server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot(), player.getXRot());
        }
    }

    private static void hideHud(ServerPlayer player) {
        ParryNetwork.sendTo(player, new BossRushPackets.Sync(BossRushState.NONE.ordinal(), 0, 0, 0, 0));
    }

    public static void startNow(ServerPlayer player) {
        BossRushSession session = get(player);
        if (session != null && (session.state == BossRushState.REST || session.state == BossRushState.ENTERING)) {
            ServerLevel arena = arena(player.server);
            if (arena != null && player.level() == arena) {
                session.summon(arena, player);
            }
        }
    }

    public static void skip(ServerPlayer player) {
        BossRushSession session = get(player);
        ServerLevel arena = arena(player.server);
        if (session != null && arena != null) {
            session.skip(arena, player);
        }
    }

    public static void setTime(ServerPlayer player, int seconds) {
        BossRushSession session = get(player);
        if (session != null) {
            session.remainingTicks = Math.max(1, seconds * 20);
            session.sync(player);
        }
    }

    public static void clearAll() {
        SESSIONS.clear();
    }

    static int restTicks() {
        return seconds((Integer)ParryConfig.BOSS_RUSH_REST.get());
    }

    private static int seconds(int s) {
        return s * 20;
    }

    public static boolean isArena(Level level) {
        return level.dimension() == BossRush.ARENA;
    }

    static List<BossRushSession> sessions() {
        return List.copyOf(SESSIONS.values());
    }

    private BossRushManager() {
    }
}
