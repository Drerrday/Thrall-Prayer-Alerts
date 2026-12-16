package com.thrallprayeralerts;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@PluginDescriptor(internalName="thrall-prayer-alerts", name="Thrall & Prayer Alerts", description="Hear thrall warnings, expiration alerts, low Prayer reminders and high damage alerts")
public class ThrallPrayerAlertsPlugin extends Plugin {
    @Inject private AudioPlayer audioPlayer;
    @Inject private Client client;
    @Inject private ThrallPrayerAlertsConfig config;
    @Inject private OverlayManager overlays;
    private final DamageTracker damage = new DamageTracker();
    private final PrayerTracker prayer = new PrayerTracker();
    private final ThrallTracker tracker = new ThrallTracker();
    private final ThrallTimerOverlay overlay = new ThrallTimerOverlay();
    private SoundSettings settings;
    private ThrallAudioManager audio;
    private String pending;
    private boolean loading;

    @Provides
    ThrallPrayerAlertsConfig provideConfig(ConfigManager manager) {
        return manager.getConfig(ThrallPrayerAlertsConfig.class);
    }

    @Override protected void startUp() {
        settings = new SoundSettings(client.getCanvas(), config);
        audio = new ThrallAudioManager(this::getPluginDirectory, config, settings::error, audioPlayer);
        overlays.add(overlay);
    }

    @Override protected synchronized void shutDown() {
        clear();
        audio.close();
        settings.close();
        overlays.remove(overlay);
    }

    private void clear() {
        tracker.reset();
        prayer.reset();
        damage.reset();
        pending = null;
        loading = false;
        overlay.clear();
        audio.stop();
    }

    @Subscribe public synchronized void onConfigChanged(ConfigChanged e) {
        if (!"betterthrallreminder".equals(e.getGroup())) return;
        if ("enabled".equals(e.getKey())) clear();
        else if ("timer".equals(e.getKey())) overlay.clear();
        else if ("damageEnabled".equals(e.getKey())) {
            damage.reset();
            audio.cancelDamage();
        } else settings.changed(e, audio);
    }

    @Subscribe public synchronized void onGameStateChanged(GameStateChanged e) {
        if (e.getGameState() == GameState.LOADING) {
            loading = true;
            overlay.clear();
        } else if (e.getGameState() != GameState.LOGGED_IN) clear();
    }

    @Subscribe public synchronized void onChatMessage(ChatMessage e) {
        if (!config.enabled() || (e.getType() != ChatMessageType.GAMEMESSAGE
            && e.getType() != ChatMessageType.SPAM)) return;
        String name = ThrallTracker.parse(Text.removeTags(e.getMessage()));
        if (name != null) pending = name;
    }

    @Subscribe public synchronized void onHitsplatApplied(HitsplatApplied event) {
        boolean local = event.getActor() != null && event.getActor() == client.getLocalPlayer();
        Hitsplat hit = event.getHitsplat();
        if (damage.accept(local, hit.getHitsplatType(), hit.getAmount(), config, System.nanoTime())) {
            audio.play(Alert.DAMAGE, false);
        }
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
        if (config.timer()) overlay.update(tracker.name, left, config.seconds(), System.nanoTime());
        else overlay.clear();
        if (alert != null) {
            audio.play(alert, false);
            if (config.chat()) client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
                alert == Alert.WARNING ? "Thrall expires in about " + (left * 3 + 4) / 5 + "s."
                    : "Your thrall has expired.", null);
        }
    }
}
