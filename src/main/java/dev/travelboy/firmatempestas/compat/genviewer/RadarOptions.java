package dev.travelboy.firmatempestas.compat.genviewer;

import io.github.notenoughmail.tfcgenviewer.api.visualizer.IVisualizerType;

/** The radar's time (hours from now) and whether it plays. Both act at once on the shown map, no Apply needed. */
public final class RadarOptions implements IVisualizerType.Options<RadarOptions> {
    public static final int HOURS_BACK = 24, HOURS_AHEAD = 72;

    int hour;
    boolean play;

    RadarOptions(int hour, boolean play) {
        this.hour = hour;
        this.play = play;
    }

    @Override
    public RadarOptions copy() {
        return new RadarOptions(hour, play);
    }
}
