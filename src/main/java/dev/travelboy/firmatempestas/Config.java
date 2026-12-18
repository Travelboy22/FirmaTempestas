package dev.travelboy.firmatempestas;

import dev.travelboy.firmatempestas.weather.WeatherSettings;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Config files. The weather settings are a server config: per world, and sent to every client on joining, so all
 * players and the GenViewer radar see the same weather. The look of the sky is a client config.
 */
public final class Config {
    private static final ModConfigSpec SERVER_SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED, THUNDERSTORMS, FOG, PREVAILING_WIND;
    private static final ModConfigSpec.DoubleValue RAIN_AMOUNT, SHOWERS, SPEED, SIZE;

    private static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.BooleanValue CLOUD_COVER;
    public static final ModConfigSpec.DoubleValue OVERCAST_SKY;
    public static final ModConfigSpec.BooleanValue RAIN_RENDER_FIX;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("weather");
        ENABLED = b.comment("Local weather. When false, TFC's own world-wide rain is used (and the radar shows nothing). Default true.")
            .define("enabled", true);
        RAIN_AMOUNT = b.comment("Multiplies how often it rains or snows, everywhere. 1.0 follows TFC's rainfall as is. Range 0.1 to 3.0, default 1.0.")
            .defineInRange("rainAmount", 1.0, 0.1, 3.0);
        SHOWERS = b.comment("Multiplies the share of rain that comes as short afternoon showers and thunderstorms in warm climates. 0 gives only large rain bands. Range 0.0 to 2.0, default 1.0.")
            .defineInRange("showers", 1.0, 0.0, 2.0);
        THUNDERSTORMS = b.comment("Thunderstorms with lightning can form. When false, storms are heavy rain only and lightning never strikes from them. Default true.")
            .define("thunderstorms", true);
        SPEED = b.comment("Multiplies how fast weather systems drift across the world. Range 0.25 to 4.0, default 1.0.")
            .defineInRange("speed", 1.0, 0.25, 4.0);
        SIZE = b.comment("Multiplies the size of rain bands and shower cells. Range 0.5 to 2.0, default 1.0.")
            .defineInRange("size", 1.0, 0.5, 2.0);
        FOG = b.comment("Local morning fog and haze in heavy rain. When false, TFC's own fog is used. Default true.")
            .define("fog", true);
        PREVAILING_WIND = b.comment("Wind over land blows from the climate band's prevailing direction (trade winds, westerlies). When false, TFC's own wind direction is kept. Default true.")
            .define("prevailingWind", true);
        b.pop();
        SERVER_SPEC = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        c.push("sky");
        CLOUD_COVER = c.comment("Clouds fade out under clear skies and fill in as cloud cover grows. Default true.")
            .define("cloudCover", true);
        OVERCAST_SKY = c.comment("How grey and dim an overcast sky gets, as a share of a downpour's darkening. 0 turns it off. Range 0.0 to 1.0, default 0.55.")
            .defineInRange("overcastSky", 0.55, 0.0, 1.0);
        c.pop();
        c.push("rendering");
        RAIN_RENDER_FIX = c.comment("Before each of TFC's rain and snow draws, reset the blend function and texture filtering other renderers may leave behind (shows as translucent blue rectangles in the rain). Default true.")
            .define("rainRenderFix", true);
        c.pop();
        CLIENT_SPEC = c.build();
    }

    private Config() {}

    public static void register(ModContainer container, IEventBus modBus) {
        container.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        modBus.addListener(ModConfigEvent.Loading.class, e -> reload(e.getConfig()));
        modBus.addListener(ModConfigEvent.Reloading.class, e -> reload(e.getConfig()));
        modBus.addListener(ModConfigEvent.Unloading.class, e -> {
            if (e.getConfig().getSpec() == SERVER_SPEC) {
                WeatherSettings.set(WeatherSettings.DEFAULT);
            }
        });
    }

    private static void reload(ModConfig config) {
        if (config.getSpec() == SERVER_SPEC) {
            WeatherSettings.set(new WeatherSettings(ENABLED.get(), RAIN_AMOUNT.get(), SHOWERS.get(), THUNDERSTORMS.get(),
                SPEED.get(), SIZE.get(), FOG.get(), PREVAILING_WIND.get()));
        }
    }
}
