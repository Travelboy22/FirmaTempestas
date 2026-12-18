package dev.travelboy.firmatempestas.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.travelboy.firmatempestas.client.ClientWeather;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * Without Sodium, vanilla draws the clouds: they fade out under clear skies and fill in as cloud cover grows.
 * (Sodium replaces this method; its own cloud renderer has a matching mixin.)
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @WrapOperation(method = "renderClouds", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"))
    private void firmatempestas$cloudCover(VertexBuffer buffer, Matrix4f pose, Matrix4f projection, ShaderInstance shader, Operation<Void> original) {
        if (!ClientWeather.active()) {
            original.call(buffer, pose, projection, shader);
            return;
        }
        float[] color = RenderSystem.getShaderColor().clone();
        RenderSystem.setShaderColor(color[0], color[1], color[2], color[3] * ClientWeather.cloudAlpha());
        try {
            original.call(buffer, pose, projection, shader);
        } finally {
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
        }
    }
}
