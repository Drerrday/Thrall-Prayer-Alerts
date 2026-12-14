package com.thrallprayeralerts;

public enum DamageSound {
    DEFAULT("Default Sound"), CUSTOM("Custom Sound");

    private final String label;
    DamageSound(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
