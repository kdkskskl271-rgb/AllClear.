package com.allclear;

import java.util.ArrayList;
import java.util.List;

/**
 * The script. The player runs an emergency broadcast station. Something called the Announcer
 * learned the "all clear" signal and wants the operator to confirm it.
 */
public final class Story {
    public enum Act { FX, SAY, SOUND, WATCH, STALK, HUNT, NIGHT, STORM, DARK, FINALE }

    public record Step(int second, Act act, Fx fx, String text) {}

    public record Chapter(String title, int length, List<Step> steps) {}

    public static final List<Chapter> CHAPTERS = new ArrayList<>();

    private static Step fx(int s, Fx fx, String text) { return new Step(s, Act.FX, fx, text); }
    private static Step say(int s, String text) { return new Step(s, Act.SAY, null, text); }
    private static Step sound(int s, String name) { return new Step(s, Act.SOUND, null, name); }
    private static Step act(int s, Act a) { return new Step(s, a, null, ""); }

    private static void chapter(String title, int length, Step... steps) {
        CHAPTERS.add(new Chapter(title, length, List.of(steps)));
    }

    static {
        chapter("Test Transmission", 90,
                say(5, "[STATION 9] Operator, your terminal is ready. Press your computer key (default J)."),
                fx(20, Fx.AUDIO, "rec_test"), sound(45, "clicks"), say(60, "<unknown> did you hear the all clear?"));
        chapter("The Second Operator", 100,
                say(8, "[STATION 9] You are the only operator on shift."), sound(20, "breath"),
                fx(35, Fx.CHAT, "<Operator2> i can see your screen"), act(55, Act.WATCH),
                fx(80, Fx.DISTORT, ""), fx(85, Fx.CHAT, "Operator2 left the game"));
        chapter("New Folder", 100,
                fx(10, Fx.ERRORS, "Folder DO_NOT_CLEAR was created by nobody"), act(25, Act.NIGHT),
                act(35, Act.WATCH), fx(60, Fx.NOTEPAD, "i made you a folder\nplease look inside\nthen tell them it is safe"),
                sound(85, "growl"));
        chapter("Listening Post", 110,
                fx(8, Fx.AUDIO, "rec_operator"), fx(30, Fx.SHAKE, ""), sound(31, "boom"), act(45, Act.WATCH),
                fx(70, Fx.CMD, "trace signal"), sound(90, "clicks"), act(95, Act.STALK));
        chapter("System Check", 110,
                fx(8, Fx.SCAN, ""), fx(40, Fx.CHAT, "<unknown> the scan missed me. look again."),
                act(55, Act.STALK), fx(85, Fx.SPIN, ""), sound(86, "growl"));
        chapter("Camera 4", 120,
                say(8, "[STATION 9] Motion on Camera 4. Check the Media Player."), sound(30, "breath"),
                act(45, Act.STALK), fx(75, Fx.DISTORT, ""), fx(90, Fx.JUMPSCARE, ""), say(96, "<unknown> camera 4 is your room"));
        chapter("Self Portrait", 120,
                fx(8, Fx.PAINT, ""), act(35, Act.DARK), act(40, Act.STALK), fx(70, Fx.ERRORS, "portrait.png is looking at you"),
                fx(95, Fx.SPIN, ""), act(100, Act.HUNT));
        chapter("Do Not Acknowledge", 120,
                fx(8, Fx.NOTEPAD, "RULES\n1. if it says all clear, it is not\n2. do not answer in its voice\n3. do not turn around twice"),
                act(30, Act.STORM), fx(50, Fx.AUDIO, "rec_mimic"), act(70, Act.HUNT), fx(100, Fx.CHAT, "<you> all clear"));
        chapter("It Uses Your Voice", 120,
                fx(8, Fx.CHAT, "<you> i did not type that"), fx(20, Fx.CMD, "whoami"), act(45, Act.HUNT),
                fx(70, Fx.SHAKE, ""), sound(71, "alarm"), fx(90, Fx.AUDIO, "rec_count"), act(105, Act.STALK));
        chapter("Blue Screen", 120,
                sound(10, "clicks"), fx(20, Fx.BSOD, ""), act(32, Act.HUNT), fx(60, Fx.ERRORS, "IT IS INSIDE THE STATION"),
                fx(80, Fx.SPIN, ""), act(90, Act.HUNT), fx(110, Fx.JUMPSCARE, ""));
        chapter("Siren Failure", 130,
                sound(5, "siren"), act(8, Act.DARK), sound(20, "alarm"), act(25, Act.HUNT), fx(50, Fx.SCAN, ""),
                fx(75, Fx.DISTORT, ""), act(80, Act.HUNT), fx(100, Fx.BSOD, ""), act(115, Act.HUNT));
        chapter("All Clear", 60,
                say(3, "[STATION 9] The Announcer is at the microphone. Open your computer."),
                sound(5, "siren"), act(10, Act.FINALE), fx(30, Fx.CHAT, "<unknown> say it. say all clear."));
    }

    private Story() {}
}
