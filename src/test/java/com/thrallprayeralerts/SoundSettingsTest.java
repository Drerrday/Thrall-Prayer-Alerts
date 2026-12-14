package com.thrallprayeralerts;

import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.InputStream;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.events.ConfigChanged;
import org.junit.Test;
import static org.junit.Assert.*;

public class SoundSettingsTest {
    private final ThrallPrayerAlertsConfig defaults = new ThrallPrayerAlertsConfig() {};

    @Test public void routesPerAlert() {
        for (Alert type : Alert.values()) {
            String prefix = type.name().toLowerCase(java.util.Locale.ROOT);
            assertEquals(type, SoundSettings.target(prefix + "Preview", "true", defaults));
            assertEquals(type, SoundSettings.target(prefix + "Sound", "CUSTOM", defaults));
            assertNull(SoundSettings.target(prefix + "Preview", "false", defaults));
            assertNull(SoundSettings.target(prefix + "Sound", "PRAYER_LOW", defaults));
            assertNull(SoundSettings.target(prefix + "Volume", "75", defaults));
        }
    }

    @Test public void onlyInteractiveChangesPlay() throws Exception {
        ThrallPrayerAlertsConfig config = new ThrallPrayerAlertsConfig() {
            @Override public boolean prayerPreview() { return true; }
        };
        assertNull(SoundSettings.target("warningSound", "PRAYER_LOW", config));
        assertEquals(Alert.PRAYER, SoundSettings.target("prayerSound", "PRAYER_LOW", config));
        LinkedBlockingQueue<String> results = new LinkedBlockingQueue<>();
        ThrallAudioManager audio = new ThrallAudioManager(() -> null, config, results::add, new AudioPlayer() {
            @Override public void play(InputStream stream, float gain) { results.add("played"); }
        });
        SoundSettings settings = new SoundSettings(null, config);
        ConfigChanged event = new ConfigChanged();
        event.setKey("prayerPreview");
        event.setOldValue("false");
        event.setNewValue("true");
        try {
            SwingUtilities.invokeAndWait(() -> settings.changed(event, audio));
            SwingUtilities.invokeAndWait(() -> {
                JButton button = new JButton();
                button.addMouseListener(new MouseAdapter() {
                    @Override public void mousePressed(MouseEvent e) { settings.changed(event, audio); }
                });
                Toolkit.getDefaultToolkit().getSystemEventQueue().postEvent(
                    new MouseEvent(button, MouseEvent.MOUSE_PRESSED, 1, 0, 1, 1, 1, false));
            });
            assertEquals("played", results.poll(3, TimeUnit.SECONDS));
            assertNull(results.poll(200, TimeUnit.MILLISECONDS));
        } finally {
            settings.close();
            audio.close();
        }
    }
}
