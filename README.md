# <img src="icon.png" width="48" height="48" alt=""> Better Thrall Reminder

Hear when your thrall is about to expire, when it leaves, and when your Prayer runs low. This RuneLite plugin tracks your own Ghost, Skeleton and Zombie thralls at all three tiers. Low Prayer works even when you have no thrall.

## Choose your alerts

Open the gear beside **Better Thrall Reminder** in RuneLite. Each alert has its own switch, sound and volume. All three start enabled at 80% volume.

| Alert | When it plays | Default recording |
| --- | --- | --- |
| Warning | 5 seconds before expiration, adjustable from 1 to 15 seconds | 5 Seconds |
| Expiration | When the game clears your active thrall | Summon a Thrall |
| Low Prayer | When Prayer drops to 10 points or below, adjustable from 5 to 15 | Prayer Low |

For a quiet setup, turn on **Chat notifications** and set the volume of any alert to zero. Enable **Show thrall timer** for a countdown you can move with Alt-drag. It turns yellow during the warning window and red for the last two ticks. Both visual options start off.

## Pick a recording

Click the mint ghost in the RuneLite sidebar to test each sound. You can preview an alert even when its switch is off.

All nine recordings are available for every alert.

- **Countdowns** — 5 Seconds and 5 Seconds 2
- **Thrall reminders** — Check Thrall, Forget Lil Buddy, Minions Are Dying, Slave Clock Out, Summon a Thrall and Undead Servant Awaits
- **Prayer reminder** — Prayer Low

Changing the lead time leaves the spoken words unchanged. For a longer warning, try **Check Thrall**.

### Use a custom WAV

1. In the sidebar, find the alert you want and click **Browse** or paste an absolute file path.
2. Click **Save**, then select **Custom Sound** in that alert’s settings.
3. Return to the sidebar and click the matching **Test** button. To clear a saved path, save an empty field.

Use a local PCM WAV up to 15 seconds and 8 MB. For best compatibility, choose 16-bit mono or stereo at 44.1 kHz. Convert MP3 files to WAV first. If a preview is silent, check the sidebar status, alert volume and system audio output.

RuneLite handles audio playback. Short clips work best because a recording that has started can finish after another alert starts or the plugin is disabled. Volume adjustment depends on your audio device supporting gain control. Setting volume to zero always silences the alert.

The plugin stores file paths in `better-thrall-reminder/local.properties` inside the RuneLite directory. Profiles on the same device share these paths. The plugin makes no network requests.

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

[Drerrday](https://github.com/Drerrday) created all nine bundled recordings. The [audio terms](AUDIO-LICENSE.md) cover their use with Better Thrall Reminder. The plugin code uses the [BSD 2-Clause License](LICENSE).
