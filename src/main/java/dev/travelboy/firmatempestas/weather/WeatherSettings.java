package dev.travelboy.firmatempestas.weather;

/**
 * The tunable parts of the weather, from the server config (which NeoForge sends to every client, so the server, the
 * clients and the radar all use the same numbers). Defaults apply until the config loads, and on the world-creation
 * preview, which has no server.
 *
 * @param enabled       local weather on; off gives TFC's own world-wide rain back
 * @param rainAmount    multiplies how often it rains or snows everywhere
 * @param showers       multiplies the share of rain that falls as afternoon showers and thunderstorms
 * @param thunderstorms storms with lightning can form
 * @param speed         multiplies how fast weather systems drift
 * @param size          multiplies the size of weather systems and showers
 * @param fog           local fog on; off gives TFC's own fog back
 * @param prevailingWind wind over land blows from the climate band's prevailing direction
 */
public record WeatherSettings(boolean enabled, double rainAmount, double showers, boolean thunderstorms, double speed, double size,
                              boolean fog, boolean prevailingWind) {
    public static final WeatherSettings DEFAULT = new WeatherSettings(true, 1.0, 1.0, true, 1.0, 1.0, true, true);

    private static volatile WeatherSettings current = DEFAULT;

    public static WeatherSettings get() {
        return current;
    }

    public static void set(WeatherSettings settings) {
        current = settings;
    }
}
