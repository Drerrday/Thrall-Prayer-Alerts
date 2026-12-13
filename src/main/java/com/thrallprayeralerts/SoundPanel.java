package com.thrallprayeralerts;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.*;
import net.runelite.client.util.Filepath;
import net.runelite.client.ui.PluginPanel;

final class SoundPanel extends PluginPanel {
    private final JLabel message = new JLabel(" ");
    void status(String text) { message.setText(text); }

    void bind(ThrallAudioManager audio) {
        setLayout(new GridLayout(0, 1, 0, 6));
        add(new JLabel("Thrall & Prayer Alerts"));
        add(new JLabel("<html>Choose Custom Sound in settings.<br>Import each WAV here.</html>"));
        for (Alert type : Alert.values()) {
            String title = type == Alert.WARNING ? "Warning" : type == Alert.PRAYER ? "Low Prayer" : "Expiration";
            JLabel label = new JLabel(title);
            add(label);
            java.util.function.Consumer<Boolean> show = saved ->
                label.setText(title + (saved ? " • WAV saved" : " • No WAV"));
            audio.checkSaved(type, show);
            JPanel row = new JPanel(new GridLayout(1, 2, 4, 0));
            JButton browse = new JButton("Import WAV");
            browse.setMargin(new Insets(2, 2, 2, 2));
            browse.addActionListener(e -> {
                List<Filepath> files = new Filepath.Chooser().setIsOpen().setAcceptsFiles()
                    .addExtensionFilter("WAV audio", "wav").showDialog(this);
                if (files != null && !files.isEmpty()) audio.save(type, files.get(0), show);
            });
            row.add(browse);
            JButton clear = new JButton("Clear");
            clear.addActionListener(e -> audio.save(type, null, show));
            row.add(clear);
            add(row);
            JButton test = new JButton("Test " + title + " Sound");
            test.addActionListener(e -> audio.play(type, true));
            add(test);
        }
        add(message);
    }

    static BufferedImage icon() {
        BufferedImage image = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(158, 230, 215));
        g.fillRoundRect(2, 1, 14, 16, 12, 12);
        g.fillPolygon(new int[]{2,2,6,9,12,16,16}, new int[]{9,17,14,17,14,17,9}, 7);
        g.setColor(Color.DARK_GRAY);
        g.fillRect(5, 6, 3, 4);
        g.fillRect(11, 6, 3, 4);
        g.dispose();
        return image;
    }
}
