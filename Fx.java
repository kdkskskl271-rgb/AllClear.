package com.allclear;

/** Every effect the story can request. Each one has its own client toggle. */
public enum Fx {
    SHAKE("Camera shake"), BSOD("Fake blue screen"), CMD("Fake terminal"), ERRORS("Error windows"),
    NOTEPAD("Self-typing notepad"), PAINT("Fake paint"), SPIN("Erratic camera"), CHAT("Strange chat"),
    AUDIO("Recordings and alarms"), SCAN("Fake system scan"), DISTORT("Visual distortion"), JUMPSCARE("Jumpscares");

    public final String label;

    Fx(String label) { this.label = label; }
}
