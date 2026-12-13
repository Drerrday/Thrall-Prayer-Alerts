# Better Thrall Reminder

Hear **5 Seconds** before your thrall ends and **Summon a Thrall** when the game clears your active thrall. Each starts at 80% volume. The overlay and chat messages start off.

## Run locally

1. Extract the ZIP. Install a 64-bit JDK 21 and set JAVA_HOME to that JDK. Open a terminal in the folder containing build.gradle. Gradle downloads dependencies on first use.
2. On macOS or Linux run `chmod +x gradlew`, then `./gradlew clean build` and `./gradlew run`. On Windows use `.\gradlew.bat clean build` and `.\gradlew.bat run` in PowerShell.
3. The run task opens a separate RuneLite development client with the plugin loaded. For Jagex accounts follow [RuneLite's account guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts). Keep launcher credentials private.
4. Search **Better Thrall Reminder** in Plugins, enable it and open the gear. The bundled JAR is a build artifact. Normal RuneLite installations use the Plugin Hub after approval. This project has not been published.

The included Gradle 8.14.3 wrapper targets Java 11 bytecode and uses RuneLite 1.13.10. If the game requires a newer client, change the rl version in build.gradle to the current release and rebuild. Test results appear in build/reports/tests/test/index.html.

## Low Prayer

The Low Prayer section is enabled by default, even without a thrall. Choose 5–15 Prayer points (default 10), volume (default 80%) and a sound (default Prayer Low). For a custom sound, browse to a WAV in the sidebar under **Low Prayer WAV**, click **Save**, choose **Custom Sound** in the Low Prayer settings and click **Test Low Prayer Sound** in the sidebar.

Once per game tick the plugin samples current Prayer. It alerts once when points drop from above your threshold to that value or below, including a drain that skips over it. Restore above the threshold to rearm. Logging in already low does not trigger an alert. Prayer and thrall sounds can play together.

## Configure the alerts

- Use **Warning** to choose 1–15 seconds, volume and sound. **Expiration** has its own switch, volume and sound. All three menus offer 5 Seconds, 5 Seconds 2, Check Thrall, Forget Lil Buddy, Minions Are Dying, Prayer Low, Slave Clock Out, Summon a Thrall, Undead Servant Awaits and Custom Sound. Changing the warning time does not change the recording. Choose a time-neutral clip such as Check Thrall for other lead times.
- Click the mint ghost in the sidebar. Use **Browse** or paste an absolute path in the relevant field, click its **Save**, then select **Custom Sound** in the matching gear section. Save an empty field to clear a path. Invalid saves preserve the previous setting. Test buttons use saved choices and current volume even if that alert is disabled.
- Use local uncompressed PCM WAV, preferably 16-bit 44.1 kHz, mono or stereo, 8–96 kHz, up to 15 seconds and 8 MB. Convert MP3 to WAV first. Paths stay in better-thrall-reminder/local.properties inside the RuneLite directory and are shared across profiles on this device. The plugin makes no network requests. Use local disks only.
- Audio uses Java Sound and system output. A newer Prayer sound supersedes the previous Prayer sound. Thrall clips also supersede one another. A missing device or bad file skips playback and displays a sidebar status. Check volume, permissions and file format if silent. Replacing a WAV takes effect on the next play.
- Optional chat follows each enabled event. Set volume to zero for text alone. Alt-drag the timer to move it. Yellow marks the warning window and red the final two ticks.

## How timing works

The [RuneLite timers source](https://github.com/runelite/runelite/blob/master/runelite-client/src/main/java/net/runelite/client/plugins/timersandbuffs/TimersAndBuffsPlugin.java) uses the player's resurrection message, boosted Magic at summon and CA_TIER_STATUS_MASTER equal to 2 for double duration. This plugin follows that formula and reads [RuneLite varbits](https://github.com/runelite/runelite/blob/master/runelite-api/src/main/java/net/runelite/api/gameval/VarbitID.java) at GameTick. It never assigns ownership by NPC proximity, animation or visibility.

Each boosted Magic level gives one tick, doubled with the claimed Master reward. For example, level 99 gives 99 or 198 ticks. The warning uses ceil(seconds / 0.6), so five seconds becomes nine ticks (5.4 s). Eight ticks would leave only 4.8 s. Changing settings affects the next tick without repeating an emitted warning. Stalls can delay audio. The estimate reaching zero displays Ending while ARCEUUS_RESURRECTION_ACTIVE remains set. A clear flag confirms the end, including an early end, without identifying its cause.

A local success message supplies the tier and family. If unavailable, a rising active flag or restart of ARCEUUS_RESURRECTION_COOLDOWN supplies timing with a generic Thrall label. On startup during a summon the display reads Thrall / Active and only expiration is available. Recasts reset the countdown. NPC disappearance alone has no effect. An active summon survives loading if the flag remains set. A change across loading is ambiguous, so an expiration during that gap can be missed. Logout, hopping, connection loss and disabling clear tracking.

## Manual verification

With no thrall, set the threshold to 10 and drain Prayer from 11 to 10. Check for one Prayer Low and silence at 9. Restore above 10 and repeat using a custom WAV. Check simultaneous thrall and Prayer alerts and independent mute controls.

1. Preview each built-in on all three buttons. Save different WAVs and verify selection, mute, missing files, replacement and long-clip cancellation.
2. Enable timer and chat. Cast each tier of Ghost, Skeleton and Zombie. Compare the initial timer with boosted Magic and the built-in timer. Verify one warning near 5.4 seconds and one expiration at flag clear. Check claimed Master rewards where available.
3. Repeat with each switch combination and identical sounds. Change volume, lead time and sound mid-summon. Recast after cooldown and check for a fresh timer without a stale expiration.
4. Attempt a failed cast and observe another player's summon. Neither should start tracking. Enable mid-summon, hop, log out and disable during playback.
5. In ToA and ToB, cross rooms while active. Check for false alerts on loading, continued tracking with stable state, and a single alert on an early clear in stable gameplay. Compare several cycles under load. Live raid testing and physical speaker output remain unverified.

## Plugin Hub submission

Review the [current Hub guide](https://github.com/runelite/plugin-hub) and existing plugins for overlap. Confirm the author credit and BSD license, test against current RuneLite, and publish the source including wrapper, resources and runelite-plugin.properties to a public Git repository. Exclude build output, private configuration and credentials. The standard Hub build replaces local Gradle scripts. In a fork of plugin-hub add plugins/better-thrall-reminder with repository= followed by the HTTPS Git clone URL and commit= followed on its own line by the full 40-character commit hash. Open a pull request describing the local WAV reads, settings file, alerts and manual test results. Review and acceptance belong to Hub maintainers.

## Audio credits

The nine WAV recordings come from the supplied PluginAudioFiles.zip. Only filenames changed. Summon a Thrall uses SummonATrall.WAV. The code license does not grant rights to these recordings. Confirm redistribution permission before publishing.
