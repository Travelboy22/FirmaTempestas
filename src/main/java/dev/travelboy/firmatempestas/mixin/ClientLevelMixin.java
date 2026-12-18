package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.travelboy.firmatempestas.client.ClientWeather;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Cloud cover greys the sky and the clouds and dims the daylight a little, as rain does, before any rain falls.
 * Only the sky, cloud and light calculations see it; rain drawing still uses the real rain level.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    private static final String GET_RAIN_LEVEL = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F";
    /** Full overcast counts as this much rain for the sky: grey, but lighter than a downpour. */
    private static final float OVERCAST = 0.55f;

    @WrapOperation(method = {"getSkyColor", "getCloudColor", "getSkyDarken(F)F"},
        at = @At(value = "INVOKE", target = GET_RAIN_LEVEL), require = 3)
    private float firmatempestas$overcast(ClientLevel level, float partialTick, Operation<Float> original) {
        float rain = original.call(level, partialTick);
        return ClientWeather.active() ? Math.max(rain, OVERCAST * ClientWeather.cloud(partialTick)) : rain;
    }
}
