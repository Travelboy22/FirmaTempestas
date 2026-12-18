package dev.travelboy.firmatempestas.compat.genviewer;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.IntStream;

import dev.travelboy.firmatempestas.weather.TfcClimate;
import dev.travelboy.firmatempestas.weather.WeatherField;
import dev.travelboy.firmatempestas.weather.WeatherSample;
import io.github.notenoughmail.tfcgenviewer.api.ColorTooltips;
import net.minecraft.util.Mth;

/**
 * The climate under every pixel of one drawn radar image, kept so the weather on top can be redrawn for any time
 * (slider, play) without GenViewer drawing the map again. Each pixel's weather is the same function the world uses.
 */
public final class RadarFrame {
    /** Frames waiting for their image to reach the preview pane, found by the image's tooltip table. */
    private static final Map<ColorTooltips, RadarFrame> WAITING = new WeakHashMap<>();

    public final int size;
    final long climateSeed;
    final float temperatureScale;
    final int[] blockX, blockZ;
    final float[] rainfall, variance, seaTemperature;

    RadarFrame(int size, long climateSeed, float temperatureScale) {
        this.size = size;
        this.climateSeed = climateSeed;
        this.temperatureScale = temperatureScale;
        int n = size * size;
        blockX = new int[n];
        blockZ = new int[n];
        rainfall = new float[n];
        variance = new float[n];
        seaTemperature = new float[n];
    }

    void set(int imageX, int imageY, int x, int z, float rain, float var, float temp) {
        if (imageX < 0 || imageY < 0 || imageX >= size || imageY >= size) {
            return;
        }
        int i = imageY * size + imageX;
        blockX[i] = x;
        blockZ[i] = z;
        rainfall[i] = rain;
        variance[i] = var;
        seaTemperature[i] = temp;
    }

    static void publish(ColorTooltips key, RadarFrame frame) {
        synchronized (WAITING) {
            WAITING.put(key, frame);
        }
    }

    /** The radar frame drawn with this tooltip table, or null when the image is another layer. */
    public static RadarFrame claim(ColorTooltips key) {
        synchronized (WAITING) {
            return WAITING.remove(key);
        }
    }

    public WeatherSample sample(int i, long calendarTicks, int daysInMonth) {
        float rain = TfcClimate.instantRainfall(rainfall[i], variance[i], calendarTicks, daysInMonth);
        float temp = seaTemperature(i, calendarTicks, daysInMonth);
        return WeatherField.of(climateSeed).sample(temperatureScale, blockX[i] + 0.5, blockZ[i] + 0.5, calendarTicks, rain, temp);
    }

    public float seaTemperature(int i, long calendarTicks, int daysInMonth) {
        return TfcClimate.seaLevelTemperature(seaTemperature[i], blockZ[i], temperatureScale, calendarTicks, daysInMonth);
    }

    /** The weather layer for a time, as ABGR pixels (transparent where it is clear). */
    public int[] render(long calendarTicks, int daysInMonth) {
        int[] out = new int[size * size];
        IntStream.range(0, size).parallel().forEach(y -> {
            for (int x = 0; x < size; x++) {
                int i = y * size + x;
                out[i] = color(sample(i, calendarTicks, daysInMonth), seaTemperature(i, calendarTicks, daysInMonth));
            }
        });
        return out;
    }

    // Radar colours, 0xRRGGBB
    static final int LIGHT_RAIN = 0x5CC85C, RAIN = 0xE6D23C, HEAVY_RAIN = 0xE05030, THUNDER = 0xB040C0;
    static final int LIGHT_SNOW = 0xB4DCF5, SNOW = 0x6A9CE6, HEAVY_SNOW = 0x3A58C8, CLOUD = 0xF0F0F0;

    static int color(WeatherSample sample, float temperature) {
        if (sample.precipitating()) {
            float p = sample.precip();
            int rgb;
            if (temperature <= 0f) {
                rgb = p < 0.5f ? mix(LIGHT_SNOW, SNOW, p / 0.5f) : mix(SNOW, HEAVY_SNOW, (p - 0.5f) / 0.5f);
            } else if (sample.thunder()) {
                rgb = THUNDER;
            } else {
                rgb = p < 0.5f ? mix(LIGHT_RAIN, RAIN, p / 0.5f) : mix(RAIN, HEAVY_RAIN, (p - 0.5f) / 0.5f);
            }
            return abgr(rgb, 0.55f + 0.3f * p);
        }
        if (sample.cloud() > 0.25f) {
            return abgr(CLOUD, 0.38f * Mth.clamp((sample.cloud() - 0.25f) / 0.75f, 0f, 1f));
        }
        return 0;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    private static int abgr(int rgb, float alpha) {
        int a = Mth.clamp((int) (alpha * 255), 0, 255);
        return a << 24 | (rgb & 255) << 16 | (rgb >> 8 & 255) << 8 | rgb >> 16 & 255;
    }
}
