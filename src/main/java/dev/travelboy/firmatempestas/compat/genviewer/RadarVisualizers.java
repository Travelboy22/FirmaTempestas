package dev.travelboy.firmatempestas.compat.genviewer;

import io.github.notenoughmail.tfcgenviewer.api.DrawParallelism;
import io.github.notenoughmail.tfcgenviewer.api.MutableImage;
import io.github.notenoughmail.tfcgenviewer.api.cache.ChunkDataProvider;
import io.github.notenoughmail.tfcgenviewer.api.cache.RegionPointCache;
import io.github.notenoughmail.tfcgenviewer.api.color.ColorDefinition;
import io.github.notenoughmail.tfcgenviewer.api.color.ColorKey;
import io.github.notenoughmail.tfcgenviewer.api.scale.ChunkScale;
import io.github.notenoughmail.tfcgenviewer.api.scale.GridScale;
import io.github.notenoughmail.tfcgenviewer.api.scale.ImageSize;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.IRegionVisualizerType;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.ITFCChunkVisualizerType;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.IVisualizerType;
import io.github.notenoughmail.tfcgenviewer.api.widget.OptionProvider;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.LinearCongruentialGenerator;

/**
 * "Weather Radar": a plain map (land shaded by how wet it is, sea dark blue) with the weather drawn over it for the
 * time chosen on the slider, from one day back to three days ahead. Play loops through that time smoothly. The weather
 * is drawn by {@link RadarOverlay} on the client, so moving the slider or playing never redraws the map itself.
 */
public final class RadarVisualizers {
    static final Component NAME = Component.translatable("firmatempestas.visualizer.weather_radar");
    static final Component DESCRIPTION = Component.translatable("firmatempestas.visualizer.weather_radar.description");
    static final int SORT = 62;

    static final ColorKey COLOR_KEY = ColorKey.of(key -> {
        entry(RadarFrame.CLOUD, "clouds").appendTo(key, false);
        entry(RadarFrame.LIGHT_RAIN, "light_rain").appendTo(key, false);
        entry(RadarFrame.RAIN, "rain").appendTo(key, false);
        entry(RadarFrame.HEAVY_RAIN, "heavy_rain").appendTo(key, false);
        entry(RadarFrame.THUNDER, "thunderstorm").appendTo(key, false);
        entry(RadarFrame.LIGHT_SNOW, "light_snow").appendTo(key, false);
        entry(RadarFrame.SNOW, "snow").appendTo(key, false);
        entry(RadarFrame.HEAVY_SNOW, "heavy_snow").appendTo(key, true);
    });

    private static ColorDefinition entry(int rgb, String id) {
        return ColorDefinition.of(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, Component.translatable("firmatempestas.radar.key." + id));
    }

    private RadarVisualizers() {}

    /** TFC's climate seed for a world seed, as {@code OverworldClimateModel} makes it. */
    static long climateSeed(long worldSeed) {
        return LinearCongruentialGenerator.next(worldSeed, 719283741234L);
    }

    static RadarOptions createOptions() {
        return new RadarOptions(Math.round(RadarState.hour()), RadarState.playing());
    }

    static void addOptions(OptionProvider provider, RadarOptions options) {
        provider.orderInt("firmatempestas.radar.option.time", options.hour, -RadarOptions.HOURS_BACK, RadarOptions.HOURS_AHEAD, value -> {
                options.hour = value;
                RadarState.setHour(value);
            })
            .withGenericDisplay(RadarTime::offset)
            .withConstantTooltip(Component.translatable("firmatempestas.radar.option.time.tooltip"))
            .finish();
        provider.orderBool("firmatempestas.radar.option.play", options.play, value -> {
                options.play = value;
                RadarState.setPlaying(value);
            })
            .withDisplay((title, value) -> Component.translatable(value ? "firmatempestas.radar.option.play.on" : "firmatempestas.radar.option.play.off"))
            .withConstantTooltip(Component.translatable("firmatempestas.radar.option.play.tooltip"))
            .finish();
    }

    // Plain map colours, 0xRRGGBB
    private static final int DRY_LAND = 0x8A7C5C, WET_LAND = 0x4E6A44, SHALLOW_SEA = 0x2A4A6A, DEEP_SEA = 0x16283E;

    static int landColor(float rainfall) {
        float t = Mth.clamp(rainfall / 400f, 0f, 1f);
        return abgr(mix(DRY_LAND, WET_LAND, t));
    }

    static int seaColor(double depth) {
        return abgr(mix(SHALLOW_SEA, DEEP_SEA, (float) Mth.clamp(depth, 0, 1)));
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    private static int abgr(int rgb) {
        return 0xFF000000 | (rgb & 255) << 16 | (rgb >> 8 & 255) << 8 | rgb >> 16 & 255;
    }

    /** GenViewer's own cache plus the radar frame being filled in. */
    public record Cache<C>(C inner, RadarFrame frame) implements AutoCloseable {
        @Override
        public void close() throws Exception {
            if (inner instanceof AutoCloseable closeable) {
                closeable.close();
            }
        }
    }

    public static final class Region implements IRegionVisualizerType<Cache<RegionPointCache>, RadarOptions> {
        @Override
        public RadarOptions createOptions(RegistryAccess registryAccess) {
            return RadarVisualizers.createOptions();
        }

        @Override
        public void addOptions(OptionProvider optionProvider, RadarOptions options) {
            RadarVisualizers.addOptions(optionProvider, options);
        }

        @Override
        public Cache<RegionPointCache> createCache(RegistryAccess registryAccess, TFCChunkGenerator generator, ImageSize size, long worldSeed,
                                                   RadarOptions options, DrawParallelism parallelism) {
            return new Cache<>(RegionPointCache.of(generator, size, worldSeed),
                new RadarFrame(size.sizeInPixels(), climateSeed(worldSeed), generator.settings().temperatureScale()));
        }

        @Override
        public void draw(int imageX, int imageY, MutableImage image, int xPos, int zPos,
                         IVisualizerType.DrawInfo<TFCChunkGenerator, Cache<RegionPointCache>, GridScale, RadarOptions> info) {
            RegionPointCache.RegionPoint pair = info.cache().inner().getRegionPoint(imageX, imageY, xPos, zPos);
            net.dries007.tfc.world.region.Region.Point point = pair.point();
            int x = info.pixelResolutionToBlock(xPos, true), z = info.pixelResolutionToBlock(zPos, true);
            info.cache().frame().set(imageX, imageY, x, z, point.rainfall, point.rainfallVariance, point.temperature);
            image.setPixel(imageX, imageY, point.land() ? landColor(point.rainfall) : seaColor(point.oceanDepth / 16.0));
        }

        @Override
        public void afterComplete(MutableImage image, IVisualizerType.DrawInfo<TFCChunkGenerator, Cache<RegionPointCache>, GridScale, RadarOptions> info,
                                  int xDrawOffsetPixels, int zDrawOffsetPixels) {
            RadarFrame.publish(info.colorTooltips(), info.cache().frame());
        }

        @Override
        public Component colorKey(RegistryAccess registryAccess, Cache<RegionPointCache> cache) {
            return COLOR_KEY.colorKey();
        }

        @Override
        public Component name() {
            return NAME;
        }

        @Override
        public Component description() {
            return DESCRIPTION;
        }

        @Override
        public int sort() {
            return SORT;
        }
    }

    public static final class Chunk implements ITFCChunkVisualizerType<Cache<ChunkDataProvider.Region>, RadarOptions> {
        @Override
        public RadarOptions createOptions(RegistryAccess registryAccess) {
            return RadarVisualizers.createOptions();
        }

        @Override
        public void addOptions(OptionProvider optionProvider, RadarOptions options) {
            RadarVisualizers.addOptions(optionProvider, options);
        }

        @Override
        public Cache<ChunkDataProvider.Region> createCache(RegistryAccess registryAccess, TFCChunkGenerator generator, ImageSize size, long worldSeed,
                                                           RadarOptions options, DrawParallelism parallelism) {
            return new Cache<>(ChunkDataProvider.tfcRegion(worldSeed, generator, parallelism.parallel()),
                new RadarFrame(size.sizeInPixels(), climateSeed(worldSeed), generator.settings().temperatureScale()));
        }

        @Override
        public void draw(int imageX, int imageY, MutableImage image, int xPos, int zPos,
                         IVisualizerType.DrawInfo<TFCChunkGenerator, Cache<ChunkDataProvider.Region>, ChunkScale, RadarOptions> info) {
            ChunkDataProvider.Region provider = info.cache().inner();
            ChunkData data = provider.create(xPos, zPos);
            int x = info.pixelResolutionToBlock(xPos, true), z = info.pixelResolutionToBlock(zPos, true);
            float rainfall = data.getAverageRainfall(7, 7);
            info.cache().frame().set(imageX, imageY, x, z, rainfall, data.getRainVariance(7, 7), data.getAverageSeaLevelTemp(7, 7));
            image.setPixel(imageX, imageY, provider.isOceanBiome(xPos, zPos, false) ? seaColor(0.6) : landColor(rainfall));
        }

        @Override
        public void afterComplete(MutableImage image, IVisualizerType.DrawInfo<TFCChunkGenerator, Cache<ChunkDataProvider.Region>, ChunkScale, RadarOptions> info,
                                  int xDrawOffsetPixels, int zDrawOffsetPixels) {
            RadarFrame.publish(info.colorTooltips(), info.cache().frame());
        }

        @Override
        public Component colorKey(RegistryAccess registryAccess, Cache<ChunkDataProvider.Region> cache) {
            return COLOR_KEY.colorKey();
        }

        @Override
        public Component name() {
            return NAME;
        }

        @Override
        public Component description() {
            return DESCRIPTION;
        }

        @Override
        public int sort() {
            return SORT;
        }
    }
}
