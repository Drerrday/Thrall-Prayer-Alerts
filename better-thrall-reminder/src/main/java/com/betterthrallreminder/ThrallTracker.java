package com.betterthrallreminder;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ThrallTracker {
    private static final Pattern SUCCESS = Pattern.compile(
        "You resurrect a (lesser|superior|greater) (ghostly|ghost|skeletal|skeleton|zombified|zombie) thrall\\.$",
        Pattern.CASE_INSENSITIVE);
    private boolean cooldown, sampled, active, timed, warned;
    private int deadline;
    String name;

    static String parse(String message) {
        Matcher m = SUCCESS.matcher(message);
        if (!m.find()) return null;
        String tier = m.group(1).toLowerCase(Locale.ROOT);
        char family = Character.toLowerCase(m.group(2).charAt(0));
        return Character.toUpperCase(tier.charAt(0)) + tier.substring(1)
            + (family == 'g' ? " Ghost" : family == 's' ? " Skeleton" : " Zombie");
    }

    static int duration(int magic, boolean master) {
        return magic * (master ? 2 : 1);
    }

    static int window(int seconds) {
        return (seconds * 5 + 2) / 3;
    }

    void reset() {
        cooldown = sampled = active = timed = warned = false;
        name = null;
    }

    int remaining(int tick) {
        return timed ? Math.max(0, deadline - tick) : -1;
    }

    Alert sample(int tick, boolean present, boolean cooling, boolean loading, String summon,
                 int lifetime, int seconds, boolean warning, boolean expiration) {
        // A changed active bit across a region rebuild has an unknown cause or start time.
        if (loading && present != active) reset();
        // A cooldown restart captures a successful recast when chat is filtered.
        if (!loading && present && sampled && !cooldown && cooling && summon == null)
            summon = "Thrall";
        cooldown = cooling;
        return update(tick, present, summon, lifetime, seconds, warning, expiration);
    }

    // Sample once after all server updates. A replacement can leave the active bit high.
    Alert update(int tick, boolean present, String summon, int lifetime, int seconds,
                 boolean warning, boolean expiration) {
        boolean rising = sampled && !active;
        sampled = true;
        if (!present) {
            boolean ended = active;
            active = timed = false;
            name = null;
            return ended && expiration ? Alert.EXPIRATION : null;
        }
        if (summon != null || rising) {
            name = summon == null ? "Thrall" : summon;
            deadline = tick + lifetime;
            timed = lifetime > 0;
            warned = false;
        } else if (!active) {
            name = "Thrall";
        }
        active = true;
        int left = remaining(tick);
        if (warning && !warned && left > 0 && left <= window(seconds)) {
            warned = true;
            return Alert.WARNING;
        }
        return null;
    }
}
