package com.eomcraft.tweaks.client;

public final class ClientParryState {
    public static final int FLASH_TICKS = 6;
    public static final int HIT_PULSE_TICKS = 5;
    private static int windowTicks = 8;
    private static int window = 0;
    private static int total = 1;
    private static int remaining = 0;
    private static int flash = 0;
    private static int hitPulse = 0;
    private static int attemptCooldown = 50;

    public static boolean isReady() {
        return window <= 0 && remaining <= 0;
    }

    public static boolean isActive() {
        return window > 0;
    }

    public static void predictParry() {
        window = windowTicks;
        total = Math.max(attemptCooldown, 1);
        remaining = attemptCooldown;
        flash = 0;
    }

    public static void set(int newWindow, int newWindowTicks, int newTotal, int newRemaining, int newAttemptCooldown) {
        window = Math.max(newWindow, 0);
        windowTicks = Math.max(newWindowTicks, 1);
        total = Math.max(newTotal, 1);
        remaining = Math.max(newRemaining, 0);
        attemptCooldown = newAttemptCooldown;
        if (!isReady()) {
            flash = 0;
        }
    }

    public static void onParrySuccess() {
        hitPulse = 5;
    }

    public static void tick() {
        if (hitPulse > 0) {
            hitPulse--;
        }

        if (window > 0) {
            window--;
            if (window == 0 && remaining == 0) {
                flash = 6;
            }
        } else if (remaining > 0) {
            remaining--;
            if (remaining == 0) {
                flash = 6;
            }
        } else if (flash > 0) {
            flash--;
        }
    }

    public static float windowProgress(float partialTick) {
        return window <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (window - partialTick) / windowTicks));
    }

    public static float progress(float partialTick) {
        if (remaining <= 0) {
            return 1.0F;
        } else {
            return window > 0 ? 0.0F : Math.min(1.0F, 1.0F - (remaining - partialTick) / total);
        }
    }

    public static float flash(float partialTick) {
        return flash <= 0 ? 0.0F : Math.max(0.0F, (flash - partialTick) / 6.0F);
    }

    public static float hitPulse(float partialTick) {
        return hitPulse <= 0 ? 0.0F : Math.max(0.0F, (hitPulse - partialTick) / 5.0F);
    }

    public static void reset() {
        window = 0;
        total = 1;
        remaining = 0;
        flash = 0;
        hitPulse = 0;
    }

    private ClientParryState() {
    }
}
