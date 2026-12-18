package dev.travelboy.firmatempestas.client;

import java.util.HashSet;
import java.util.Set;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL33;
import org.slf4j.Logger;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * Puts the GL state TFC's rain and snow drawing relies on back in place right before each of its draws.
 * <p>
 * TFC's {@code renderSnowAndRain} sets the particle shader and the rain texture but not the blend function (vanilla
 * calls {@code defaultBlendFunc()} there), so it draws with whatever the previous renderer left behind: TFC's own sky
 * leaves an additive blend, and other mods can leave a sampler object bound to texture unit 0 or turn on mipmapped
 * filtering for the rain texture. With mipmaps the far, averaged texels of the mostly clear rain texture pass the
 * particle shader's alpha cut, and whole rain quads show as translucent blue-tinted rectangles (the colour stored in the
 * texture's clear texels). This guard sets the vanilla blend function, unbinds any sampler object from unit 0 for the
 * draw, and keeps the rain texture's minification filter non-mipmapped.
 * <p>
 * The first few distinct states it finds are written to the log once each, to show what another mod left behind.
 */
public final class RainRenderGuard {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_REPORTS = 6;
    private static final Set<String> REPORTED = new HashSet<>();

    private RainRenderGuard() {}

    /** Before one of TFC's rain or snow draws. Returns the sampler object that was bound to unit 0, to restore after. */
    public static int before() {
        int[] blend = {
            GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),
            GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA)};
        RenderSystem.defaultBlendFunc();

        int texture = RenderSystem.getShaderTexture(0);
        int previousUnit = GlStateManager._getActiveTexture();
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        int sampler = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        if (sampler != 0) {
            GL33.glBindSampler(0, 0);
        }
        int minFilter = -1, maxLevel = -1;
        if (texture != 0) {
            GlStateManager._bindTexture(texture);
            minFilter = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER);
            maxLevel = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL12_TEXTURE_MAX_LEVEL);
            if (minFilter != GL11.GL_NEAREST && minFilter != GL11.GL_LINEAR) {
                GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            }
        }
        GlStateManager._activeTexture(previousUnit);

        if (REPORTED.size() < MAX_REPORTS) {
            ShaderInstance shader = RenderSystem.getShader();
            String state = String.format("blend %s src/dst rgb %s/%s alpha %s/%s, shader %s, unit0 sampler %d, rain texture %d min filter %s max level %d",
                GL11.glIsEnabled(GL11.GL_BLEND) ? "on" : "off", name(blend[0]), name(blend[1]), name(blend[2]), name(blend[3]),
                shader == null ? "none" : shader.getName(), sampler, texture, name(minFilter), maxLevel);
            if (REPORTED.add(state)) {
                LOGGER.info("Firma Tempestas: GL state found before TFC rain/snow draw (blend reset to vanilla{}{}): {}",
                    sampler != 0 ? ", sampler unbound" : "",
                    minFilter != GL11.GL_NEAREST && minFilter != GL11.GL_LINEAR && minFilter != -1 ? ", mipmap filter turned off" : "",
                    state);
            }
        }
        return sampler;
    }

    /** After the draw: put back a sampler object another renderer had bound. */
    public static void after(int sampler) {
        if (sampler != 0) {
            int previousUnit = GlStateManager._getActiveTexture();
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            GL33.glBindSampler(0, sampler);
            GlStateManager._activeTexture(previousUnit);
        }
    }

    private static final int GL12_TEXTURE_MAX_LEVEL = 0x813D;

    private static String name(int glEnum) {
        return switch (glEnum) {
            case GL11.GL_ZERO -> "ZERO";
            case GL11.GL_ONE -> "ONE";
            case GL11.GL_SRC_ALPHA -> "SRC_ALPHA";
            case GL11.GL_ONE_MINUS_SRC_ALPHA -> "ONE_MINUS_SRC_ALPHA";
            case GL11.GL_DST_ALPHA -> "DST_ALPHA";
            case GL11.GL_ONE_MINUS_DST_ALPHA -> "ONE_MINUS_DST_ALPHA";
            case GL11.GL_SRC_COLOR -> "SRC_COLOR";
            case GL11.GL_ONE_MINUS_SRC_COLOR -> "ONE_MINUS_SRC_COLOR";
            case GL11.GL_DST_COLOR -> "DST_COLOR";
            case GL11.GL_ONE_MINUS_DST_COLOR -> "ONE_MINUS_DST_COLOR";
            case GL11.GL_NEAREST -> "NEAREST";
            case GL11.GL_LINEAR -> "LINEAR";
            case GL11.GL_NEAREST_MIPMAP_NEAREST -> "NEAREST_MIPMAP_NEAREST";
            case GL11.GL_LINEAR_MIPMAP_NEAREST -> "LINEAR_MIPMAP_NEAREST";
            case GL11.GL_NEAREST_MIPMAP_LINEAR -> "NEAREST_MIPMAP_LINEAR";
            case GL11.GL_LINEAR_MIPMAP_LINEAR -> "LINEAR_MIPMAP_LINEAR";
            case -1 -> "none";
            default -> "0x" + Integer.toHexString(glEnum);
        };
    }
}
