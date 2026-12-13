package com.eomcraft.tweaks.client;

import com.eomcraft.tweaks.level.LevelStat;
import com.eomcraft.tweaks.network.S2CLevelSyncPacket;

public final class ClientLevelState {
    private static final int STATS = LevelStat.values().length;
    private static final S2CLevelSyncPacket DEFAULT = new S2CLevelSyncPacket(1, 0, 1, false, 0, new int[STATS], new float[STATS], new boolean[STATS], "");
    private static S2CLevelSyncPacket state = DEFAULT;

    public static void set(S2CLevelSyncPacket newState) {
        state = newState;
    }

    public static int level() {
        return state.level();
    }

    public static int xp() {
        return state.xp();
    }

    public static int xpToNext() {
        return Math.max(1, state.xpToNext());
    }

    public static boolean maxLevel() {
        return state.maxLevel();
    }

    public static int points() {
        return state.points();
    }

    public static int spent(LevelStat stat) {
        return state.spent()[stat.ordinal()];
    }

    public static float perPoint(LevelStat stat) {
        return state.perPoint()[stat.ordinal()];
    }

    public static boolean available(LevelStat stat) {
        return state.available()[stat.ordinal()];
    }

    public static float bonus(LevelStat stat) {
        return spent(stat) * perPoint(stat);
    }

    public static String gateEntity() {
        return state.gateEntity();
    }

    public static float progress() {
        return maxLevel() ? 1.0F : Math.min(1.0F, (float)xp() / xpToNext());
    }

    public static void reset() {
        state = DEFAULT;
    }

    private ClientLevelState() {
    }
}
