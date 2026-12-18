package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.climate.ClimateModel;
import net.dries007.tfc.util.tracker.WeatherHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Server weather: where it rains (rain on crops, fires, cauldrons; TFC's {@code isRainingAt}), snow piling up and
 * melting, and the world's own rain and thunder flags.
 */
@Mixin(value = WeatherHelpers.class, remap = false)
public abstract class WeatherHelpersMixin {
    private static final String GET_RAIN = "Lnet/dries007/tfc/util/climate/ClimateModel;getRain(J)F";
    private static final String GET_THUNDER = "Lnet/dries007/tfc/util/climate/ClimateModel;getThunder(J)Z";

    @WrapOperation(method = "getPrecipitationAt", at = @At(value = "INVOKE", target = GET_RAIN))
    private static float firmatempestas$rainHere(ClimateModel model, long calendarTicks, Operation<Float> original,
                                                 @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, pos, calendarTicks) : original.call(model, calendarTicks);
    }

    @WrapOperation(method = "onTickChunk", at = @At(value = "INVOKE", target = GET_RAIN))
    private static float firmatempestas$rainOnChunk(ClimateModel model, long calendarTicks, Operation<Float> original,
                                                    @Local(argsOnly = true) ServerLevel level, @Local(ordinal = 1) BlockPos climatePos) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, climatePos, calendarTicks) : original.call(model, calendarTicks);
    }

    @WrapOperation(method = "tickCatchUp", at = @At(value = "INVOKE", target = GET_RAIN))
    private static float firmatempestas$rainOnStaleChunk(ClimateModel model, long calendarTicks, Operation<Float> original,
                                                         @Local(argsOnly = true) ServerLevel level, @Local(ordinal = 1) BlockPos climatePos) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, climatePos, calendarTicks) : original.call(model, calendarTicks);
    }

    /**
     * The world's rain flag means "it rains where some player is". Rain is still only drawn, and only falls on blocks,
     * where the local weather says so; the flag just keeps vanilla's {@code isRainingAt} working.
     */
    @WrapOperation(method = "advanceWeatherCycle", at = @At(value = "INVOKE", target = GET_RAIN))
    private static float firmatempestas$rainNearPlayers(ClimateModel model, long calendarTicks, Operation<Float> original,
                                                        @Local(argsOnly = true) ServerLevel level) {
        if (!LocalWeather.applies(model)) {
            return original.call(model, calendarTicks);
        }
        int daysInMonth = Calendars.SERVER.getCalendarDaysInMonth();
        for (ServerPlayer player : level.players()) {
            if (LocalWeather.at(level, model, player.blockPosition(), calendarTicks, daysInMonth).precipitating()) {
                return 1f;
            }
        }
        return -1f;
    }

    /** The world's thunder flag: a thunderstorm over some player. Lightning itself only strikes under a storm. */
    @WrapOperation(method = "advanceWeatherCycle", at = @At(value = "INVOKE", target = GET_THUNDER))
    private static boolean firmatempestas$thunderNearPlayers(ClimateModel model, long calendarTicks, Operation<Boolean> original,
                                                             @Local(argsOnly = true) ServerLevel level) {
        if (!LocalWeather.applies(model)) {
            return original.call(model, calendarTicks);
        }
        int daysInMonth = Calendars.SERVER.getCalendarDaysInMonth();
        for (ServerPlayer player : level.players()) {
            if (LocalWeather.at(level, model, player.blockPosition(), calendarTicks, daysInMonth).thunder()) {
                return true;
            }
        }
        return false;
    }
}
