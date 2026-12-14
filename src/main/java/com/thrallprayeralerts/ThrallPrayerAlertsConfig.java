package com.thrallprayeralerts;

import net.runelite.client.config.*;

@ConfigGroup("betterthrallreminder")
public interface ThrallPrayerAlertsConfig extends Config {
    @ConfigSection(name="General", description="General settings", position=0)
    String General = "general";
    @ConfigItem(keyName="enabled", name="Enable plugin", description="Track and notify", section=General, position=0)
    default boolean enabled() { return true; }

    @ConfigItem(keyName="timer", name="Show thrall timer", description="Display remaining time", section=General, position=1)
    default boolean timer() { return false; }

    @ConfigItem(keyName="chat", name="Chat notifications", description="Print enabled alerts in chat", section=General, position=2)
    default boolean chat() { return false; }

    @ConfigSection(name="Warning", description="Warning settings", position=1)
    String Warning = "warning";
    @ConfigItem(keyName="warning", name="Enable warning", description="Notify on warning", section=Warning, position=0)
    default boolean warning() { return true; }

    @Range(min=1, max=15)
    @ConfigItem(keyName="seconds", name="Warning time", description="Seconds before expiration", section=Warning, position=1)
    default int seconds() { return 5; }

    @ConfigItem(keyName="warningSound", name="Warning sound", description="Choose Custom Sound to import or manage a local WAV", section=Warning, position=2)
    default ReminderSound warningSound() { return ReminderSound.FIVE_SECONDS; }

    @Range(min=0, max=100)
    @ConfigItem(keyName="warningVolume", name="Warning volume", description="Volume in percent", section=Warning, position=3)
    default int warningVolume() { return 80; }

    @ConfigItem(keyName="warningPreview", name="Preview sound",
        description="Turn on to listen now and when changing sounds. For Custom Sound, open WAV controls.",
        section=Warning, position=4)
    default boolean warningPreview() { return false; }

    @ConfigSection(name="Expiration", description="Expiration settings", position=2)
    String Expiration = "expiration";
    @ConfigItem(keyName="expiration", name="Enable expiration", description="Notify on expiration", section=Expiration, position=0)
    default boolean expiration() { return true; }

    @ConfigItem(keyName="expirationSound", name="Expiration sound", description="Choose Custom Sound to import or manage a local WAV", section=Expiration, position=1)
    default ReminderSound expirationSound() { return ReminderSound.SUMMON_A_THRALL; }

    @Range(min=0, max=100)
    @ConfigItem(keyName="expirationVolume", name="Expiration volume", description="Volume in percent", section=Expiration, position=2)
    default int expirationVolume() { return 80; }

    @ConfigItem(keyName="expirationPreview", name="Preview sound",
        description="Turn on to listen now and when changing sounds. For Custom Sound, open WAV controls.",
        section=Expiration, position=3)
    default boolean expirationPreview() { return false; }

    @ConfigSection(name="Low Prayer", description="Prayer point reminders", position=3)
    String PRAYER = "prayerSection";

    @ConfigItem(keyName="lowPrayer", name="Enable low Prayer", description="Alert once when Prayer drops to or below the threshold", section=PRAYER, position=0)
    default boolean lowPrayer() { return true; }

    @Range(min=5, max=15)
    @ConfigItem(keyName="prayerThreshold", name="Prayer threshold", description="Remaining Prayer points (5–15)", section=PRAYER, position=1)
    default int prayerThreshold() { return 10; }

    @ConfigItem(keyName="prayerSound", name="Prayer sound", description="Choose Custom Sound to import or manage a local WAV", section=PRAYER, position=2)
    default ReminderSound prayerSound() { return ReminderSound.PRAYER_LOW; }

    @Range(min=0, max=100)
    @ConfigItem(keyName="prayerVolume", name="Prayer volume", description="Volume in percent", section=PRAYER, position=3)
    default int prayerVolume() { return 80; }

    @ConfigItem(keyName="prayerPreview", name="Preview sound",
        description="Turn on to listen now and when changing sounds. For Custom Sound, open WAV controls.",
        section=PRAYER, position=4)
    default boolean prayerPreview() { return false; }

    @ConfigSection(name="High Damage Alerts", description="Single hits on your player", position=4)
    String DAMAGE = "damage";

    @ConfigItem(keyName="damageEnabled", name="Enable high damage alert", description="Play a sound on qualifying hits", section=DAMAGE, position=0)
    default boolean damageEnabled() { return true; }

    @Range(min=1)
    @ConfigItem(keyName="damageThreshold", name="Damage threshold", description="Minimum HP lost in one hit", section=DAMAGE, position=1)
    default int damageThreshold() { return 30; }

    @ConfigItem(keyName="damageSound", name="High damage sound", description="Select Custom Sound to import a WAV. Default contains profanity.", section=DAMAGE, position=2)
    default DamageSound damageSound() { return DamageSound.DEFAULT; }

    @Range(min=0, max=100)
    @ConfigItem(keyName="damageVolume", name="Alert volume", description="Volume in percent", section=DAMAGE, position=3)
    default int damageVolume() { return 100; }

    @ConfigItem(keyName="damagePreview", name="Preview sound", description="Listen to the recording or manage a custom WAV", section=DAMAGE, position=4)
    default boolean damagePreview() { return false; }

    @Range(min=0)
    @ConfigItem(keyName="damageCooldown", name="Alert cooldown (ms)", description="Minimum milliseconds between alerts. Zero allows consecutive hits.", section=DAMAGE, position=5)
    default int damageCooldown() { return 0; }
}
