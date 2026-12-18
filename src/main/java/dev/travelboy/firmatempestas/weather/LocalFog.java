package dev.travelboy.firmatempestas.weather;

import dev.travelboy.firmatempestas.mixin.OverworldClimateModelAccessor;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/**
 * Fog, replacing TFC's one world-wide "foggy day" roll with fog patches that differ from place to place:
 * <ul>
 *     <li>morning fog (TFC's own 4 am to noon timing) in humid climates, likelier after rain and in the lowlands, and</li>
 *     <li>a light haze in heavy rain or snow, at any hour.</li>
 * </ul>
 */
public final class LocalFog {
    private LocalFog() {}

    public static float at(Level level, OverworldClimateModel model, BlockPos pos) {
        ICalendar calendar = Calendars.get(level);
        long ticks = calendar.getCalendarTicks();
        int daysInMonth = calendar.getCalendarDaysInMonth();
        float hourOfDay = 24 * calendar.getCalendarFractionOfDay();

        float skylight = Mth.clampedMap(level.getBrightness(LightLayer.SKY, pos), 0f, 10f, 0f, 1f);
        if (skylight <= 0f) {
            return 0f;
        }
        float rainfall = model.getInstantRainfall(level, pos);
        float humid = Mth.clampedMap(rainfall, OverworldClimateModel.FOGGY_RAINFALL_MINIMUM, OverworldClimateModel.FOGGY_RAINFALL_PEAK, 0f, 1f);

        WeatherSample now = LocalWeather.at(level, model, pos, ticks, daysInMonth);
        float haze = now.precip() > 0.45f ? 0.35f * (now.precip() - 0.45f) / 0.55f : 0f;

        float morning = 0f;
        float scaledTime = hourOfDay < 4 ? 0 : hourOfDay < 6 ? Mth.map(hourOfDay, 4, 6, 0, 1) : hourOfDay < 10 ? 1 : hourOfDay < 12 ? Mth.map(hourOfDay, 10, 12, 1, 0) : 0;
        if (scaledTime > 0f && humid > 0f) {
            boolean rainedRecently = LocalWeather.at(level, model, pos, ticks - 6_000, daysInMonth).precipitating()
                || LocalWeather.at(level, model, pos, ticks - 12_000, daysInMonth).precipitating();
            float chance = 0.12f + (rainedRecently ? 0.25f : 0f);
            long seed = ((OverworldClimateModelAccessor) model).firmatempestas$climateSeed();
            // The patch for this morning: read at the day's 6 am, so a patch does not drift away mid-morning
            long dayStart = ticks - Math.floorMod(ticks, (long) ICalendar.CALENDAR_TICKS_IN_DAY) + 6_000;
            float patch = WeatherField.of(seed).fogPatch(pos.getX(), pos.getZ(), dayStart);
            float strength = Mth.clamp((patch - (1f - chance)) / chance, 0f, 1f);
            float lowland = Mth.clampedMap(pos.getY(), 70f, 150f, 1f, 0.4f);
            morning = Helpers.easeInOutCubic(scaledTime) * (0.4f + 0.6f * strength) * (strength > 0f ? 1f : 0f) * humid * lowland;
        }
        return Math.max(morning, haze) * skylight;
    }
}
