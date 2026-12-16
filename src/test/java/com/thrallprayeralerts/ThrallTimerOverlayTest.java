package com.thrallprayeralerts;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThrallTimerOverlayTest {
    private final ThrallTimerOverlay timer = new ThrallTimerOverlay();
    private static final long SECOND = 1_000_000_000L;

    @Test public void earlyDepartureStartsOnlyOneTimeout() {
        timer.update(null, -1, 5, 0);
        assertNull(timer.visibleLine(0));
        timer.update("Ghost", 30, 5, SECOND);
        timer.update(null, -1, 5, 2 * SECOND);
        timer.update(null, -1, 5, 11 * SECOND);
        assertNotNull(timer.visibleLine(12 * SECOND - 1));
        assertNull(timer.visibleLine(12 * SECOND));
    }

    @Test public void zeroCannotKeepTimerVisibleOrRestartOnLateDeparture() {
        timer.update("Ghost", 0, 5, 0);
        timer.update("Ghost", 0, 5, 9 * SECOND);
        assertNotNull(timer.visibleLine(10 * SECOND - 1));
        assertNull(timer.visibleLine(10 * SECOND));
        timer.update("Ghost", 0, 5, 15 * SECOND);
        timer.update(null, -1, 5, 16 * SECOND);
        assertNull(timer.visibleLine(16 * SECOND));
    }

    @Test public void recastCancelsPreviousTimeoutAndClearHidesImmediately() {
        timer.update("Ghost", 0, 5, 0);
        timer.update("Skeleton", 60, 5, 8 * SECOND);
        assertNotNull(timer.visibleLine(11 * SECOND));
        timer.update(null, -1, 5, 12 * SECOND);
        assertNotNull(timer.visibleLine(13 * SECOND));
        timer.clear();
        timer.update(null, -1, 5, 14 * SECOND);
        assertNull(timer.visibleLine(14 * SECOND));
    }

    @Test public void activeWithUnknownDurationDoesNotExpire() {
        timer.update("Thrall", -1, 5, 0);
        assertNotNull(timer.visibleLine(20 * SECOND));
    }
}
