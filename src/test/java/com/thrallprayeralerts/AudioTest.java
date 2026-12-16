package com.thrallprayeralerts;

import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Filepath;
import java.io.*;
import java.util.concurrent.*;
import net.runelite.client.audio.AudioPlayer;
import java.util.*;
import org.junit.*;

import static org.junit.Assert.*;

public class AudioTest {
    @PluginDescriptor(name="Audio test", internalName="thrall-prayer-alerts-test")
    public static class Fixture extends Plugin {
        Filepath temporaryFolder() throws IOException {
            Filepath base = getPluginDirectory();
            base.createDirectories();
            return base.createTempDir("test");
        }
    }

    private Filepath dir;

    @Before public void setup() throws IOException {
        dir = new Fixture().temporaryFolder();
    }

    @After public void cleanup() throws IOException {
        if (dir != null) dir.deleteRecursively();
    }

    @Test public void bundledAudio() throws Exception {
        Set<Integer> hashes = new HashSet<>();
        for (ReminderSound sound : ReminderSound.values()) {
            if (sound == ReminderSound.CUSTOM) continue;
            byte[] wav = ThrallAudioManager.read(sound, null);
            assertTrue(wav.length > 8000);
            assertFalse(Arrays.equals(Arrays.copyOfRange(wav, 128, wav.length), new byte[wav.length - 128]));
            hashes.add(Arrays.hashCode(wav));
        }
        assertEquals(16, hashes.size());
    }

    @Test public void missingAndInvalid() throws Exception {
        Filepath file = dir.joinSegment("bad.wav");
        assertThrows(Exception.class, () -> ThrallAudioManager.read(ReminderSound.CUSTOM, file));
        file.write("not audio");
        assertThrows(Exception.class, () -> ThrallAudioManager.read(ReminderSound.CUSTOM, file));
    }

    @Test public void reReadChangedFile() throws Exception {
        Filepath file = dir.joinSegment("user.wav");
        for (String name : new String[]{"five_seconds", "prayer_low"}) {
            try (java.io.InputStream in = getClass().getResourceAsStream("/" + name + ".wav")) {
                file.write(in.readAllBytes());
            }
            assertArrayEquals(ThrallAudioManager.read(ReminderSound.valueOf(name.toUpperCase(Locale.ROOT)), null),
                ThrallAudioManager.read(ReminderSound.CUSTOM, file));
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
        ThrallPrayerAlertsConfig config = new ThrallPrayerAlertsConfig() {
            @Override public int warningVolume() { return 50; }
            @Override public int expirationVolume() { return 100; }
            @Override public int prayerVolume() { return 25; }
            @Override public ReminderSound prayerSound() { return ReminderSound.CUSTOM; }
        };
        ThrallAudioManager audio = new ThrallAudioManager(() -> dir.joinSegment("storage"), config, msg -> {}, player);
        try {
            byte[] custom = ThrallAudioManager.read(ReminderSound.CHECK_THRALL, null);
            Filepath source = dir.joinSegment("source.wav");
            source.write(custom);
            audio.save(Alert.PRAYER, source, saved -> {});
            audio.play(Alert.WARNING, true);
            assertArrayEquals(ThrallAudioManager.read(config.warningSound(), null), recordings.poll(3, TimeUnit.SECONDS));
            assertEquals(-6.02f, gains.remove(), 0.01f);
            audio.play(Alert.EXPIRATION, false);
            audio.play(Alert.PRAYER, false);
            assertArrayEquals(ThrallAudioManager.read(config.expirationSound(), null), recordings.poll(3, TimeUnit.SECONDS));
            assertArrayEquals(custom, recordings.poll(3, TimeUnit.SECONDS));
            assertEquals(0f, gains.remove(), 0f);
            assertEquals(-12.04f, gains.remove(), 0.01f);
        } finally {
            audio.close();
        }
    }

    @Test public void rejectsTruncatedAudio() throws Exception {
        byte[] wav = ThrallAudioManager.read(ReminderSound.PRAYER_LOW, null);
        Filepath file = dir.joinSegment("incomplete.wav");
        file.write(Arrays.copyOf(wav, wav.length - 4));
        assertThrows(IOException.class, () -> ThrallAudioManager.read(ReminderSound.CUSTOM, file));
    }

    @Test public void importsAreIndependentAndPersistAcrossRestart() throws Exception {
        Filepath source = dir.joinSegment("selected.wav");
        Filepath storage = dir.joinSegment("storage");
        BlockingQueue<Boolean> results = new LinkedBlockingQueue<>();
        ThrallPrayerAlertsConfig config = new ThrallPrayerAlertsConfig() {};
        ThrallAudioManager audio = new ThrallAudioManager(() -> storage, config, msg -> {}, new AudioPlayer());
        try {
            for (ReminderSound sound : new ReminderSound[]{ReminderSound.FIVE_SECONDS, ReminderSound.CHECK_THRALL}) {
                byte[] bytes = ThrallAudioManager.read(sound, null);
                source.write(bytes);
                audio.save(Alert.WARNING, source, results::add);
                assertEquals(Boolean.TRUE, results.poll(3, TimeUnit.SECONDS));
                assertArrayEquals(bytes, ThrallAudioManager.read(ReminderSound.CUSTOM, storage.joinSegment("warning.wav")));
            }
            source.write("invalid");
            audio.save(Alert.WARNING, source, results::add);
            audio.checkSaved(Alert.WARNING, results::add);
            assertEquals(Boolean.TRUE, results.poll(3, TimeUnit.SECONDS));
            assertArrayEquals(ThrallAudioManager.read(ReminderSound.CHECK_THRALL, null),
                ThrallAudioManager.read(ReminderSound.CUSTOM, storage.joinSegment("warning.wav")));
        } finally {
            audio.close();
        }
        ThrallAudioManager restarted = new ThrallAudioManager(() -> storage, config, msg -> {}, new AudioPlayer());
        try {
            restarted.checkSaved(Alert.WARNING, results::add);
            restarted.checkSaved(Alert.PRAYER, results::add);
            assertEquals(Boolean.TRUE, results.poll(3, TimeUnit.SECONDS));
            assertEquals(Boolean.FALSE, results.poll(3, TimeUnit.SECONDS));
            restarted.save(Alert.WARNING, null, results::add);
            assertEquals(Boolean.FALSE, results.poll(3, TimeUnit.SECONDS));
            assertFalse(storage.joinSegment("warning.wav").exists());
            assertTrue(source.isFile());
        } finally {
            restarted.close();
        }
    }

    @Test public void damageAudioFollowsLiveSelectionAndFallsBack() throws Exception {
        class Settings implements ThrallPrayerAlertsConfig {
            ReminderSound sound = new ThrallPrayerAlertsConfig() {}.damageSound();
            public ReminderSound damageSound() { return sound; }
            public int damageVolume() { return 50; }
        }
        Settings config = new Settings();
        BlockingQueue<byte[]> clips = new LinkedBlockingQueue<>();
        BlockingQueue<Float> gains = new LinkedBlockingQueue<>();
        AudioPlayer player = new AudioPlayer() {
            @Override public void play(InputStream in, float gain) throws IOException {
                gains.add(gain);
                clips.add(in.readAllBytes());
            }
        };
        byte[] bundled;
        try (InputStream in = getClass().getResourceAsStream("/woah_hp.wav")) {
            bundled = in.readAllBytes();
        }
        ThrallAudioManager audio = new ThrallAudioManager(() -> dir, config, msg -> {}, player);
        try {
            audio.play(Alert.DAMAGE, false);
            audio.play(Alert.DAMAGE, false);
            assertArrayEquals(bundled, clips.poll(3, TimeUnit.SECONDS));
            assertArrayEquals(bundled, clips.poll(3, TimeUnit.SECONDS));
            config.sound = ReminderSound.PRAYERS;
            audio.play(Alert.DAMAGE, true);
            assertArrayEquals(ThrallAudioManager.read(config.sound, null), clips.poll(3, TimeUnit.SECONDS));
            config.sound = ReminderSound.CUSTOM;
            audio.play(Alert.DAMAGE, false);
            assertArrayEquals(bundled, clips.poll(3, TimeUnit.SECONDS));
            Filepath file = dir.joinSegment("damage.wav");
            byte[] custom = ThrallAudioManager.read(ReminderSound.CHECK_THRALL, null);
            file.write(custom);
            audio.play(Alert.DAMAGE, false);
            assertArrayEquals(custom, clips.poll(3, TimeUnit.SECONDS));
            file.write("corrupt");
            audio.play(Alert.DAMAGE, false);
            assertArrayEquals(bundled, clips.poll(3, TimeUnit.SECONDS));
            for (int i = 0; i < 6; i++) assertEquals(-6.02f, gains.remove(), 0.01f);
        } finally {
            audio.close();
        }
    }

    @Test public void damageBurstIsBoundedAndPrayerStillPlays() throws Exception {
        BlockingQueue<byte[]> clips = new LinkedBlockingQueue<>();
        AudioPlayer player = new AudioPlayer() {
            @Override public void play(InputStream in, float gain) throws IOException {
                clips.add(in.readAllBytes());
            }
        };
        ThrallAudioManager audio = new ThrallAudioManager(() -> dir, new ThrallPrayerAlertsConfig() {}, msg -> {}, player);
        try {
            for (int i = 0; i < 100; i++) audio.play(Alert.DAMAGE, false);
            audio.play(Alert.PRAYER, false);
            byte[] prayer = ThrallAudioManager.read(ReminderSound.PRAYER_LOW, null);
            for (int i = 0; i < 8; i++) {
                byte[] clip = clips.poll(3, TimeUnit.SECONDS);
                assertNotNull(clip);
                assertFalse(Arrays.equals(prayer, clip));
            }
            assertArrayEquals(prayer, clips.poll(3, TimeUnit.SECONDS));
        } finally {
            audio.close();
        }
    }

    @Test public void sharedLibraryKeepsIndependentSelections() throws Exception {
        ThrallPrayerAlertsConfig config = new ThrallPrayerAlertsConfig() {
            public ReminderSound warningSound() { return ReminderSound.WHISPER_5_SECONDS; }
            public ReminderSound expirationSound() { return ReminderSound.SUMMON_A_THRALL_2; }
            public ReminderSound prayerSound() { return ReminderSound.LOW_PRAYER_URGENT; }
            public ReminderSound damageSound() { return ReminderSound.WOAH_HP; }
        };
        BlockingQueue<byte[]> clips = new LinkedBlockingQueue<>();
        AudioPlayer player = new AudioPlayer() {
            @Override public void play(InputStream in, float gain) throws IOException {
                clips.add(in.readAllBytes());
            }
        };
        ThrallAudioManager audio = new ThrallAudioManager(() -> dir, config, msg -> {}, player);
        try {
            Map<Alert, ReminderSound> sounds = Map.of(Alert.WARNING, config.warningSound(),
                Alert.EXPIRATION, config.expirationSound(), Alert.PRAYER, config.prayerSound(),
                Alert.DAMAGE, config.damageSound());
            for (Alert alert : Alert.values()) {
                for (boolean preview : new boolean[]{true, false}) {
                    audio.play(alert, preview);
                    assertArrayEquals(ThrallAudioManager.read(sounds.get(alert), null),
                        clips.poll(3, TimeUnit.SECONDS));
                }
            }
        } finally {
            audio.close();
        }
    }
}
