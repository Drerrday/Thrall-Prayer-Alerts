package com.betterthrallreminder;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.runelite.client.ui.PluginPanel;

final class SoundPanel extends PluginPanel {
    private final JLabel message = new JLabel(" ");
    private final EnumMap<Alert, JTextField> fields = new EnumMap<>(Alert.class);

    void status(String text) { message.setText(text); }

    void bind(ThrallAudioManager audio) {
        setLayout(new GridLayout(0, 1, 0, 6));
        add(new JLabel("Better Thrall Reminder"));
        add(new JLabel("<html>Choose Custom Sound in settings.<br>Save each WAV path here.</html>"));
        for (Alert type : Alert.values()) {
            String title = type == Alert.WARNING ? "Warning" : type == Alert.PRAYER ? "Low Prayer" : "Expiration";
            add(new JLabel(title + " WAV"));
            JTextField field = new JTextField();
            fields.put(type, field);
            add(field);
            JPanel row = new JPanel(new GridLayout(1, 2, 4, 0));
            JButton browse = new JButton("Browse");
            browse.addActionListener(e -> {
                JFileChooser chooser = new JFileChooser();
                chooser.setFileFilter(new FileNameExtensionFilter("WAV audio", "wav"));
                if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
                    field.setText(chooser.getSelectedFile().getAbsolutePath());
            });
            row.add(browse);
            JButton save = new JButton("Save");
            save.addActionListener(e -> audio.save(type, field.getText().trim()));
            row.add(save);
            add(row);
            JButton test = new JButton("Test " + title + " Sound");
            test.addActionListener(e -> audio.play(type, true));
            add(test);
        }
        add(message);
        audio.loadPaths(paths -> fields.forEach((type, field) -> {
            if (field.getText().isEmpty()) field.setText(paths.getProperty(type.name(), ""));
        }));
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
