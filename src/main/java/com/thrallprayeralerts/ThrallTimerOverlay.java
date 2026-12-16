package com.thrallprayeralerts;

import java.awt.*;
import java.util.concurrent.TimeUnit;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.components.LineComponent;

final class ThrallTimerOverlay extends OverlayPanel {
    private static final long TIMEOUT = TimeUnit.SECONDS.toNanos(10);
    private LineComponent line;
    private String lastName;
    private boolean ending;
    private long endedAt;

    ThrallTimerOverlay() { setPosition(OverlayPosition.TOP_LEFT); }

    synchronized void clear() {
        line = null;
        lastName = null;
        ending = false;
    }

    synchronized void update(String name, int ticks, int seconds, long now) {
        // Start once, even if the active flag stays set at zero or clears later.
        if (name == null || ticks == 0) {
            if (ending && (name != null || lastName == null)) return;
            if (name != null) lastName = name;
            if (lastName == null) return;
            if (!ending) endedAt = now;
            ending = true;
            line = LineComponent.builder().left(lastName)
                .right(name == null ? "Expired" : "Ending").rightColor(Color.RED).build();
            if (name == null) lastName = null;
            return;
        }
        ending = false;
        lastName = name;
        Color color = ticks < 0 ? Color.WHITE : ticks <= 2 ? Color.RED
            : ticks <= ThrallTracker.window(seconds) ? Color.YELLOW : Color.WHITE;
        line = LineComponent.builder().left(name).leftColor(color).rightColor(color)
            .right(ticks < 0 ? "Active" : (ticks * 3 + 4) / 5 + "s").build();
    }

    synchronized LineComponent visibleLine(long now) {
        return ending && now - endedAt >= TIMEOUT ? null : line;
    }

    @Override public Dimension render(Graphics2D graphics) {
        LineComponent current = visibleLine(System.nanoTime());
        if (current == null) return null;
        panelComponent.getChildren().add(current);
        return super.render(graphics);
    }
}
