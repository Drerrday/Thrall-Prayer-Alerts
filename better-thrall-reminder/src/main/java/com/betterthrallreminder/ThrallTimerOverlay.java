package com.betterthrallreminder;

import java.awt.*;
import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.components.LineComponent;

final class ThrallTimerOverlay extends OverlayPanel {
    volatile LineComponent line;

    ThrallTimerOverlay() { setPosition(OverlayPosition.TOP_LEFT); }

    void update(String name, int ticks, int seconds) {
        if (name == null) {
            line = null;
            return;
        }
        Color color = ticks < 0 ? Color.WHITE : ticks <= 2 ? Color.RED
            : ticks <= ThrallTracker.window(seconds) ? Color.YELLOW : Color.WHITE;
        line = LineComponent.builder().left(name).leftColor(color).rightColor(color)
            .right(ticks < 0 ? "Active" : ticks == 0 ? "Ending" : (ticks * 3 + 4) / 5 + "s").build();
    }

    @Override public Dimension render(Graphics2D graphics) {
        LineComponent current = line;
        if (current == null) return null;
        panelComponent.getChildren().add(current);
        return super.render(graphics);
    }
}
