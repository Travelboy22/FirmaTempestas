package dev.travelboy.firmatempestas.compat.genviewer;

import java.util.EnumMap;
import java.util.Map;

import dev.travelboy.firmatempestas.weather.WeatherRegime;
import io.github.notenoughmail.tfcgenviewer.api.DrawParallelism;
import io.github.notenoughmail.tfcgenviewer.api.MutableImage;
import io.github.notenoughmail.tfcgenviewer.api.cache.ChunkDataProvider;
import io.github.notenoughmail.tfcgenviewer.api.cache.RegionPointCache;
import io.github.notenoughmail.tfcgenviewer.api.color.ColorDefinition;
import io.github.notenoughmail.tfcgenviewer.api.color.ColorKey;
import io.github.notenoughmail.tfcgenviewer.api.color.Colors;
import io.github.notenoughmail.tfcgenviewer.api.scale.ChunkScale;
import io.github.notenoughmail.tfcgenviewer.api.scale.GridScale;
import io.github.notenoughmail.tfcgenviewer.api.scale.ImageSize;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.IRegionVisualizerType;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.ITFCChunkVisualizerType;
import io.github.notenoughmail.tfcgenviewer.api.visualizer.IVisualizerType;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;

/** "Weather Regions": the kind of weather each area gets over the year. Clicking a colour names it and says what it means. */
public final class RegimeVisualizers {
    static final Component NAME = Component.translatable("firmatempestas.visualizer.weather_regions");
    static final Component DESCRIPTION = Component.translatable("firmatempestas.visualizer.weather_regions.description");
    /** After GenViewer's Köppen layer (60). */
    static final int SORT = 61;

    static final Map<WeatherRegime, ColorDefinition> COLORS = new EnumMap<>(WeatherRegime.class);

    static {
        int sort = 0;
        for (WeatherRegime regime : WeatherRegime.values()) {
            int rgb = regime.rgb;
            Component name = Component.translatable(regime.key());
            // GenViewer draws the colour description as one line
            Component tooltip = Component.translatable("firmatempestas.regime.tooltip", name, Component.translatable(regime.key() + ".description"));
            COLORS.put(regime, ColorDefinition.of(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, name, sort++, tooltip));
        }
    }

    static final ColorKey COLOR_KEY = ColorKey.of(key -> {
        for (WeatherRegime regime : WeatherRegime.values()) {
            COLORS.get(regime).appendTo(key, false);
        }
        Colors.OCEAN.get().appendTo(key, true);
    });

    private RegimeVisualizers() {}

    static ColorDefinition color(float rainfall, float variance, float seaTemperature, int x, int z, float temperatureScale) {
        return COLORS.get(WeatherRegime.classify(rainfall, variance, seaTemperature, x, z, temperatureScale));
    }

    public static final class Region implements IRegionVisualizerType<RegionPointCache, IVisualizerType.NoneOpt> {
        @Override
        public IVisualizerType.NoneOpt createOptions(RegistryAccess registryAccess) {
            return IVisualizerType.NoneOpt.INSTANCE;
        }

        @Override
        public RegionPointCache createCache(RegistryAccess registryAccess, TFCChunkGenerator generator, ImageSize size, long worldSeed,
                                            IVisualizerType.NoneOpt options, DrawParallelism parallelism) {
            return RegionPointCache.of(generator, size, worldSeed);
        }

        @Override
        public void draw(int imageX, int imageY, MutableImage image, int xPos, int zPos,
                         IVisualizerType.DrawInfo<TFCChunkGenerator, RegionPointCache, GridScale, IVisualizerType.NoneOpt> info) {
            RegionPointCache.RegionPoint pair = info.cache().getRegionPoint(imageX, imageY, xPos, zPos);
            net.dries007.tfc.world.region.Region.Point point = pair.point();
            if (point.land()) {
                ColorDefinition color = color(point.rainfall, point.rainfallVariance, point.temperature,
                    info.pixelResolutionToBlock(xPos, true), info.pixelResolutionToBlock(zPos, true), info.settings().temperatureScale());
                info.addTooltip(color);
                image.setPixel(imageX, imageY, color);
            } else {
                Colors.fillOcean((pair.region().noise() + 1.0) * 0.5, imageX, imageY, image, info);
            }
        }

        @Override
        public Component colorKey(RegistryAccess registryAccess, RegionPointCache cache) {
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

    public static final class Chunk implements ITFCChunkVisualizerType.Simple<ChunkDataProvider.Region> {
        @Override
        public ChunkDataProvider.Region createCache(RegistryAccess registryAccess, TFCChunkGenerator generator, ImageSize size, long worldSeed,
                                                    IVisualizerType.NoneOpt options, DrawParallelism parallelism) {
            return ChunkDataProvider.tfcRegion(worldSeed, generator, parallelism.parallel());
        }

        @Override
        public void draw(int imageX, int imageY, MutableImage image, int xPos, int zPos,
                         IVisualizerType.DrawInfo<TFCChunkGenerator, ChunkDataProvider.Region, ChunkScale, IVisualizerType.NoneOpt> info) {
            ChunkData data = info.cache().create(xPos, zPos);
            if (info.cache().isOceanBiome(xPos, zPos, false)) {
                Colors.fillOcean((data.getRainVariance(7, 7) + 1f) / 2f, imageX, imageY, image, info);
            } else {
                ColorDefinition color = color(data.getAverageRainfall(7, 7), data.getRainVariance(7, 7), data.getAverageSeaLevelTemp(7, 7),
                    info.pixelResolutionToBlock(xPos, true), info.pixelResolutionToBlock(zPos, true), info.settings().temperatureScale());
                info.addTooltip(color);
                image.setPixel(imageX, imageY, color);
            }
        }

        @Override
        public Component colorKey(RegistryAccess registryAccess, ChunkDataProvider.Region cache) {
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
