package dev.travelboy.firmatempestas.compat.genviewer;

import dev.travelboy.firmatempestas.FirmaTempestas;
import io.github.notenoughmail.tfcgenviewer.api.GenViewerAPI;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.IVisualizerType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The GenViewer map layers, loaded only when TFC GenViewer is installed: "Weather Regions" and "Weather Radar", each in
 * Grid Scale and Chunk Scale. Registered on both sides, since GenViewer's server checks the layers it knows.
 */
public final class GenViewerCompat {
    private static final DeferredRegister<IVisualizerType<?, ?, ?, ?>> VISUALIZERS = DeferredRegister.create(GenViewerAPI.VISUALIZER, FirmaTempestas.MOD_ID);

    static {
        VISUALIZERS.register("region/weather_regions", RegimeVisualizers.Region::new);
        VISUALIZERS.register("chunk/weather_regions", RegimeVisualizers.Chunk::new);
        VISUALIZERS.register("region/weather_radar", RadarVisualizers.Region::new);
        VISUALIZERS.register("chunk/weather_radar", RadarVisualizers.Chunk::new);
    }

    private GenViewerCompat() {}

    public static void register(IEventBus modBus) {
        VISUALIZERS.register(modBus);
    }
}
