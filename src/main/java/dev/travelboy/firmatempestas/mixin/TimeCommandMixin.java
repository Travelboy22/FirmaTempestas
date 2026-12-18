package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.context.CommandContext;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import net.dries007.tfc.common.commands.TimeCommand;
import net.dries007.tfc.util.climate.ClimateModel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;

/** {@code /time set rain} and {@code /time set clear} skip ahead to rain or clear weather where the command is run. */
@Mixin(value = TimeCommand.class, remap = false)
public abstract class TimeCommandMixin {
    @WrapOperation(method = "setTimeFromWeather", at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/ClimateModel;getRain(J)F"))
    private static float firmatempestas$rainWhereRun(ClimateModel model, long calendarTicks, Operation<Float> original,
                                                     @Local(argsOnly = true) CommandContext<CommandSourceStack> context) {
        if (!LocalWeather.applies(model)) {
            return original.call(model, calendarTicks);
        }
        CommandSourceStack source = context.getSource();
        return LocalWeather.tfcRainValue(source.getLevel(), model, BlockPos.containing(source.getPosition()), calendarTicks);
    }
}
