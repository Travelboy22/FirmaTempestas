package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Lightning only strikes under a thunderstorm, not wherever it rains while a storm is somewhere else. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @WrapOperation(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isRainingAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean firmatempestas$lightningUnderStorm(ServerLevel level, BlockPos pos, Operation<Boolean> original) {
        if (!original.call(level, pos)) {
            return false;
        }
        return !LocalWeather.applies(Climate.get(level)) || LocalWeather.at(level, pos).thunder();
    }
}
