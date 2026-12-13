package com.eomcraft.tweaks.bossrush;

public enum BossRushState {
    NONE,
    ENTERING,
    FIGHTING,
    REST,
    CLEAR,
    FAILED,
    SUMMONING;

    public static BossRushState byId(int id) {
        BossRushState[] values = values();
        return id >= 0 && id < values.length ? values[id] : NONE;
    }
}
