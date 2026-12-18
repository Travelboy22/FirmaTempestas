package dev.travelboy.firmatempestas.gametest;

import dev.travelboy.firmatempestas.FirmaTempestas;
import dev.travelboy.firmatempestas.weather.Prevailing;
import dev.travelboy.firmatempestas.weather.TfcClimate;
import dev.travelboy.firmatempestas.weather.WeatherField;
import dev.travelboy.firmatempestas.weather.WeatherRegime;
import dev.travelboy.firmatempestas.weather.WeatherSample;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Dev-only tests (not in the mod jar), run with {@code gradlew runGameTestServer}. They check the weather field's
 * climate calibration, that weather is local and moves, the wind bands, and the formulas shared with TFC.
 */
@GameTestHolder(FirmaTempestas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WeatherGameTests {
    private static final String T = "floor";
    private static final float SCALE = 20000f;
    private static final int HOUR = WeatherField.TICKS_PER_HOUR;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    /** Share of hours with rain or snow over many places and two years, for one rainfall. */
    private static float measuredFraction(WeatherField field, float rainfall, float temperature) {
        int wet = 0, total = 0;
        for (int p = 0; p < 40; p++) {
            double x = p * 7919.0 - 150000, z = (p * 104729L % 30000) - 15000;
            for (long t = 0; t < 2L * 12 * 8 * 24 * HOUR; t += 7 * HOUR) {
                if (field.sample(SCALE, x, z, t, rainfall, temperature).precipitating()) {
                    wet++;
                }
                total++;
            }
        }
        return wet / (float) total;
    }

    /** Dry places rain rarely, wet places often, close to the target share of time. */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rainFollowsClimate(GameTestHelper h) {
        WeatherField field = WeatherField.of(987654321L);
        float previous = -1f;
        for (float rainfall : new float[]{20f, 100f, 250f, 400f, 500f}) {
            float target = WeatherField.rainFraction(rainfall);
            // A cool climate (no showers) and a warm one (showers in the afternoon)
            for (float temperature : new float[]{5f, 24f}) {
                float got = measuredFraction(field, rainfall, temperature);
                check(h, Math.abs(got - target) < 0.35f * target + 0.01f,
                    "rainfall " + rainfall + " temp " + temperature + ": raining " + got + " of the time, target " + target);
            }
            float cool = measuredFraction(field, rainfall, 5f);
            check(h, cool > previous, "wetter climates should rain more: " + rainfall + " gave " + cool + " after " + previous);
            previous = cool;
        }
        check(h, WeatherField.rainFraction(20f) < 0.03f, "deserts should rain under 3% of the time");
        h.succeed();
    }

    /** At one moment some places are wet and others dry (not world-wide), and the weather at a place changes over time. */
    @GameTest(template = T)
    public static void weatherIsLocalAndMoves(GameTestHelper h) {
        WeatherField field = WeatherField.of(42L);
        long t = 500 * HOUR;
        int wet = 0, dry = 0;
        for (int x = -20000; x <= 20000; x += 500) {
            for (int z = -5000; z <= 5000; z += 500) {
                if (field.sample(SCALE, x, z, t, 300f, 12f).precipitating()) wet++; else dry++;
            }
        }
        check(h, wet > 0 && dry > 0, "one moment should have both wet and dry places: wet " + wet + " dry " + dry);

        int changes = 0;
        boolean last = field.sample(SCALE, 1000, 2000, 0, 300f, 12f).precipitating();
        for (long time = HOUR; time < 30L * 24 * HOUR; time += HOUR) {
            boolean now = field.sample(SCALE, 1000, 2000, time, 300f, 12f).precipitating();
            if (now != last) changes++;
            last = now;
        }
        check(h, changes >= 4, "a wet place should see rain come and go over a month: " + changes + " changes");
        // Same inputs, same weather (server, clients and radar agree)
        WeatherSample a = WeatherField.of(42L).sample(SCALE, 1234, -567, 98765, 250f, 15f);
        WeatherSample c = WeatherField.of(42L).sample(SCALE, 1234, -567, 98765, 250f, 15f);
        check(h, a.equals(c), "the same seed should give the same weather");
        h.succeed();
    }

    /** Even the wettest, hottest place has showers over a limited share of land on a summer afternoon, and fewer thunderstorms. */
    @GameTest(template = T)
    public static void stormsStayLimited(GameTestHelper h) {
        WeatherField field = WeatherField.of(31337L);
        int shower = 0, thunder = 0, total = 0;
        for (int day = 0; day < 40; day++) {
            long t = day * 24L * HOUR + 16L * HOUR;
            for (int x = 0; x < 20000; x += 400) {
                for (int z = 0; z < 4000; z += 400) {
                    WeatherSample s = field.sample(SCALE, x, z, t, 500f, 27f);
                    if (s.shower()) shower++;
                    if (s.thunder()) thunder++;
                    total++;
                }
            }
        }
        float showerShare = shower / (float) total, thunderShare = thunder / (float) total;
        check(h, showerShare < 0.2f, "afternoon showers cover " + showerShare);
        check(h, thunderShare > 0.005f && thunderShare < 0.08f, "afternoon thunderstorms cover " + thunderShare);
        h.succeed();
    }

    /** Rain bands drift with the wind: easterly in the tropics, westerly in the middle latitudes. */
    @GameTest(template = T)
    public static void prevailingWindBands(GameTestHelper h) {
        // Equator at z = 10000, pole at z = -10000 for scale 20000
        check(h, Prevailing.latitude(SCALE, 10000) < 1f, "z 10000 should be the equator: " + Prevailing.latitude(SCALE, 10000));
        check(h, Prevailing.latitude(SCALE, -10000) > 89f, "z -10000 should be the pole: " + Prevailing.latitude(SCALE, -10000));
        check(h, Math.abs(Prevailing.latitude(SCALE, 0) - 45f) < 1f, "z 0 should be 45 degrees: " + Prevailing.latitude(SCALE, 0));
        check(h, Prevailing.eastward(SCALE, 8000) < 0f, "trade winds near the equator blow west");
        check(h, Prevailing.eastward(SCALE, 0) > 0f, "middle latitudes have westerlies");
        check(h, Prevailing.eastward(SCALE, -9500) < 0f, "polar easterlies");
        // The other hemisphere mirrors it
        check(h, Math.abs(Prevailing.latitude(SCALE, 20000) - 45f) < 1f, "z 20000 should be 45 degrees south");
        check(h, Prevailing.eastward(SCALE, 20000) > 0f, "southern westerlies");
        // No seam in the drift where "toward the equator" flips (equator at 10000, pole at -10000)
        for (int z : new int[]{10000, -10000, 30000}) {
            check(h, Math.abs(Prevailing.southward(SCALE, z - 1) - Prevailing.southward(SCALE, z + 1)) < 0.5f,
                "drift jumps at z " + z + ": " + Prevailing.southward(SCALE, z - 1) + " vs " + Prevailing.southward(SCALE, z + 1));
        }
        h.succeed();
    }

    /** The formulas the maps use equal TFC's own climate model. */
    @GameTest(template = T)
    public static void formulasMatchTfc(GameTestHelper h) {
        OverworldClimateModel model = new OverworldClimateModel(0L, SCALE) {};
        int days = 8;
        for (long t = 0; t < 12L * days * 24000; t += 9137) {
            for (int z = -30000; z <= 30000; z += 2741) {
                float average = 12f;
                float tfc = model.getAverageMonthlyTemperature(z, 63, average, TfcClimate.monthFactor(t, days), false);
                float ours = TfcClimate.seaLevelTemperature(average, z, SCALE, t, days);
                check(h, Math.abs(tfc - ours) < 1e-3f, "sea-level temperature at z " + z + " t " + t + ": " + ours + " vs TFC " + tfc);
            }
        }
        h.succeed();
    }

    /** Weather regions read sensibly from the climate. */
    @GameTest(template = T)
    public static void regimes(GameTestHelper h) {
        check(h, WeatherRegime.classify(30f, 0f, 25f, 0, 5000, SCALE) == WeatherRegime.DESERT, "hot and dry is desert");
        check(h, WeatherRegime.classify(300f, 0f, -25f, 0, -9000, SCALE) == WeatherRegime.FROZEN, "polar cold is frozen");
        check(h, WeatherRegime.classify(450f, 0f, 14f, 0, 3000, SCALE) == WeatherRegime.WET, "very wet mild place is wet all year");
        check(h, WeatherRegime.classify(250f, 0f, 26f, 0, 9000, SCALE) == WeatherRegime.STORM_BELT, "hot wet tropics are the storm belt");
        check(h, WeatherRegime.classify(250f, 0f, 0f, 0, -4000, SCALE) == WeatherRegime.SNOWY_WINTERS, "cold winters are snowy");
        // Seasonal rain: TFC's positive variance is wet in July, which is summer in the north (z below 10000 here)
        check(h, WeatherRegime.classify(250f, 0.6f, 15f, 0, 0, SCALE) == WeatherRegime.SUMMER_RAINS, "north, wet July: summer rains");
        check(h, WeatherRegime.classify(250f, -0.6f, 15f, 0, 0, SCALE) == WeatherRegime.DRY_SUMMERS, "north, wet January: dry summers");
        // Near the equator (z 10000) a seasonal place has wet and dry seasons, the same on both sides
        check(h, WeatherRegime.classify(250f, 0.6f, 26f, 0, 9900, SCALE) == WeatherRegime.WET_DRY_SEASONS, "tropics north");
        check(h, WeatherRegime.classify(250f, 0.6f, 26f, 0, 10100, SCALE) == WeatherRegime.WET_DRY_SEASONS, "tropics south");
        h.succeed();
    }
}
