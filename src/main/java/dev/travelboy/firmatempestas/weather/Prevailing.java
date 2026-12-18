package dev.travelboy.firmatempestas.weather;

import net.minecraft.util.Mth;

/**
 * Prevailing winds by climate band, like Earth's: easterly trade winds near the equator, westerlies in the middle
 * latitudes and easterlies again near the poles. In TFC the equator (hottest band) is at z = scale / 2 and the pole
 * (coldest band) at z = -scale / 2, repeating every 2 * scale blocks; +x is east.
 * <p>
 * Speeds are in blocks per in-game hour: how fast weather systems drift.
 */
public final class Prevailing {
    private static final float[] LATITUDE = {0, 15, 28, 35, 48, 60, 68, 90};
    private static final float[] EASTWARD = {-45, -55, -15, 45, 85, 30, -25, -20};

    private Prevailing() {}

    /** 0 at the equator to 90 at the pole. */
    public static float latitude(float temperatureScale, double z) {
        if (temperatureScale <= 0) {
            return 45f;
        }
        double period = 2.0 * temperatureScale;
        double p = (z - temperatureScale / 2.0) % period;
        if (p < 0) {
            p += period;
        }
        double distance = p <= temperatureScale ? p : period - p;
        return (float) (90.0 * distance / temperatureScale);
    }

    public static float eastward(float temperatureScale, double z) {
        float lat = latitude(temperatureScale, z);
        for (int i = 1; i < LATITUDE.length; i++) {
            if (lat <= LATITUDE[i]) {
                float t = (lat - LATITUDE[i - 1]) / (LATITUDE[i] - LATITUDE[i - 1]);
                return Mth.lerp(t, EASTWARD[i - 1], EASTWARD[i]);
            }
        }
        return EASTWARD[EASTWARD.length - 1];
    }

    /** A small drift toward the equator in the trade winds and toward the pole in the westerlies. */
    public static float southward(float temperatureScale, double z) {
        if (temperatureScale <= 0) {
            return 0f;
        }
        // Which way is the equator from here: +z if the nearest equator line is further south
        double period = 2.0 * temperatureScale;
        double p = (z - temperatureScale / 2.0) % period;
        if (p < 0) {
            p += period;
        }
        float towardEquator = p <= temperatureScale ? -1f : 1f;
        float u = eastward(temperatureScale, z);
        // Fades to nothing at the equator and the poles, where "toward the equator" flips, so the drift has no seam
        float lat = latitude(temperatureScale, z);
        float fade = Mth.clamp(lat / 12f, 0f, 1f) * Mth.clamp((90f - lat) / 12f, 0f, 1f);
        return fade * towardEquator * (u < 0 ? 0.25f * -u : -0.2f * u);
    }
}
