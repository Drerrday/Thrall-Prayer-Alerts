package com.thrallprayeralerts;

import static net.runelite.api.HitsplatID.*;
import static org.junit.Assert.*;
import org.junit.Test;

public class DamageTrackerTest {
    private final DamageTracker tracker = new DamageTracker();
    private final ThrallPrayerAlertsConfig defaults = new ThrallPrayerAlertsConfig() {};

    @Test public void singleHitThresholdAndBurst() {
        for (int amount : new int[]{29,20,20,0})
            assertFalse(tracker.accept(true, DAMAGE_ME, amount, defaults, 0));
        for (int amount : new int[]{30,31,45,70})
            assertTrue(tracker.accept(true, DAMAGE_ME, amount, defaults, 0));
    }

    @Test public void filtersActorAndType() {
        assertFalse(tracker.accept(false, DAMAGE_ME, 55, defaults, 0));
        for (int type : new int[]{HEAL, BLOCK_ME, POISON, VENOM, DISEASE, PRAYER_DRAIN, BURN, BLEED, 999})
            assertFalse(tracker.accept(true, type, 55, defaults, 0));
        assertTrue(tracker.accept(true, DAMAGE_MAX_ME, 55, defaults, 0));
        assertTrue(tracker.accept(true, DAMAGE_OTHER, 55, defaults, 0));
    }

    @Test public void cooldownStartsOnlyOnQualifyingHits() {
        ThrallPrayerAlertsConfig config = new ThrallPrayerAlertsConfig() {
            public int damageThreshold() { return 40; }
            public int damageCooldown() { return 500; }
        };
        assertFalse(tracker.accept(true, DAMAGE_ME, 39, config, 0));
        assertTrue(tracker.accept(true, DAMAGE_ME, 40, config, 0));
        assertFalse(tracker.accept(true, DAMAGE_ME, 55, config, 499999999L));
        assertTrue(tracker.accept(true, DAMAGE_ME, 55, config, 500000000L));
        tracker.reset();
        assertTrue(tracker.accept(true, DAMAGE_ME, 55, config, 500000001L));
    }

    @Test public void switchesAndMute() {
        assertFalse(tracker.accept(true, DAMAGE_ME, 70, new ThrallPrayerAlertsConfig() {
            public boolean damageEnabled() { return false; }
        }, 0));
        assertFalse(tracker.accept(true, DAMAGE_ME, 70, new ThrallPrayerAlertsConfig() {
            public boolean enabled() { return false; }
        }, 0));
        assertFalse(tracker.accept(true, DAMAGE_ME, 70, new ThrallPrayerAlertsConfig() {
            public int damageVolume() { return 0; }
        }, 0));
    }
}
