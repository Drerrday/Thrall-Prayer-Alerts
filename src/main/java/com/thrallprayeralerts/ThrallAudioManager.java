package com.thrallprayeralerts;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import net.runelite.client.util.Filepath;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.runelite.client.audio.AudioPlayer;
import javax.swing.SwingUtilities;

final class ThrallAudioManager {
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Thrall & Prayer Alerts audio");
        t.setDaemon(true);
        return t;
    });
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ThrallAudioManager.class);
    private final AtomicLong damageGeneration = new AtomicLong();
    private final Semaphore damageSlots = new Semaphore(8);
    private final Queue<Long> damageEnds = new PriorityQueue<>();
    private byte[] damageDefault;
    private boolean warned;
    private final AtomicLong thrallGeneration = new AtomicLong();
    private final AtomicLong prayerGeneration = new AtomicLong();
    private final AudioPlayer player;
    private final Map<ReminderSound, byte[]> cache = new EnumMap<>(ReminderSound.class);
    interface Directory {
        Filepath get() throws IOException;
    }

    private final Directory directory;
    private final ThrallPrayerAlertsConfig config;
    private final Consumer<String> status;

    ThrallAudioManager(Directory directory, ThrallPrayerAlertsConfig config, Consumer<String> status, AudioPlayer player) {
        this.player = player;
        this.directory = directory;
        this.config = config;
        this.status = status;
    }

    private void report(String text) {
        SwingUtilities.invokeLater(() -> status.accept(text));
    }

    private Filepath stored(Alert type) throws IOException {
        return directory.get().joinSegment(type.name().toLowerCase(Locale.ROOT) + ".wav");
    }

    void checkSaved(Alert type, Consumer<Boolean> show) {
        worker.execute(() -> {
            try {
                boolean saved = stored(type).isFile();
                SwingUtilities.invokeLater(() -> show.accept(saved));
            } catch (Exception e) {
                report("Cannot access plugin folder");
            }
        });
    }

    void save(Alert type, Filepath selected, Consumer<Boolean> show) {
        if (worker.isShutdown()) return;
        worker.execute(() -> {
            try {
                Filepath target = stored(type);
                if (selected == null) {
                    if (target.exists()) target.delete();
                } else {
                    byte[] wav = read(ReminderSound.CUSTOM, selected);
                    Filepath folder = target.getParent();
                    folder.createDirectories();
                    Filepath temp = folder.createTempFile("import", ".wav");
                    try {
                        temp.write(wav);
                        temp.moveTo(target, StandardCopyOption.REPLACE_EXISTING);
                    } finally {
                        if (temp.exists()) temp.delete();
                    }
                }
                SwingUtilities.invokeLater(() -> show.accept(selected != null));
            } catch (Exception e) {
                report("Import or removal failed. Check the plugin folder and use a PCM WAV up to 15 seconds and 8 MB.");
            }
        });
    }

    void play(Alert type, boolean preview) {
        if (type == Alert.DAMAGE) {
            playDamage(preview);
            return;
        }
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
            byte[] sample;
            try {
                sample = cache.get(sound);
                if (sample == null) {
                    sample = read(sound, sound == ReminderSound.CUSTOM ? stored(type) : null);
                    if (sound != ReminderSound.CUSTOM) cache.put(sound, sample);
                }
            } catch (Exception e) {
                if (preview) report("Could not read this recording. Check your WAV file.");
                return;
            }
            if (id != generation.get()) return;
            try {
                player.play(new ByteArrayInputStream(sample), gain(volume));
            } catch (Exception e) {
                if (preview) report("Check WAV or audio output");
            }
        });
    }

    void cancelDamage() {
        damageGeneration.incrementAndGet();
    }

    private void playDamage(boolean preview) {
        int volume = config.damageVolume();
        if (volume <= 0) {
            if (preview) report("Volume is zero");
            return;
        }
        boolean custom = config.damageSound() == DamageSound.CUSTOM;
        long id = damageGeneration.get();
        if (worker.isShutdown() || !damageSlots.tryAcquire()) return;
        worker.execute(() -> {
            try {
                if (id != damageGeneration.get()) return;
                // RuneLite owns the clips. Bound both queued requests and overlapping recordings.
                long now = System.nanoTime();
                while (!damageEnds.isEmpty() && damageEnds.peek() <= now) damageEnds.remove();
                if (damageEnds.size() >= 8) return;
                if (custom) {
                    try {
                        startDamage(read(ReminderSound.CUSTOM, stored(Alert.DAMAGE)), volume, id);
                        warned = false;
                        return;
                    } catch (Exception ex) {
                        if (!warned) LOG.warn("Cannot play damage.wav, using bundled audio", ex);
                        warned = true;
                        if (preview) report("Custom WAV unavailable. Playing the default sound.");
                    }
                }
                if (damageDefault == null) {
                    try (InputStream in = getClass().getResourceAsStream("/high_damage_alert.wav")) {
                        if (in == null) throw new IOException("Missing high_damage_alert.wav");
                        byte[] bytes = in.readNBytes(8000001);
                        validateWav(bytes);
                        damageDefault = bytes;
                    }
                }
                startDamage(damageDefault, volume, id);
            } catch (Exception ex) {
                LOG.warn("Cannot play high damage alert", ex);
                if (preview) report("Check the high damage recording or audio output.");
            } finally {
                damageSlots.release();
            }
        });
    }

    private void startDamage(byte[] bytes, int volume, long id) throws Exception {
        long duration = validateWav(bytes);
        if (id != damageGeneration.get()) return;
        player.play(new ByteArrayInputStream(bytes), gain(volume));
        damageEnds.add(System.nanoTime() + duration);
    }

    // AudioPlayer uses decibels. Zero volume skips playback entirely.
    static float gain(int volume) {
        return (float) (20 * Math.log10(Math.min(100, volume) / 100.0));
    }

    // RuneLite owns active clips. Invalidate only requests still in the queue.
    void stop() {
        cancelDamage();
        thrallGeneration.incrementAndGet();
        prayerGeneration.incrementAndGet();
    }

    void close() {
        stop();
        worker.shutdownNow();
    }

    static byte[] read(ReminderSound sound, Filepath file) throws IOException {
        InputStream stream;
        if (sound == ReminderSound.CUSTOM) {
            if (file == null || !file.getFileName().toLowerCase(Locale.ROOT).endsWith(".wav")
                || !file.isFile() || file.size() > 8000000)
                throw new IOException("Expected a local WAV");
            stream = file.openInputStream();
        } else {
            stream = ThrallAudioManager.class.getResourceAsStream("/" + sound.name().toLowerCase(Locale.ROOT) + ".wav");
            if (stream == null) throw new IOException("Missing resource");
        }
        try (InputStream in = stream) {
            byte[] raw = in.readNBytes(8000001);
            validateWav(raw);
            return raw;
        }
    }

    // Check PCM dimensions before handing the same bounded bytes to RuneLite.
    // Walk RIFF chunks because recordings can contain metadata before the audio.
    private static long validateWav(byte[] raw) throws IOException {
        ByteBuffer wav = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        if (raw.length < 44 || raw.length > 8000000 || wav.getInt(0) != 0x46464952
            || wav.getInt(4) != raw.length - 8 || wav.getInt(8) != 0x45564157)
            throw new IOException("Invalid RIFF/WAVE header");

        int frameSize = 0;
        int rate = 0;
        for (int pos = 12; pos <= raw.length - 8;) {
            int tag = wav.getInt(pos);
            int length = wav.getInt(pos + 4);
            pos += 8;
            if (length < 0 || length > raw.length - pos) throw new IOException("Truncated chunk");
            if (tag == 0x20746d66) { // fmt
                if (length < 16 || frameSize != 0 || wav.getShort(pos) != 1)
                    throw new IOException("Expected PCM");
                int channels = wav.getShort(pos + 2);
                rate = wav.getInt(pos + 4);
                frameSize = wav.getShort(pos + 12);
                int bits = wav.getShort(pos + 14);
                if (channels < 1 || channels > 2 || rate < 8000 || rate > 96000
                    || bits < 8 || bits > 32 || bits % 8 != 0 || frameSize != channels * bits / 8
                    || wav.getInt(pos + 8) != rate * frameSize)
                    throw new IOException("Invalid PCM format");
            } else if (tag == 0x61746164) { // data
                if (frameSize == 0 || length == 0 || length % frameSize != 0 || length / frameSize > rate * 15)
                    throw new IOException("Invalid recording length");
                return TimeUnit.SECONDS.toNanos(length / frameSize) / rate;
            }
            pos += length + (length & 1);
        }
        throw new IOException("Missing audio data");
    }
}
