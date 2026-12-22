package com.allclear;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;

public final class Config {
    public static final ForgeConfigSpec CLIENT_SPEC, COMMON_SPEC;
    public static final Map<Fx, ForgeConfigSpec.BooleanValue> TOGGLES = new EnumMap<>(Fx.class);
    public static final ForgeConfigSpec.BooleanValue WARNED, DISABLED, SOUND_ON;
    public static final ForgeConfigSpec.DoubleValue MASTER_VOLUME, SCARE_VOLUME;
    public static final ForgeConfigSpec.DoubleValue PACE;
    public static final ForgeConfigSpec.BooleanValue CHANGE_WORLD;

    static {
        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        WARNED = c.define("warningAccepted", false);
        DISABLED = c.comment("Set by the emergency key").define("emergencyShutdown", false);
        SOUND_ON = c.define("soundEffects", true);
        MASTER_VOLUME = c.defineInRange("effectVolume", 0.8, 0.0, 1.0);
        SCARE_VOLUME = c.defineInRange("jumpscareVolume", 0.8, 0.0, 1.0);
        for (Fx fx : Fx.values()) TOGGLES.put(fx, c.define("effect_" + fx.name().toLowerCase(java.util.Locale.ROOT), true));
        CLIENT_SPEC = c.build();

        ForgeConfigSpec.Builder s = new ForgeConfigSpec.Builder();
        PACE = s.comment("Story delay multiplier. Lower is faster.").defineInRange("storyPace", 1.0, 0.25, 4.0);
        CHANGE_WORLD = s.comment("Allow the story to change time of day and weather").define("changeWorld", true);
        COMMON_SPEC = s.build();
    }

    private Config() {}
}
