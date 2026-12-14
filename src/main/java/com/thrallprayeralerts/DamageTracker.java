package com.thrallprayeralerts;

import static net.runelite.api.HitsplatID.*;
import java.util.concurrent.TimeUnit;

final class DamageTracker {
    private long last;
    private boolean alerted;

    void reset() { alerted = false; }

    boolean accept(boolean local, int type, int amount, ThrallPrayerAlertsConfig config, long now) {
        if (!local || !config.enabled() || !config.damageEnabled() || config.damageVolume() <= 0
            || amount < Math.max(1, config.damageThreshold())) return false;
        switch (type) {
            case DAMAGE_ME: case DAMAGE_OTHER: case DAMAGE_MAX_ME:
            case DAMAGE_ME_CYAN: case DAMAGE_OTHER_CYAN: case DAMAGE_MAX_ME_CYAN:
            case DAMAGE_ME_ORANGE: case DAMAGE_OTHER_ORANGE: case DAMAGE_MAX_ME_ORANGE:
            case DAMAGE_ME_YELLOW: case DAMAGE_OTHER_YELLOW: case DAMAGE_MAX_ME_YELLOW:
            case DAMAGE_ME_WHITE: case DAMAGE_OTHER_WHITE: case DAMAGE_MAX_ME_WHITE:
                break;
            default:
                return false;
        }
        if (alerted && now - last < TimeUnit.MILLISECONDS.toNanos(config.damageCooldown())) return false;
        alerted = true;
        last = now;
        return true;
    }
}
