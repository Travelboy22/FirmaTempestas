package dev.travelboy.firmatempestas.weather;

import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.calendar.ICalendar;
import net.dries007.tfc.util.calendar.Month;
import net.minecraft.util.Mth;

/**
 * TFC 4.2's own climate formulas, for places where there is no loaded chunk to ask (the GenViewer maps), so that the
 * maps and the world agree.
 */
public final class TfcClimate {
    private TfcClimate() {}

    /** TFC's instant rainfall: the yearly average moved through the year by the rain variance (wet and dry seasons). */
    public static float instantRainfall(float average, float variance, long calendarTicks, int daysInMonth) {
        float fractionOfYear = ICalendar.getFractionOfYear(calendarTicks, daysInMonth);
        return variance == 0 ? average : Helpers.triangle(variance * average, average, 1f, fractionOfYear + 0.75f);
    }

    /** The month's temperature factor (-1 in January to 1 in July), smoothly through the month. */
    public static float monthFactor(long calendarTicks, int daysInMonth) {
        Month month = ICalendar.getMonthOfYear(calendarTicks, daysInMonth);
        float delta = ICalendar.getFractionOfMonth(calendarTicks, daysInMonth);
        return Mth.lerp(delta, month.getTemperatureModifier(), month.next().getTemperatureModifier());
    }

    /** Sea-level temperature at that time of year (TFC's seasonal swing, with the hemisphere flip), without day-to-day noise. */
    public static float seaLevelTemperature(float averageSeaLevel, int z, float temperatureScale, long calendarTicks, int daysInMonth) {
        float swing = temperatureScale == 0 ? 0 : Helpers.triangle(-18f, 0f, 1f / (4f * temperatureScale), z - temperatureScale / 2);
        return averageSeaLevel + monthFactor(calendarTicks, daysInMonth) * swing;
    }
}
