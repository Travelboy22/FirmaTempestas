package dev.travelboy.firmatempestas;

import dev.travelboy.firmatempestas.compat.genviewer.GenViewerClient;
import dev.travelboy.firmatempestas.compat.genviewer.GenViewerCompat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Firma Tempestas: local weather for TerraFirmaCraft.
 * <p>
 * TFC rains everywhere at once and hides the rain where the climate is too dry. This mod gives every place its own
 * weather instead: rain bands, showers and thunderstorms that drift with the prevailing wind, as often as the local TFC
 * rainfall and season call for. Everything else rides on TFC's own weather code through mixins (see
 * {@link dev.travelboy.firmatempestas.weather.LocalWeather}). With TFC GenViewer installed it adds a "Weather Regions"
 * map and a "Weather Radar" with a day of history and three days of forecast.
 */
@Mod(FirmaTempestas.MOD_ID)
public final class FirmaTempestas {
    public static final String MOD_ID = "firmatempestas";
    public static final String GENVIEWER = "tfcgenviewer";

    public FirmaTempestas(IEventBus modBus, ModContainer container) {
        Config.register(container, modBus);
        if (ModList.get().isLoaded(GENVIEWER)) {
            GenViewerCompat.register(modBus);
            if (FMLEnvironment.dist == Dist.CLIENT) {
                GenViewerClient.register();
            }
        }
    }
}
