package dev.travelboy.firmatempestas.compat.genviewer;

import io.github.notenoughmail.tfcgenviewer.client.screen.PreviewScreen;
import io.github.notenoughmail.tfcgenviewer.client.screen.ViewWorldScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the radar: moves the play loop on, and stops it when the map is closed. */
public final class GenViewerClient {
    private GenViewerClient() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(GenViewerClient::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof ViewWorldScreen<?, ?, ?, ?, ?, ?> || screen instanceof PreviewScreen) {
            RadarState.tick();
        } else if (RadarState.playing() || RadarOverlay.active()) {
            RadarState.stop();
            RadarOverlay.setFrame(null);
        }
    }
}
