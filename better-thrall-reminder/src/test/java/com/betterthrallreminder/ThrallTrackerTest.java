package com.betterthrallreminder;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThrallTrackerTest {
    private final ThrallTracker t = new ThrallTracker();

    private Alert step(int tick, boolean active) {
        return t.update(tick, active, null, 99, 5, true, true);
    }

    @Test public void nineVariants() {
        String[] names = {"Ghost", "Skeleton", "Zombie"};
        String[] words = {"ghostly", "skeletal", "zombified"};
        for (String tier : new String[]{"Lesser", "Superior", "Greater"})
            for (int i = 0; i < 3; i++)
                assertEquals(tier + " " + names[i], ThrallTracker.parse(
                    "@mes_hl_mag@You resurrect a " + tier.toLowerCase(java.util.Locale.ROOT)
                        + " " + words[i] + " thrall."));
    }

    @Test public void unsuccessful() {
        assertNull(ThrallTracker.parse("You cannot resurrect a thrall here."));
        assertNull(t.update(0, false, "Greater Ghost", 99, 5, true, true));
        assertNull(t.name);
        assertNull(step(99, false));
    }

    @Test public void boostedMagicAndRewards() {
        assertEquals(104, ThrallTracker.duration(104, false));
        assertEquals(208, ThrallTracker.duration(104, true));
    }

    @Test public void windowNeverLate() {
        for (int seconds = 1; seconds <= 15; seconds++) {
            int ticks = ThrallTracker.window(seconds);
            assertTrue(ticks * 600 >= seconds * 1000);
            assertTrue((ticks - 1) * 600 < seconds * 1000);
        }
    }

    @Test public void onceAtNineThenConfirmedEnd() {
        step(0, false);
        step(1, true);
        assertNull(step(90, true));
        assertEquals(Alert.WARNING, step(91, true));
        assertNull(step(92, true));
        assertNull(step(100, true));
        assertEquals(Alert.EXPIRATION, step(101, false));
        assertNull(step(102, false));
    }

    @Test public void replacementWithoutInactiveTick() {
        step(0, false);
        step(1, true);
        assertEquals(Alert.WARNING, step(91, true));
        assertNull(t.update(92, true, "Greater Skeleton", 110, 5, true, true));
        assertEquals(102, t.remaining(100));
        assertEquals(Alert.WARNING, step(193, true));
        assertEquals(Alert.EXPIRATION, step(202, false));
    }

    @Test public void earlyEnd() {
        step(0, false);
        step(1, true);
        assertEquals(Alert.EXPIRATION, step(4, false));
        assertNull(step(91, false));
    }

    @Test public void unknownStartAndSessionReset() {
        step(10, true);
        assertEquals(-1, t.remaining(11));
        assertNull(step(100, true));
        assertEquals(Alert.EXPIRATION, step(101, false));
        step(102, true);
        t.reset();
        assertNull(step(103, false));
    }

    @Test public void settingsChangeAndSkippedTicks() {
        step(0, false);
        step(1, true);
        assertNull(step(79, true));
        assertEquals(Alert.WARNING, t.update(80, true, null, 60, 12, true, false));
        assertNull(step(95, true));
    }

    @Test public void independentSwitches() {
        for (int flags = 0; flags < 4; flags++) {
            boolean warn = (flags & 1) != 0, expire = (flags & 2) != 0;
            step(0, false);
            step(1, true);
            assertEquals(warn ? Alert.WARNING : null, t.update(91, true, null, 99, 5, warn, expire));
            assertEquals(expire ? Alert.EXPIRATION : null, t.update(100, false, null, 99, 5, warn, expire));
            assertNull(step(101, false));
        }
    }

    @Test public void filteredRecast() {
        step(0, false);
        step(1, true);
        assertNull(t.sample(91, true, true, false, null, 99, 5, true, true));
        assertEquals(99, t.remaining(91));
        t.sample(92, true, true, false, null, 99, 5, true, true);
        assertEquals(98, t.remaining(92));
    }

    @Test public void regionChange() {
        step(0, false);
        step(1, true);
        assertNull(t.sample(60, true, false, true, null, 99, 5, true, true));
        assertEquals(40, t.remaining(60));
        assertNull(t.sample(61, false, false, true, null, 99, 5, true, true));
        assertNull(t.name);
    }

    @Test public void defaultSettings() {
        BetterThrallReminderConfig c = new BetterThrallReminderConfig() {};
        assertTrue(c.enabled() && c.warning() && c.expiration());
        assertFalse(c.timer() || c.chat());
        assertEquals(5, c.seconds());
        assertEquals(80, c.warningVolume());
        assertEquals(80, c.expirationVolume());
        assertEquals(ReminderSound.FIVE_SECONDS, c.warningSound());
        assertEquals(ReminderSound.SUMMON_A_THRALL, c.expirationSound());
    }
}
