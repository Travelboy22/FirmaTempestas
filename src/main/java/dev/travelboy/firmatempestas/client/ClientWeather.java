package dev.travelboy.firmatempestas.client;

import dev.travelboy.firmatempestas.weather.LocalWeather;
import dev.travelboy.firmatempestas.weather.WeatherSample;
import net.dries007.tfc.util.climate.Climate;
import net.dries007.tfc.util.climate.ClimateModel;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * The weather where the player stands, eased in and out a little each tick so skies change gradually as a system
 * moves over: cloud cover (greys and darkens the sky and clouds) and thunder (vanilla's storm darkening).
 * Rain itself is TFC's own client rain level, which already eases in and out at the player.
 */
public final class ClientWeather {
    private static float lastCloud, cloud, lastThunder, thunder;

    private ClientWeather() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            lastCloud = cloud = lastThunder = thunder = 0f;
            return;
        }
        ClimateModel model = Climate.get(mc.level);
        float cloudTarget = 0f, thunderTarget = 0f;
        boolean active = LocalWeather.applies(model);
        if (active) {
            WeatherSample here = LocalWeather.at(mc.level, mc.player.blockPosition());
            cloudTarget = here.cloud();
            thunderTarget = here.thunder() ? 1f : 0f;
        }
        lastCloud = cloud;
        lastThunder = thunder;
        cloud = approach(cloud, cloudTarget, 0.004f);
        thunder = approach(thunder, thunderTarget, 0.01f);
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
    }

    /** Cloud cover at the player, 0 to 1. */
    public static float cloud(float partialTick) {
        return Mth.lerp(partialTick, lastCloud, cloud);
    }

    /** How solid the clouds are drawn: faint under clear skies, full when overcast. */
    public static float cloudAlpha() {
        if (!dev.travelboy.firmatempestas.Config.CLOUD_COVER.get()) {
            return 1f;
        }
        float c = cloud(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        return 0.15f + 0.85f * c * c * (3f - 2f * c);
    }

    /** Thunderstorm overhead, 0 to 1. */
    public static float thunder(float partialTick) {
        return Mth.lerp(partialTick, lastThunder, thunder);
    }

    /** True when this world's weather is ours (TFC's overworld model). */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && LocalWeather.applies(Climate.get(mc.level));
    }
}
