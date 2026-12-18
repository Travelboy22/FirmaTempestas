package dev.travelboy.firmatempestas.compat.sodium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.travelboy.firmatempestas.client.ClientWeather;

/** With Sodium (which draws the clouds itself), the clouds fade out under clear skies and fill in as cloud cover grows. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.immediate.CloudRenderer", remap = false)
public abstract class CloudRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderColor(FFFF)V"))
    private void firmatempestas$cloudCover(float red, float green, float blue, float alpha, Operation<Void> original) {
        original.call(red, green, blue, ClientWeather.active() ? alpha * ClientWeather.cloudAlpha() : alpha);
    }
}
