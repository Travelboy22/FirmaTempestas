package dev.travelboy.firmatempestas.compat.genviewer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.travelboy.firmatempestas.compat.genviewer.RadarFrame;
import dev.travelboy.firmatempestas.compat.genviewer.RadarOverlay;
import io.github.notenoughmail.tfcgenviewer.api.ColorTooltips;
import io.github.notenoughmail.tfcgenviewer.api.scale.IScale;
import io.github.notenoughmail.tfcgenviewer.client.widget.PreviewPane;
import io.github.notenoughmail.tfcgenviewer.impl.preview.Image;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The radar's weather over GenViewer's map: drawn right over the map image (so other add-ons' markers stay on top),
 * and described by the map's colour click step instead of the plain map colour.
 */
@Mixin(value = PreviewPane.class, remap = false)
public abstract class PreviewPaneMixin {
    @Inject(method = "updateImage", at = @At("TAIL"))
    private void firmatempestas$imageShown(Image image, ColorTooltips colorTooltips, IScale<?> scale, int x0, int z0, CallbackInfo ci) {
        RadarOverlay.setFrame(RadarFrame.claim(colorTooltips));
    }

    @Inject(method = "alterState", at = @At("HEAD"))
    private void firmatempestas$imageGone(boolean error, CallbackInfo ci) {
        RadarOverlay.setFrame(null);
    }

    @Inject(method = "renderWidget", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"))
    private void firmatempestas$drawWeather(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (RadarOverlay.active()) {
            AbstractWidget self = (AbstractWidget) (Object) this;
            RadarOverlay.render(graphics, self.getX(), self.getY(), self.getWidth(), self.getHeight());
        }
    }

    /** The second tooltip in renderWidget is the colour description; on the radar it names the weather there. */
    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;II)V"))
    private void firmatempestas$describeWeather(GuiGraphics graphics, Font font, Component text, int mouseX, int mouseY, Operation<Void> original) {
        if (!RadarOverlay.active()) {
            original.call(graphics, font, text, mouseX, mouseY);
            return;
        }
        AbstractWidget self = (AbstractWidget) (Object) this;
        int size = RadarOverlay.frameSize();
        int px = (int) Mth.map(mouseX, self.getX(), self.getX() + self.getWidth(), 0, size);
        int py = (int) Mth.map(mouseY, self.getY(), self.getY() + self.getHeight(), 0, size);
        graphics.renderComponentTooltip(font, RadarOverlay.describe(px, py), mouseX, mouseY);
    }
}
