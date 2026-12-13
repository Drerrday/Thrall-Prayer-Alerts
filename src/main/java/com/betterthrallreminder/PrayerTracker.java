package com.betterthrallreminder;

final class PrayerTracker {
    private int previous = -1;

    void reset() {
        previous = -1;
    }

    boolean update(int points, int threshold, boolean enabled) {
        boolean crossed = previous > threshold && points >= 0 && points <= threshold;
        previous = points;
        return enabled && crossed;
    }
}
