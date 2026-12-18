package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.travelboy.firmatempestas.weather.LocalFog;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import dev.travelboy.firmatempestas.weather.LocalWind;
import dev.travelboy.firmatempestas.weather.WeatherSettings;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec2;

/** Wind and fog follow the local weather. */
@Mixin(value = OverworldClimateModel.class, remap = false)
public abstract class OverworldClimateModelMixin {

    /** TFC's wind is stronger when it rains: use the rain here, not the world-wide rain. */
    @WrapOperation(method = "getWind(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;JI)Lnet/minecraft/world/phys/Vec2;",
        at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/OverworldClimateModel;getRain(J)F"))
    private float firmatempestas$rainForWind(OverworldClimateModel model, long calendarTicks, Operation<Float> original,
                                             @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos,
                                             @Local(argsOnly = true) int daysInMonth) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, pos, calendarTicks, daysInMonth) : original.call(model, calendarTicks);
    }

    /** Over land the wind blows from the prevailing direction and picks up in storms; ocean winds (for ships) stay TFC's. */
    @Inject(method = "getWind(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;JI)Lnet/minecraft/world/phys/Vec2;", at = @At("RETURN"), cancellable = true)
    private void firmatempestas$prevailingWind(Level level, BlockPos pos, long calendarTicks, int daysInMonth, CallbackInfoReturnable<Vec2> cir) {
        OverworldClimateModel model = (OverworldClimateModel) (Object) this;
        if (LocalWeather.applies(model) && WeatherSettings.get().prevailingWind()) {
            cir.setReturnValue(LocalWind.adjust(level, model, pos, calendarTicks, daysInMonth, cir.getReturnValue()));
        }
    }

    /** Morning fog in humid places, more often after rain and in the lowlands, and haze in heavy rain. */
    @Inject(method = "getFog", at = @At("HEAD"), cancellable = true)
    private void firmatempestas$localFog(LevelReader level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        OverworldClimateModel model = (OverworldClimateModel) (Object) this;
        if (LocalWeather.applies(model) && WeatherSettings.get().fog() && level instanceof Level real) {
            cir.setReturnValue(LocalFog.at(real, model, pos));
        }
    }
}
