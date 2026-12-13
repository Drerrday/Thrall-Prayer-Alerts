package com.betterthrallreminder;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javax.sound.sampled.*;
import javax.swing.SwingUtilities;

final class ThrallAudioManager {
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Better Thrall Reminder audio");
        t.setDaemon(true);
        return t;
    });
    private final AtomicLong thrallGeneration = new AtomicLong();
    private final AtomicLong prayerGeneration = new AtomicLong();
    private final ExecutorService playback = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "Reminder playback");
        t.setDaemon(true);
        return t;
    });
    private final Map<ReminderSound, Sample> cache = new EnumMap<>(ReminderSound.class);
    private final Properties paths = new Properties();
    private final Path settings;
    private final BetterThrallReminderConfig config;
    private final Consumer<String> status;

    ThrallAudioManager(Path settings, BetterThrallReminderConfig config, Consumer<String> status) {
        this.settings = settings;
        this.config = config;
        this.status = status;
    }

    private void report(String text) {
        SwingUtilities.invokeLater(() -> status.accept(text));
    }

    void loadPaths(Consumer<Properties> show) {
        worker.execute(() -> {
            if (Files.isRegularFile(settings)) {
                try (InputStream in = Files.newInputStream(settings)) {
                    paths.load(in);
                } catch (Exception e) { report("Cannot read saved paths"); }
            }
            Properties copy = (Properties) paths.clone();
            SwingUtilities.invokeLater(() -> show.accept(copy));
        });
    }

    void save(Alert type, String path) {
        if (worker.isShutdown()) return;
        worker.execute(() -> {
            try {
                if (!path.isEmpty()) read(ReminderSound.CUSTOM, path);
                Properties next = (Properties) paths.clone();
                next.setProperty(type.name(), path);
                Files.createDirectories(settings.getParent());
                try (OutputStream out = Files.newOutputStream(settings)) {
                    next.store(out, "Local WAV paths");
                }
                paths.putAll(next);
                report("Saved on this device");
            } catch (Exception e) { report("Not saved. Check WAV or folder"); }
        });
    }

    void play(Alert type, boolean preview) {
        boolean warning = type == Alert.WARNING;
        boolean prayer = type == Alert.PRAYER;
        AtomicLong generation = prayer ? prayerGeneration : thrallGeneration;
        ReminderSound sound = prayer ? config.prayerSound() : warning ? config.warningSound() : config.expirationSound();
        int volume = prayer ? config.prayerVolume() : warning ? config.warningVolume() : config.expirationVolume();
        if (worker.isShutdown()) return;
        if (volume <= 0) {
            if (preview) report("Volume is zero");
            return;
        }
        long id = generation.incrementAndGet();
        worker.execute(() -> {
            if (id != generation.get()) return;
            Sample sample;
            try {
                sample = cache.get(sound);
                if (sample == null) {
                    sample = read(sound, paths.getProperty(type.name(), ""));
                    if (sound != ReminderSound.CUSTOM) cache.put(sound, sample);
                }
            } catch (Exception e) {
                report("Check the selected WAV");
                return;
            }
            Sample selected = sample;
            // Keep file work responsive while simultaneous Prayer and thrall alerts play.
            try {
                playback.execute(() -> output(selected, volume, generation, id, preview));
            } catch (RejectedExecutionException ignored) { /* Plugin stopped. */ }
        });
    }

    private void output(Sample sample, int volume, AtomicLong generation, long id, boolean preview) {
        if (id != generation.get()) return;
        try {
            byte[] data = sample.pcm.clone();
            for (int i = 0; i < data.length; i += 2) {
                int value = (short)((data[i] & 255) | data[i+1] << 8);
                value = value * Math.min(100, volume) / 100;
                data[i] = (byte)value;
                data[i+1] = (byte)(value >> 8);
            }
            if (id != generation.get()) return;
            try (SourceDataLine line = AudioSystem.getSourceDataLine(sample.format)) {
                line.open(sample.format, sample.format.getFrameSize() * 2048);
                line.start();
                for (int pos = 0; pos < data.length && id == generation.get();) {
                    pos += line.write(data, pos, Math.min(1024, data.length - pos));
                }
                if (id == generation.get()) line.drain();
                else line.flush();
            }
            if (preview) report("Preview complete");
        } catch (Exception e) { report("Audio output unavailable"); }
    }

    void stop() {
        thrallGeneration.incrementAndGet();
        prayerGeneration.incrementAndGet();
    }

    void close() {
        stop();
        worker.shutdownNow();
        playback.shutdownNow();
    }

    static final class Sample {
        final AudioFormat format;
        final byte[] pcm;
        Sample(AudioFormat format, byte[] pcm) {
            this.format = format;
            this.pcm = pcm;
        }
    }

    static Sample read(ReminderSound sound, String path) throws Exception {
        InputStream stream;
        if (sound == ReminderSound.CUSTOM) {
            Path file = Path.of(path);
            if (!file.isAbsolute() || path.startsWith("//") || path.startsWith("\\\\")
                || !path.toLowerCase(Locale.ROOT).endsWith(".wav")
                || !Files.isRegularFile(file) || Files.size(file) > 8000000)
                throw new IOException("Expected a local WAV");
            stream = Files.newInputStream(file);
        } else {
            stream = ThrallAudioManager.class.getResourceAsStream("/" + sound.name().toLowerCase(Locale.ROOT) + ".wav");
            if (stream == null) throw new IOException("Missing resource");
        }
        try (InputStream in = stream) {
            byte[] raw = in.readNBytes(8000001);
            if (raw.length > 8000000 || AudioSystem.getAudioFileFormat(new ByteArrayInputStream(raw)).getType()
                != AudioFileFormat.Type.WAVE) throw new IOException("Invalid WAV");
            try (AudioInputStream source = AudioSystem.getAudioInputStream(new ByteArrayInputStream(raw))) {
                AudioFormat f = source.getFormat();
                int channels = f.getChannels();
                float rate = f.getSampleRate();
                long frames = source.getFrameLength();
                if (channels < 1 || channels > 2 || !(rate >= 8000 && rate <= 96000)
                    || frames <= 0 || frames > rate * 15 || f.getFrameSize() <= 0
                    || frames * f.getFrameSize() > raw.length) throw new IOException("Invalid dimensions");
                AudioFormat target = new AudioFormat(rate, 16, channels, true, false);
                try (AudioInputStream decoded = AudioSystem.getAudioInputStream(target, source)) {
                    int length = (int)frames * target.getFrameSize();
                    byte[] pcm = decoded.readNBytes(length);
                    if (pcm.length != length) throw new EOFException();
                    return new Sample(target, pcm);
                }
            }
        }
    }
}
