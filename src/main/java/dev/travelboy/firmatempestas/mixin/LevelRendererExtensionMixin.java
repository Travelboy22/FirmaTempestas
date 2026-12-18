package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.MeshData;
import dev.travelboy.firmatempestas.Config;
import dev.travelboy.firmatempestas.client.RainRenderGuard;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import net.dries007.tfc.client.overworld.LevelRendererExtension;
import net.dries007.tfc.util.climate.ClimateModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** How hard the rain or snow falls around the camera (drop count, texture, sound) comes from the local weather. */
@Mixin(value = LevelRendererExtension.class, remap = false)
public abstract class LevelRendererExtensionMixin {
    private static final String GET_RAIN = "Lnet/dries007/tfc/util/climate/ClimateModel;getRain(J)F";

    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = GET_RAIN))
    private float firmatempestas$rainAtCamera(ClimateModel model, long calendarTicks, Operation<Float> original,
                                              @Local(argsOnly = true) ClientLevel level, @Local BlockPos.MutableBlockPos cursor) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, cursor.immutable(), calendarTicks) : original.call(model, calendarTicks);
    }

    /** Each rain or snow draw gets the GL state it relies on (see {@link RainRenderGuard}). */
    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"))
    private void firmatempestas$guardRainDraw(MeshData mesh, Operation<Void> original) {
        if (!Config.RAIN_RENDER_FIX.get()) {
            original.call(mesh);
            return;
        }
        int sampler = RainRenderGuard.before();
        try {
            original.call(mesh);
        } finally {
            RainRenderGuard.after(sampler);
        }
    }

    @WrapOperation(method = "calculateRainIntensity", at = @At(value = "INVOKE", target = GET_RAIN))
    private float firmatempestas$rainSoundAtCamera(ClimateModel model, long calendarTicks, Operation<Float> original,
                                                   @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos cameraPos) {
        return LocalWeather.applies(model) ? LocalWeather.tfcRainValue(level, model, cameraPos, calendarTicks) : original.call(model, calendarTicks);
    }
}
