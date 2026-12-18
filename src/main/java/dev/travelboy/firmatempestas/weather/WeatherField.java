package dev.travelboy.firmatempestas.weather;

import java.util.Arrays;
import java.util.Random;

import net.minecraft.util.Mth;

/**
 * The world's weather: a deterministic function of position, calendar time and the local TFC climate.
 * <p>
 * Two kinds of weather systems drift across the world with the prevailing wind:
 * <ul>
 *     <li>large systems (rain bands and fronts, about 1000 to 3000 blocks, lasting a day or more), and</li>
 *     <li>small cells (showers and thunderstorms, a few hundred blocks, a few hours, mostly on warm afternoons).</li>
 * </ul>
 * The noise value at a spot is turned into a rank (0 to 1) with a fixed table of the noise's own distribution, and the
 * local climate decides how high the rank has to be for clouds or rain. A place whose rainfall says "rain 5% of the time"
 * rains when its rank is in the top 5%. So dry places are mostly dry, wet places wetter, and TFC's wet and dry seasons
 * (its instant rainfall) carry straight through. Nothing is stored: the past and the future are the same function,
 * which is what the GenViewer radar shows.
 */
public final class WeatherField {
    /** In calendar ticks. */
    public static final int TICKS_PER_HOUR = 1000;

    // Large systems
    private static final double LARGE_SCALE = 1800, LARGE_HOURS = 36;
    private static final double MEDIUM_SCALE = 700, MEDIUM_HOURS = 14;
    // Showers and thunderstorms
    private static final double CELL_SCALE = 240, CELL_HOURS = 3;
    // Fog patches, slowly changing from day to day
    private static final double FOG_SCALE = 900, FOG_HOURS = 20;

    private static final float[] LARGE_TABLE;
    private static final float[] CELL_TABLE;

    static {
        // The distribution of each noise shape is the same for every seed, so one fixed table serves every world.
        Noise3 noise = new Noise3(0x5EED_7E3B_E57A5L);
        Random random = new Random(42);
        int n = 60_000;
        float[] large = new float[n], cell = new float[n];
        for (int i = 0; i < n; i++) {
            double x = random.nextDouble() * 400_000 - 200_000, z = random.nextDouble() * 400_000 - 200_000;
            double h = random.nextDouble() * 20_000;
            large[i] = (float) large(noise, x, z, h);
            cell[i] = (float) cell(noise, x, z, h);
        }
        LARGE_TABLE = quantiles(large);
        CELL_TABLE = quantiles(cell);
    }

    private static volatile WeatherField last;

    /** The field for a world: built from the climate seed TFC gives the world, shared by server and clients. */
    public static WeatherField of(long climateSeed) {
        WeatherField field = last;
        if (field == null || field.seed != climateSeed) {
            field = new WeatherField(climateSeed);
            last = field;
        }
        return field;
    }

    private final long seed;
    private final Noise3 noise;

    private WeatherField(long climateSeed) {
        this.seed = climateSeed;
        this.noise = new Noise3(climateSeed ^ 0x7E3B_E57A_5F1E_1D00L);
    }

    /**
     * The weather at a spot.
     *
     * @param temperatureScale TFC's temperature scale (distance from the equator to the pole), for the wind bands
     * @param rainfall         TFC's instant rainfall there (mm/year, includes the season)
     * @param seaTemperature   the sea-level temperature there at that time of year, without the day-to-day noise
     */
    public WeatherSample sample(float temperatureScale, double x, double z, long calendarTicks, float rainfall, float seaTemperature) {
        WeatherSettings settings = WeatherSettings.get();
        double hours = calendarTicks / (double) TICKS_PER_HOUR;
        float u = (float) (Prevailing.eastward(temperatureScale, z) * settings.speed());
        float v = (float) (Prevailing.southward(temperatureScale, z) * settings.speed());
        // Larger systems: sample the noise in a shrunk space (and they move at the same block speed)
        double size = settings.size();
        double ax = (x - u * hours) / size, az = (z - v * hours) / size;

        float total = Mth.clamp((float) (rainFraction(rainfall) * settings.rainAmount()), 0f, 0.8f);
        float warm = Mth.clamp((seaTemperature - 10f) / 15f, 0f, 1f);
        float convectiveShare = Mth.clamp((float) (0.45f * warm * settings.showers()), 0f, 0.9f);
        float largeFraction = total * (1f - convectiveShare);

        // Large systems
        float largeRank = rank(LARGE_TABLE, large(noise, ax, az, hours));
        float largePrecip = largeRank > 1f - largeFraction ? (largeRank - (1f - largeFraction)) / largeFraction : 0f;
        float cloudBand = Math.min(0.95f, 3f * largeFraction + 0.08f);
        float cloud = Mth.clamp((largeRank - (1f - cloudBand)) / Math.max(1e-4f, cloudBand - largeFraction), 0f, 1f);

        // Showers and thunderstorms, mostly in the afternoon
        float cellPrecip = 0f;
        if (convectiveShare > 0f) {
            float hourOfDay = (float) (hours % 24.0);
            float d = hourOfDay - 16f;
            float diurnal = (0.35f + 1.65f * (float) Math.exp(-(d * d) / (2f * 2.5f * 2.5f))) / 0.78f;
            float cellFraction = Mth.clamp(total * convectiveShare * diurnal, 0f, 0.5f);
            if (cellFraction > 0f) {
                float cellRank = rank(CELL_TABLE, cell(noise, ax, az, hours));
                if (cellRank > 1f - cellFraction) {
                    cellPrecip = 0.3f + 0.7f * (cellRank - (1f - cellFraction)) / cellFraction;
                }
                cloud = Math.max(cloud, 0.7f * Mth.clamp((cellRank - (1f - 2.5f * cellFraction)) / (1.5f * cellFraction), 0f, 1f));
            }
        }

        float precip = Math.max(largePrecip, cellPrecip);
        if (precip > 0f) {
            cloud = 1f;
        }
        boolean thunder = settings.thunderstorms()
            && ((cellPrecip > 0.55f && seaTemperature > 14f) || (largePrecip > 0.88f && seaTemperature > 18f));
        return new WeatherSample(cloud, precip, cellPrecip > largePrecip, thunder);
    }

    /** Fog patches from day to day: 0 to 1, higher where fog is more likely. Fog itself needs a humid climate and the morning. */
    public float fogPatch(double x, double z, long calendarTicks) {
        double hours = calendarTicks / (double) TICKS_PER_HOUR;
        return (float) Mth.clamp(0.5 + 0.9 * noise.noise(x / FOG_SCALE + 311.7, z / FOG_SCALE - 97.3, hours / FOG_HOURS + 55.1), 0, 1);
    }

    /** How far the wind turns from the prevailing direction, in radians (up to about 50 degrees), wandering over hours. */
    public float windWander(double x, double z, double hours) {
        return (float) (0.9 * noise.noise(x / 3000.0 - 1203.7, z / 3000.0 + 877.1, hours / 9.0 + 401.9));
    }

    /** The share of time it rains or snows for a given TFC rainfall (mm/year): about 4% at 50 mm, 17% at 250 mm, 31% at 500 mm. */
    public static float rainFraction(float rainfall) {
        float r = Mth.clamp(rainfall, 0f, 600f) / 500f;
        return Mth.clamp(0.012f + 0.30f * (float) Math.pow(r, 1.15), 0.012f, 0.36f);
    }

    private static double large(Noise3 noise, double x, double z, double hours) {
        return 0.65 * noise.noise(x / LARGE_SCALE, z / LARGE_SCALE, hours / LARGE_HOURS)
            + 0.35 * noise.noise(x / MEDIUM_SCALE + 71.3, z / MEDIUM_SCALE - 18.9, hours / MEDIUM_HOURS + 9.7);
    }

    private static double cell(Noise3 noise, double x, double z, double hours) {
        return noise.noise(x / CELL_SCALE - 503.1, z / CELL_SCALE + 211.4, hours / CELL_HOURS - 33.3);
    }

    private static float[] quantiles(float[] values) {
        Arrays.sort(values);
        int steps = 1024;
        float[] table = new float[steps + 1];
        for (int i = 0; i <= steps; i++) {
            table[i] = values[Math.min(values.length - 1, (int) ((long) i * (values.length - 1) / steps))];
        }
        return table;
    }

    /** Where a value falls in a distribution table, 0 to 1. */
    private static float rank(float[] table, double value) {
        float v = (float) value;
        if (v <= table[0]) {
            return 0f;
        }
        int last = table.length - 1;
        if (v >= table[last]) {
            return 1f;
        }
        int lo = 0, hi = last;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (table[mid] <= v) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        float span = table[hi] - table[lo];
        float t = span <= 0 ? 0 : (v - table[lo]) / span;
        return (lo + t) / last;
    }
}
