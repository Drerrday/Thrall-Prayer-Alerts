package com.betterthrallreminder;

import org.junit.Test;
import static org.junit.Assert.*;

public class PrayerTrackerTest {
    private final PrayerTracker tracker = new PrayerTracker();

    @Test public void eachThresholdAndRestore() {
        for (int threshold = 5; threshold <= 15; threshold++) {
            assertFalse(tracker.update(threshold + 1, threshold, true));
            assertTrue(tracker.update(threshold, threshold, true));
            assertFalse(tracker.update(threshold, threshold, true));
            assertFalse(tracker.update(0, threshold, true));
            assertFalse(tracker.update(threshold, threshold, true));
            assertFalse(tracker.update(50, threshold, true));
            assertTrue(tracker.update(2, threshold, true));
        }
    }

    @Test public void noFalseLoginOrHop() {
        assertFalse(tracker.update(8, 10, true));
        tracker.update(50, 10, true);
        tracker.reset();
        assertFalse(tracker.update(0, 10, true));
    }

    @Test public void disabledAndSettingsChange() {
        tracker.update(50, 10, true);
        assertFalse(tracker.update(9, 10, false));
        assertFalse(tracker.update(9, 10, true));
        assertFalse(tracker.update(9, 15, true));
        assertTrue(tracker.update(5, 5, true));
    }

    @Test public void defaultsAndBuiltInSound() throws Exception {
        BetterThrallReminderConfig c = new BetterThrallReminderConfig() {};
        assertTrue(c.lowPrayer());
        assertEquals(10, c.prayerThreshold());
        assertEquals(80, c.prayerVolume());
        assertEquals(ReminderSound.PRAYER_LOW, c.prayerSound());
        assertTrue(ThrallAudioManager.read(c.prayerSound(), "").pcm.length > 0);
    }
}
