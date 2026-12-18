package dev.travelboy.firmatempestas.weather;

import java.util.Locale;

import net.dries007.tfc.util.Helpers;

/**
 * The kind of weather a place gets over the year, from its TFC climate (yearly rainfall, the rain's seasonal swing and
 * the sea-level temperature range). This is what the "Weather Regions" map shows.
 */
public enum WeatherRegime {
    FROZEN(0xD8E6F0),
    DESERT(0xE3C27A),
    DRY(0xA89A6A),
    WET_DRY_SEASONS(0xC9C23A),
    SUMMER_RAINS(0x3FA84A),
    DRY_SUMMERS(0xD9853B),
    STORM_BELT(0x8C5FA8),
    SNOWY_WINTERS(0x7FA7C9),
    WET(0x2F7D6B),
    CHANGEABLE(0xB5CF8E);

    /** 0xRRGGBB */
    public final int rgb;

    WeatherRegime(int rgb) {
        this.rgb = rgb;
    }

    public String key() {
        return "firmatempestas.regime." + name().toLowerCase(Locale.ROOT);
    }

    /**
     * @param rainfall         yearly average rainfall, mm
     * @param variance         TFC's rain variance: positive is dry in January and wet in July
     * @param seaTemperature   yearly average sea-level temperature
     * @param x                block x, to make the edge of the tropics wander instead of following a straight line
     * @param z                block z, for the seasonal swing and the hemisphere
     * @param temperatureScale TFC's temperature scale
     */
    public static WeatherRegime classify(float rainfall, float variance, float seaTemperature, int x, int z, float temperatureScale) {
        float swing = temperatureScale == 0 ? 0 : Math.abs(Helpers.triangle(-18f, 0f, 1f / (4f * temperatureScale), z - temperatureScale / 2));
        float summerHigh = seaTemperature + swing;
        float winterLow = seaTemperature - swing;
        // Which half of the year is wet: July in the north, January in the south
        boolean north = net.dries007.tfc.client.overworld.SolarCalculator.getInNorthernHemisphere(z, temperatureScale);
        boolean wetSummer = north == (variance > 0);
        boolean seasonal = Math.abs(variance) >= 0.3f;

        if (summerHigh < 4f) {
            return FROZEN;
        }
        if (rainfall < 60f) {
            return DESERT;
        }
        if (rainfall < 140f) {
            return DRY;
        }
        // Near the equator there is no real summer or winter, just a wet season and a dry one (and no seam where the
        // hemispheres meet)
        float tropicsEdge = 15f + 4f * (float) Math.sin(x / 1300.0) + 2f * (float) Math.sin(x / 530.0 + 1.3);
        if (seasonal && Prevailing.latitude(temperatureScale, z) < tropicsEdge) {
            return WET_DRY_SEASONS;
        }
        if (seasonal && wetSummer) {
            return SUMMER_RAINS;
        }
        if (seasonal) {
            return DRY_SUMMERS;
        }
        if (summerHigh >= 24f && rainfall >= 220f) {
            return STORM_BELT;
        }
        if (winterLow <= -6f) {
            return SNOWY_WINTERS;
        }
        if (rainfall >= 330f) {
            return WET;
        }
        return CHANGEABLE;
    }
}
