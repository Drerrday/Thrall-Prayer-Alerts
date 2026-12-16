package com.thrallprayeralerts;

import java.awt.Component;
import java.awt.EventQueue;
import java.awt.event.InputEvent;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.util.Filepath;

final class SoundSettings {
    private final Component parent;
    private final ThrallPrayerAlertsConfig config;
    private volatile boolean closed;

    SoundSettings(Component parent, ThrallPrayerAlertsConfig config) {
        this.parent = parent;
        this.config = config;
    }

    void close() {
        closed = true;
    }

    void error(String message) {
        if (!closed) JOptionPane.showMessageDialog(parent, message,
            "Thrall & Prayer Alerts", JOptionPane.WARNING_MESSAGE);
    }

    // Only respond to interactive edits. Sync and startup events must never open a chooser.
    void changed(ConfigChanged event, ThrallAudioManager audio) {
        if (!SwingUtilities.isEventDispatchThread() || !(EventQueue.getCurrentEvent() instanceof InputEvent)
            || event.getOldValue() == null || event.getNewValue() == null) return;
        Alert type = target(event.getKey(), event.getNewValue(), config);
        if (type == null) return;
        // Let the settings dropdown close before showing any dialogs.
        SwingUtilities.invokeLater(() -> {
            if (closed) return;
            if (custom(type)) {
                audio.checkSaved(type, saved -> manage(type, saved, audio));
            } else if (preview(type, config)) {
                audio.play(type, true);
            }
        });
    }

    static Alert target(String key, String value, ThrallPrayerAlertsConfig config) {
        for (Alert type : Alert.values()) {
            String prefix = type.name().toLowerCase(java.util.Locale.ROOT);
            if (key.equals(prefix + "Preview") && Boolean.parseBoolean(value)) return type;
            if (key.equals(prefix + "Sound") && (ReminderSound.CUSTOM.name().equals(value)
                || preview(type, config))) return type;
        }
        return null;
    }

    private static boolean preview(Alert type, ThrallPrayerAlertsConfig config) {
        if (type == Alert.DAMAGE) return config.damagePreview();
        return type == Alert.WARNING ? config.warningPreview()
            : type == Alert.EXPIRATION ? config.expirationPreview() : config.prayerPreview();
    }

    private boolean custom(Alert type) {
        if (type == Alert.DAMAGE) return config.damageSound() == ReminderSound.CUSTOM;
        return (type == Alert.WARNING ? config.warningSound()
            : type == Alert.EXPIRATION ? config.expirationSound() : config.prayerSound()) == ReminderSound.CUSTOM;
    }

    private void manage(Alert type, boolean saved, ThrallAudioManager audio) {
        if (closed || !custom(type)) return;
        String label = type == Alert.DAMAGE ? "High damage" : type == Alert.WARNING ? "Warning" : type == Alert.PRAYER ? "Low Prayer" : "Expiration";
        String title = label + " custom sound";
        if (saved) {
            String[] choices = {"Preview", "Replace WAV", "Clear copy", "Close"};
            int choice = JOptionPane.showOptionDialog(parent, "A WAV is saved for " + label + ".",
                title, JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
            if (closed) return;
            if (choice == 0) audio.play(type, true);
            if (choice == 2 && JOptionPane.showConfirmDialog(parent,
                type == Alert.DAMAGE ? "Remove the saved copy and use the default sound?"
                    : "Remove the saved copy? This alert will be silent until you select another sound.",
                title, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION && !closed) {
                audio.save(type, null, ignored -> {});
            }
            if (choice != 1) return;
        }
        List<Filepath> files = new Filepath.Chooser().setIsOpen().setAcceptsFiles()
            .setDialogTitle("Import WAV for " + label).addExtensionFilter("WAV audio", "wav")
            .showDialog(parent);
        if (closed) return;
        if (files == null || files.isEmpty()) {
            if (!saved) error(type == Alert.DAMAGE ? "No WAV selected. The default sound will play." : "No custom WAV selected. Choose a built-in sound or toggle Preview sound on to import a WAV.");
            return;
        }
        audio.save(type, files.get(0), imported -> {
            if (closed || !imported || !custom(type)) return;
            if (preview(type, config)) audio.play(type, true);
            else JOptionPane.showMessageDialog(parent, "WAV imported for " + label + ". Turn on Preview sound to test it.",
                title, JOptionPane.INFORMATION_MESSAGE);
        });
    }
}
