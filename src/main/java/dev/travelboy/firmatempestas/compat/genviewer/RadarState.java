package dev.travelboy.firmatempestas.compat.genviewer;

import net.minecraft.util.Mth;

/**
 * Which time the radar shows, in hours from now, and whether it is playing. Shared by the options (slider, play
 * button) and the overlay that draws the weather. Playing moves a quarter hour every few ticks and loops from one day
 * back to three days ahead.
 */
public final class RadarState {
    private static float hour;
    private static boolean playing;
    private static int tickCounter;

    private RadarState() {}

    public static float hour() {
        return hour;
    }

    public static boolean playing() {
        return playing;
    }

    static void setHour(int value) {
        hour = Mth.clamp(value, -RadarOptions.HOURS_BACK, RadarOptions.HOURS_AHEAD);
    }

    static void setPlaying(boolean value) {
        playing = value;
        if (!value) {
            hour = Math.round(hour);
        }
    }

    public static void tick() {
        if (!playing) {
            return;
        }
        if (++tickCounter >= 3) {
            tickCounter = 0;
            hour += 0.25f;
            if (hour > RadarOptions.HOURS_AHEAD) {
                hour = -RadarOptions.HOURS_BACK;
            }
        }
    }

    /** Stops playing when the map closes, so the next opening starts still. */
    public static void stop() {
        setPlaying(false);
    }
}
