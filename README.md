# <img src="icon.png" width="48" height="48" alt=""> Thrall & Prayer Alerts

Hear when your thrall is about to expire, when it leaves, and when your Prayer runs low. This RuneLite plugin tracks your own Ghost, Skeleton and Zombie thralls at all three tiers. Low Prayer works even when you have no thrall.

## Choose your alerts

Open the gear beside **Thrall & Prayer Alerts** in RuneLite. Each alert has its own switch, sound and volume. Thrall and Prayer alerts start enabled at 80% volume. High damage starts enabled at 100% volume.

| Alert | When it plays | Default recording |
| --- | --- | --- |
| Warning | 5 seconds before expiration, adjustable from 1 to 15 seconds | 5 Seconds |
| Expiration | When the game clears your active thrall | Summon a Thrall |
| Low Prayer | When Prayer drops to 10 points or below, adjustable from 5 to 15 | Prayer Low |
| High damage | A single direct hit of at least 30 HP on your player | Woah HP |

## High Damage Alerts

Open **High Damage Alerts** to set a threshold of 1 HP or more. Two hits of 20 never count as 40. Healing, poison, venom and blocked hits are ignored. The cooldown starts at 0 ms. Set it to 1000 to allow one alert per second. Up to eight damage clips can overlap. Extra requests are dropped during overload.

Choose **Custom Sound** to import a WAV through RuneLite. If the saved copy is missing or unreadable, the bundled sound plays. To replace the bundled sound when building from source, replace `src/main/resources/woah_hp.wav` with a permitted PCM WAV and rebuild.

For a quiet setup, turn on **Chat notifications** and set the volume of any alert to zero. Enable **Show thrall timer** for a countdown you can move with Alt-drag. It turns yellow during the warning window and red for the last two ticks. The timer disappears 10 seconds after the countdown reaches zero or the thrall leaves, whichever happens first. Summoning again immediately replaces the previous timer. Both visual options start off.

## Pick a recording

Keep the plugin enabled and turn on **Preview sound** in any alert section to hear its recording. While preview is on, selecting another built-in sound plays it immediately. Switch preview off and back on to replay. You can preview an alert even when its own alert switch is off.

All four alert sections share the same 16 recordings. Each saves its own selection, volume and custom WAV.

- **Countdowns** — 5 Seconds, 5 Seconds 2, 5 Seconds 3 and Whisper 5 Seconds
- **Thrall reminders** — Check Thrall, Thrall Check 2, Forget Lil Buddy, Minions Are Dying, Slave Clock Out, Summon a Thrall, Summon a Thrall 2 and Undead Servant Awaits
- **Prayer reminders** — Prayer Low, Low Prayer (Urgent) and Prayers
- **Damage alerts** — Woah HP

Changing the lead time leaves the spoken words unchanged. For a longer warning, try **Check Thrall**.

### Use a custom WAV

1. Select **Custom Sound** in the alert’s sound dropdown and choose a WAV in RuneLite’s file picker.
2. With **Custom Sound** selected, turn **Preview sound** on (off and back on if needed) to reopen the WAV controls.
3. Choose **Preview**, **Replace WAV** or **Clear copy**. Clearing leaves the original file intact. Without a saved WAV, thrall and Prayer alerts set to Custom Sound stay silent. High damage uses its default instead.

Use a local PCM WAV up to 15 seconds and 8 MB. For best compatibility, choose 16-bit mono or stereo at 44.1 kHz. Convert MP3 files to WAV first. If a preview is silent, check the alert volume and system audio output.

RuneLite handles audio playback. Short clips work best because a recording that has started can finish after another alert starts or the plugin is disabled. Volume adjustment depends on your audio device supporting gain control. Setting volume to zero always silences the alert.

RuneLite stores one validated copy per alert under `plugin-data/thrall-prayer-alerts` in its data folder. Profiles on the same device share these copies. Import again if you edit the original or upgrade from the earlier version that stored absolute paths. The plugin makes no network requests.

## How timing works

- **Thralls** last one game tick per boosted Magic level at summon, doubled after you claim the Master Combat Achievement reward. Recasting starts a fresh countdown. Nearby players’ summons do not trigger alerts.
- **Warnings** play once per summon. Five seconds falls between ticks, so the plugin warns at nine ticks remaining (about 5.4 seconds). If you enable the plugin mid-summon, it can detect the end but skips the warning when the start time is unknown.
- **Expiration** follows the local active flag. Losing sight of a thrall does not trigger a sound. If the flag clears during a loading transition, the plugin skips that ambiguous alert.
- **Low Prayer** plays once per downward crossing, even if a drain skips over the threshold. Restore above the threshold to rearm it. Logging in already low stays quiet.

## Run from source

Install JDK 21, extract or clone the project, and open a terminal in the folder containing `build.gradle`. The Gradle wrapper downloads dependencies on first use.

**Windows PowerShell**

```powershell
.\gradlew.bat clean build
.\gradlew.bat run
```

**macOS and Linux**

```sh
chmod +x gradlew
./gradlew clean build
./gradlew run
```

The run task opens a RuneLite development client. Keep the terminal open while playing. See [RuneLite’s Jagex account instructions](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) for sign-in help.

For testing, see the [in-game checklist](TESTING.md) and the local Gradle report at `build/reports/tests/test/index.html`.

## Credits and licensing

[Drerrday](https://github.com/Drerrday) created all 16 bundled recordings. The [audio terms](THIRD_PARTY_NOTICES) cover their use with Thrall & Prayer Alerts. The plugin code uses the [BSD 2-Clause License](LICENSE).
