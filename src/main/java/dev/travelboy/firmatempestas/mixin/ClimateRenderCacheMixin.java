package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.travelboy.firmatempestas.client.ClientWeather;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import net.dries007.tfc.client.ClimateRenderCache;
import net.dries007.tfc.util.climate.ClimateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** The client's rain level (sky, rain drawing, sounds) follows the weather where the player is. */
@Mixin(value = ClimateRenderCache.class, remap = false)
public abstract class ClimateRenderCacheMixin {
    @WrapOperation(method = "onClientTick", at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/ClimateModel;getRain(J)F"))
    private float firmatempestas$rainAtPlayer(ClimateModel model, long calendarTicks, Operation<Float> original,
                                              @Local Level level, @Local(ordinal = 0) BlockPos pos) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, pos, calendarTicks) : original.call(model, calendarTicks);
    }

    @Inject(method = "onClientTick", at = @At("TAIL"))
    private void firmatempestas$tickSky(CallbackInfo ci) {
        ClientWeather.tick();
    }
}
