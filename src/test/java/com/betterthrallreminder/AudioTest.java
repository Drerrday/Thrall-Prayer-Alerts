package com.betterthrallreminder;

import java.nio.file.*;
import java.io.*;
import java.util.concurrent.*;
import net.runelite.client.audio.AudioPlayer;
import java.util.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class AudioTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void bundledAudio() throws Exception {
        Set<Integer> hashes = new HashSet<>();
        for (ReminderSound sound : ReminderSound.values()) {
            if (sound == ReminderSound.CUSTOM) continue;
            byte[] wav = ThrallAudioManager.read(sound, "");
            assertTrue(wav.length > 8000);
            assertFalse(Arrays.equals(Arrays.copyOfRange(wav, 128, wav.length), new byte[wav.length - 128]));
            hashes.add(Arrays.hashCode(wav));
        }
        assertEquals(9, hashes.size());
    }

    @Test public void missingAndInvalid() throws Exception {
        Path file = temp.getRoot().toPath().resolve("bad.wav");
        assertThrows(Exception.class, () -> ThrallAudioManager.read(ReminderSound.CUSTOM, file.toString()));
        Files.writeString(file, "not audio");
        assertThrows(Exception.class, () -> ThrallAudioManager.read(ReminderSound.CUSTOM, file.toString()));
    }

    @Test public void reReadChangedFile() throws Exception {
        Path file = temp.getRoot().toPath().resolve("user.wav");
        for (String name : new String[]{"five_seconds", "prayer_low"}) {
            try (java.io.InputStream in = getClass().getResourceAsStream("/" + name + ".wav")) {
                Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
            }
            assertArrayEquals(ThrallAudioManager.read(ReminderSound.valueOf(name.toUpperCase(Locale.ROOT)), ""),
                ThrallAudioManager.read(ReminderSound.CUSTOM, file.toString()));
        }
    }

    @Test public void routesPlaybackThroughRuneLite() throws Exception {
        BlockingQueue<byte[]> recordings = new LinkedBlockingQueue<>();
        BlockingQueue<Float> gains = new LinkedBlockingQueue<>();
        AudioPlayer player = new AudioPlayer() {
            @Override public void play(InputStream stream, float gain) throws IOException {
                gains.add(gain);
                recordings.add(stream.readAllBytes());
            }
        };
        BetterThrallReminderConfig config = new BetterThrallReminderConfig() {
            @Override public int warningVolume() { return 50; }
            @Override public int expirationVolume() { return 100; }
            @Override public int prayerVolume() { return 25; }
            @Override public ReminderSound prayerSound() { return ReminderSound.CUSTOM; }
        };
        Path dir = temp.getRoot().toPath();
        ThrallAudioManager audio = new ThrallAudioManager(dir.resolve("paths"), config, msg -> {}, player);
        try {
            byte[] custom = ThrallAudioManager.read(ReminderSound.CHECK_THRALL, "");
            audio.save(Alert.PRAYER, Files.write(dir.resolve("prayer.wav"), custom).toString());
            audio.play(Alert.WARNING, true);
            assertArrayEquals(ThrallAudioManager.read(config.warningSound(), ""), recordings.poll(3, TimeUnit.SECONDS));
            assertEquals(-6.02f, gains.remove(), 0.01f);
            audio.play(Alert.EXPIRATION, false);
            audio.play(Alert.PRAYER, false);
            assertArrayEquals(ThrallAudioManager.read(config.expirationSound(), ""), recordings.poll(3, TimeUnit.SECONDS));
            assertArrayEquals(custom, recordings.poll(3, TimeUnit.SECONDS));
            assertEquals(0f, gains.remove(), 0f);
            assertEquals(-12.04f, gains.remove(), 0.01f);
        } finally {
            audio.close();
        }
    }

    @Test public void rejectsTruncatedAudio() throws Exception {
        byte[] wav = ThrallAudioManager.read(ReminderSound.PRAYER_LOW, "");
        Path file = temp.getRoot().toPath().resolve("incomplete.wav");
        Files.write(file, Arrays.copyOf(wav, wav.length - 4));
        assertThrows(IOException.class, () -> ThrallAudioManager.read(ReminderSound.CUSTOM, file.toString()));
    }
}
