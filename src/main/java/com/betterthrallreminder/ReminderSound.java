package com.betterthrallreminder;

public enum ReminderSound {
    FIVE_SECONDS("5 Seconds"),
    FIVE_SECONDS_2("5 Seconds 2"),
    CHECK_THRALL("Check Thrall"),
    FORGET_LIL_BUDDY("Forget Lil Buddy"),
    MINIONS_ARE_DYING("Minions Are Dying"),
    PRAYER_LOW("Prayer Low"),
    SLAVE_CLOCK_OUT("Slave Clock Out"),
    SUMMON_A_THRALL("Summon a Thrall"),
    UNDEAD_SERVANT_AWAITS("Undead Servant Awaits"),
    CUSTOM("Custom Sound");

    private final String label;
    ReminderSound(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
