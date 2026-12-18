package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.travelboy.firmatempestas.client.ClientWeather;
import net.minecraft.world.level.Level;

/**
 * On the client, the thunder level (vanilla's extra storm darkening of the sky and world) is a thunderstorm over the
 * player, not one somewhere in the world. TFC already does the same for the rain level.
 */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void firmatempestas$localThunder(float partialTick, CallbackInfoReturnable<Float> cir) {
        Level self = (Level) (Object) this;
        if (self.isClientSide() && ClientWeather.active()) {
            cir.setReturnValue(ClientWeather.thunder(partialTick) * self.getRainLevel(partialTick));
        }
    }
}
