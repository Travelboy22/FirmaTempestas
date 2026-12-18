package dev.travelboy.firmatempestas.compat.genviewer;

import net.minecraft.util.Mth;

/**
 * Which time the radar shows, in hours from now, and whether it is playing. Shared by the options (slider, play
 * button) and the overlay that draws the weather. Playing starts at the slider's time, moves a quarter hour every few
 * ticks and loops from one day back to three days ahead; stopping goes back to the slider's time, so the slider and the
 * map's label always agree when not playing.
 */
public final class RadarState {
    private static float hour;
    /** Where the Time slider is. */
    private static int sliderHour;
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
        sliderHour = Mth.clamp(value, -RadarOptions.HOURS_BACK, RadarOptions.HOURS_AHEAD);
        hour = sliderHour;
    }

    static int sliderHour() {
        return sliderHour;
    }

    static void setPlaying(boolean value) {
        playing = value;
        hour = sliderHour;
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
