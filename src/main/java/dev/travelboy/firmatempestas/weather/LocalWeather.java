package dev.travelboy.firmatempestas.weather;

import dev.travelboy.firmatempestas.mixin.OverworldClimateModelAccessor;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.dries007.tfc.util.climate.Climate;
import net.dries007.tfc.util.climate.ClimateModel;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

/**
 * The bridge between TFC and the weather field: the weather at a block in a loaded world.
 * <p>
 * TFC asks its climate model for one world-wide rain value ({@code getRain(calendarTicks)}) and then hides it where the
 * local rainfall is too low ({@code WeatherHelpers.calculateRealRainIntensity}: rain value minus a rainfall term). The
 * mixins swap each of those world-wide values for {@link #tfcRainValue}, chosen so that TFC's own sum gives back the
 * local rain strength. Everything TFC builds on it (rain and snow drawing, snow piling up, rain on crops, puddles,
 * fires, wind) then follows the local weather.
 */
public final class LocalWeather {
    private LocalWeather() {}

    /** Only TFC's overworld climate model has a rain simulation to replace. */
    public static boolean applies(ClimateModel model) {
        return WeatherSettings.get().enabled() && model instanceof OverworldClimateModel && model.supportsRain();
    }

    public static WeatherSample at(LevelReader level, ClimateModel model, BlockPos pos, long calendarTicks, int daysInMonth) {
        return model instanceof OverworldClimateModel ? at(level, model, pos, calendarTicks, daysInMonth, model.getInstantRainfall(level, pos, calendarTicks, daysInMonth)) : WeatherSample.CLEAR;
    }

    private static WeatherSample at(LevelReader level, ClimateModel model, BlockPos pos, long calendarTicks, int daysInMonth, float rainfall) {
        OverworldClimateModel overworld = (OverworldClimateModel) model;
        ChunkData data = ChunkData.get(level, pos);
        float scale = overworld.hemisphereScale();
        float seaTemp = TfcClimate.seaLevelTemperature(data.getAverageSeaLevelTemp(pos), pos.getZ(), scale, calendarTicks, daysInMonth);
        long seed = ((OverworldClimateModelAccessor) overworld).firmatempestas$climateSeed();
        return WeatherField.of(seed).sample(scale, pos.getX() + 0.5, pos.getZ() + 0.5, calendarTicks, rainfall, seaTemp);
    }

    public static WeatherSample at(Level level, BlockPos pos) {
        ICalendar calendar = Calendars.get(level);
        return at(level, Climate.get(level), pos, calendar.getCalendarTicks(), calendar.getCalendarDaysInMonth());
    }

    /**
     * The value to hand TFC in place of its world-wide {@code getRain}: negative when it is dry here, otherwise the
     * local strength plus TFC's rainfall term, so {@code calculateRealRainIntensity} comes out as the local strength.
     */
    public static float tfcRainValue(LevelReader level, ClimateModel model, BlockPos pos, long calendarTicks, int daysInMonth) {
        if (!(model instanceof OverworldClimateModel)) {
            return -1f;
        }
        float rainfall = model.getInstantRainfall(level, pos, calendarTicks, daysInMonth);
        WeatherSample sample = at(level, model, pos, calendarTicks, daysInMonth, rainfall);
        if (!sample.precipitating()) {
            return -1f;
        }
        return sample.precip() + Mth.clampedMap(rainfall, ClimateModel.MIN_AVERAGE_RAINFALL, ClimateModel.MAX_AVERAGE_RAINFALL, 1f, 0f);
    }

    public static float tfcRainValue(Level level, ClimateModel model, BlockPos pos, long calendarTicks) {
        return tfcRainValue(level, model, pos, calendarTicks, Calendars.get(level).getCalendarDaysInMonth());
    }
}
