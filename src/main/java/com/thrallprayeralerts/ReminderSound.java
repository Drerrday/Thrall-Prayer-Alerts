package com.thrallprayeralerts;

public enum ReminderSound {
    FIVE_SECONDS("5 Seconds"),
    FIVE_SECONDS_2("5 Seconds 2"),
    FIVE_SECONDS_3("5 Seconds 3"),
    WHISPER_5_SECONDS("Whisper 5 Seconds"),
    CHECK_THRALL("Check Thrall"),
    THRALL_CHECK_2("Thrall Check 2"),
    FORGET_LIL_BUDDY("Forget Lil Buddy"),
    MINIONS_ARE_DYING("Minions Are Dying"),
    PRAYER_LOW("Prayer Low"),
    LOW_PRAYER_URGENT("Low Prayer (Urgent)"),
    PRAYERS("Prayers"),
    SLAVE_CLOCK_OUT("Slave Clock Out"),
    SUMMON_A_THRALL("Summon a Thrall"),
    SUMMON_A_THRALL_2("Summon a Thrall 2"),
    UNDEAD_SERVANT_AWAITS("Undead Servant Awaits"),
    WOAH_HP("Woah HP"),
    CUSTOM("Custom Sound");

    private final String label;
    ReminderSound(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
