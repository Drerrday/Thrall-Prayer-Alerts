package com.betterthrallreminder;

import java.nio.file.*;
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
            byte[] pcm = ThrallAudioManager.read(sound, "").pcm;
            assertTrue(pcm.length > 8000);
            assertFalse(Arrays.equals(pcm, new byte[pcm.length]));
            hashes.add(Arrays.hashCode(pcm));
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
            assertArrayEquals(ThrallAudioManager.read(ReminderSound.valueOf(name.toUpperCase(Locale.ROOT)), "").pcm,
                ThrallAudioManager.read(ReminderSound.CUSTOM, file.toString()).pcm);
        }
    }
}
