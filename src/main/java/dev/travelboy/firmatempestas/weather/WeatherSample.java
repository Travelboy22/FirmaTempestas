package dev.travelboy.firmatempestas.weather;

/**
 * The weather at one spot and time.
 *
 * @param cloud      cloud cover, 0 (clear) to 1 (overcast)
 * @param precip     rain or snow strength, 0 (none) to 1 (heaviest)
 * @param shower     the rain comes from a shower or thunderstorm cell rather than a large system
 * @param thunder    a thunderstorm: lightning can strike here
 */
public record WeatherSample(float cloud, float precip, boolean shower, boolean thunder) {
    public static final WeatherSample CLEAR = new WeatherSample(0f, 0f, false, false);

    public boolean precipitating() {
        return precip > 0f;
    }

    /** What to call it, given the temperature where it falls (snow at or below 0 degrees). */
    public Condition condition(float temperature) {
        if (precip <= 0f) {
            return cloud < 0.25f ? Condition.CLEAR : cloud < 0.7f ? Condition.PARTLY_CLOUDY : Condition.OVERCAST;
        }
        boolean snow = temperature <= 0f;
        if (thunder && !snow) {
            return Condition.THUNDERSTORM;
        }
        int level = precip < 0.33f ? 0 : precip < 0.7f ? 1 : 2;
        if (snow) {
            return level == 0 ? Condition.LIGHT_SNOW : level == 1 ? Condition.SNOW : Condition.HEAVY_SNOW;
        }
        if (shower) {
            return level == 2 ? Condition.HEAVY_SHOWERS : Condition.SHOWERS;
        }
        return level == 0 ? Condition.LIGHT_RAIN : level == 1 ? Condition.RAIN : Condition.HEAVY_RAIN;
    }

    public enum Condition {
        CLEAR, PARTLY_CLOUDY, OVERCAST, LIGHT_RAIN, RAIN, HEAVY_RAIN, SHOWERS, HEAVY_SHOWERS, THUNDERSTORM, LIGHT_SNOW, SNOW, HEAVY_SNOW;

        public String key() {
            return "firmatempestas.condition." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
