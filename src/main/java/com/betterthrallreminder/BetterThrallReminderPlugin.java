package com.betterthrallreminder;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.RuneLite;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@PluginDescriptor(name="Better Thrall Reminder", description="Hear thrall warnings, expiration alerts and low Prayer reminders")
public class BetterThrallReminderPlugin extends Plugin {
    @Inject private AudioPlayer audioPlayer;
    @Inject private Client client;
    @Inject private BetterThrallReminderConfig config;
    @Inject private ClientToolbar toolbar;
    @Inject private OverlayManager overlays;
    private final PrayerTracker prayer = new PrayerTracker();
    private final ThrallTracker tracker = new ThrallTracker();
    private final ThrallTimerOverlay overlay = new ThrallTimerOverlay();
    private NavigationButton button;
    private ThrallAudioManager audio;
    private String pending;
    private boolean loading;

    @Provides
    BetterThrallReminderConfig provideConfig(ConfigManager manager) {
        return manager.getConfig(BetterThrallReminderConfig.class);
    }

    @Override protected void startUp() {
        SoundPanel panel = new SoundPanel();
        audio = new ThrallAudioManager(RuneLite.RUNELITE_DIR.toPath()
            .resolve("better-thrall-reminder/local.properties"), config, panel::status, audioPlayer);
        panel.bind(audio);
        button = NavigationButton.builder().tooltip("Better Thrall Reminder")
            .icon(SoundPanel.icon()).panel(panel).priority(7).build();
        toolbar.addNavigation(button);
        overlays.add(overlay);
    }

    @Override protected synchronized void shutDown() {
        clear();
        audio.close();
        toolbar.removeNavigation(button);
        overlays.remove(overlay);
    }

    private void clear() {
        tracker.reset();
        prayer.reset();
        pending = null;
        loading = false;
        overlay.line = null;
        audio.stop();
    }

    @Subscribe public synchronized void onConfigChanged(ConfigChanged e) {
        if ("betterthrallreminder".equals(e.getGroup()) && "enabled".equals(e.getKey())) clear();
    }

    @Subscribe public synchronized void onGameStateChanged(GameStateChanged e) {
        if (e.getGameState() == GameState.LOADING) {
            loading = true;
            overlay.line = null;
        } else if (e.getGameState() != GameState.LOGGED_IN) clear();
    }

    @Subscribe public synchronized void onChatMessage(ChatMessage e) {
        if (!config.enabled() || (e.getType() != ChatMessageType.GAMEMESSAGE
            && e.getType() != ChatMessageType.SPAM)) return;
        String name = ThrallTracker.parse(Text.removeTags(e.getMessage()));
        if (name != null) pending = name;
    }

    @Subscribe public synchronized void onGameTick(GameTick e) {
        if (!config.enabled() || client.getGameState() != GameState.LOGGED_IN) return;
        int points = client.getBoostedSkillLevel(Skill.PRAYER);
        if (prayer.update(points, config.prayerThreshold(), config.lowPrayer())) {
            audio.play(Alert.PRAYER, false);
            if (config.chat()) client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
                "Low Prayer: " + points + " points remaining.", null);
        }
        boolean active = client.getVarbitValue(VarbitID.ARCEUUS_RESURRECTION_ACTIVE) != 0;
        boolean cooling = client.getVarbitValue(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN) == 1;
        int tick = client.getTickCount();
        int lifetime = ThrallTracker.duration(client.getBoostedSkillLevel(Skill.MAGIC),
            client.getVarbitValue(VarbitID.CA_TIER_STATUS_MASTER) == 2);
        Alert alert = tracker.sample(tick, active, cooling, loading, pending, lifetime,
            config.seconds(), config.warning(), config.expiration());
        pending = null;
        loading = false;
        int left = tracker.remaining(tick);
        overlay.update(config.timer() ? tracker.name : null, left, config.seconds());
        if (alert != null) {
            audio.play(alert, false);
            if (config.chat()) client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
                alert == Alert.WARNING ? "Thrall expires in about " + (left * 3 + 4) / 5 + "s."
                    : "Your thrall has expired.", null);
        }
    }
}
