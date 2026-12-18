package dev.travelboy.firmatempestas.weather;

import dev.travelboy.firmatempestas.mixin.OverworldClimateModelAccessor;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;

/**
 * Wind over land: TFC's strength (which already rises with height and in rain), turned to blow from the prevailing
 * direction of the climate band, give or take a slowly wandering angle, and stronger under showers and storms.
 */
public final class LocalWind {
    private LocalWind() {}

    public static Vec2 adjust(Level level, OverworldClimateModel model, BlockPos pos, long calendarTicks, int daysInMonth, Vec2 tfcWind) {
        float strength = tfcWind.length();
        if (strength <= 0f || level.getBiome(pos).is(TFCTags.Biomes.HAS_PREDICTABLE_WINDS)) {
            return tfcWind;
        }
        float scale = model.hemisphereScale();
        float u = Prevailing.eastward(scale, pos.getZ());
        float v = Prevailing.southward(scale, pos.getZ());
        long seed = ((OverworldClimateModelAccessor) model).firmatempestas$climateSeed();
        // The direction wanders by up to about 50 degrees over hours, the same for everyone
        double hours = calendarTicks / (double) WeatherField.TICKS_PER_HOUR;
        float wander = WeatherField.of(seed).windWander(pos.getX(), pos.getZ(), hours);
        float angle = (float) Math.atan2(v, u) + wander;

        WeatherSample here = LocalWeather.at(level, model, pos, calendarTicks, daysInMonth);
        float boost = here.shower() ? 0.6f * here.precip() : 0.3f * here.precip();
        if (here.thunder()) {
            boost += 0.2f;
        }
        float speed = Mth.clamp(strength * (1f + boost), 0f, 1f);
        return new Vec2(Mth.cos(angle) * speed, Mth.sin(angle) * speed);
    }
}
