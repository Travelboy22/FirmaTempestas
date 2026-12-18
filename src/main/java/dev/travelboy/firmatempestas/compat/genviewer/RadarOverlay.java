package dev.travelboy.firmatempestas.compat.genviewer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.travelboy.firmatempestas.FirmaTempestas;
import dev.travelboy.firmatempestas.weather.WeatherSample;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the radar's weather over GenViewer's map and keeps it up to date with the slider, the play loop and the
 * passing of game time. The new picture is worked out off the render thread and swapped in when ready, so the map never
 * blanks or flickers between steps; while playing it moves a quarter hour at a time.
 */
public final class RadarOverlay {
    private static final ResourceLocation TEXTURE_ID = ResourceLocation.fromNamespaceAndPath(FirmaTempestas.MOD_ID, "dynamic/radar");

    private static RadarFrame frame;
    private static DynamicTexture texture;
    private static CompletableFuture<int[]> job;
    private static long jobTicks = Long.MIN_VALUE, shownTicks = Long.MIN_VALUE;
    private static boolean shown;

    private RadarOverlay() {}

    /** A new image reached the preview pane: the radar's frame, or null for any other layer. */
    public static void setFrame(RadarFrame newFrame) {
        Minecraft.getInstance().execute(() -> {
            frame = newFrame;
            job = null;
            jobTicks = shownTicks = Long.MIN_VALUE;
            shown = false;
            if (newFrame != null && (texture == null || texture.getPixels() == null || texture.getPixels().getWidth() != newFrame.size)) {
                texture = new DynamicTexture(newFrame.size, newFrame.size, true);
                Minecraft.getInstance().getTextureManager().register(TEXTURE_ID, texture); // closes the old one
            }
        });
    }

    public static boolean active() {
        return frame != null;
    }

    public static int frameSize() {
        RadarFrame current = frame;
        return current == null ? 1 : current.size;
    }

    static long now() {
        return Calendars.CLIENT.getCalendarTicks();
    }

    static long shownTime() {
        return now() + (long) (RadarState.hour() * ICalendar.CALENDAR_TICKS_IN_HOUR);
    }

    /** Draws the weather layer over the map at the pane's rectangle, then the time label. */
    public static void render(GuiGraphics graphics, int x, int y, int width, int height) {
        RadarFrame current = frame;
        if (current == null || texture == null) {
            return;
        }
        update(current);
        if (shown) {
            RenderSystem.enableBlend();
            graphics.blit(TEXTURE_ID, x, y, width, height, 0, 0, current.size, current.size, current.size, current.size);
            RenderSystem.disableBlend();
        }
        Font font = Minecraft.getInstance().font;
        int hour = Math.round(RadarState.hour());
        Component label = Component.translatable("firmatempestas.radar.label", RadarTime.offset(hour),
            ICalendar.getTimeAndDate(shownTime(), Calendars.CLIENT.getCalendarDaysInMonth()));
        int w = font.width(label);
        int lx = x + (width - w) / 2, ly = y + 4;
        graphics.fill(lx - 3, ly - 2, lx + w + 3, ly + 10, 0xA0000000);
        graphics.drawString(font, label, lx, ly, 0xFFFFFFFF, false);
    }

    private static void update(RadarFrame current) {
        if (job != null && job.isDone()) {
            int[] pixels = job.getNow(null);
            job = null;
            NativeImage image = texture.getPixels();
            if (pixels != null && image != null) {
                int size = current.size;
                for (int yy = 0; yy < size; yy++) {
                    for (int xx = 0; xx < size; xx++) {
                        image.setPixelRGBA(xx, yy, pixels[yy * size + xx]);
                    }
                }
                texture.upload();
                shown = true;
                shownTicks = jobTicks;
            }
        }
        long target = shownTime();
        // Redraw when the shown time has moved a quarter hour (slider, play, or the game clock)
        if (job == null && Math.abs(target - shownTicks) >= 250) {
            long ticks = target;
            int daysInMonth = Calendars.CLIENT.getCalendarDaysInMonth();
            jobTicks = ticks;
            job = CompletableFuture.supplyAsync(() -> current.render(ticks, daysInMonth), Util.backgroundExecutor());
        }
    }

    /** The weather at a pixel of the map for the radar's time, for the map's click step. */
    public static List<Component> describe(int pixelX, int pixelY) {
        RadarFrame current = frame;
        List<Component> lines = new ArrayList<>();
        if (current == null) {
            return lines;
        }
        int px = Mth.clamp(pixelX, 0, current.size - 1), py = Mth.clamp(pixelY, 0, current.size - 1);
        int i = py * current.size + px;
        long ticks = shownTime();
        int daysInMonth = Calendars.CLIENT.getCalendarDaysInMonth();
        WeatherSample sample = current.sample(i, ticks, daysInMonth);
        lines.add(Component.translatable(sample.condition(current.seaTemperature(i, ticks, daysInMonth)).key()));
        return lines;
    }
}
