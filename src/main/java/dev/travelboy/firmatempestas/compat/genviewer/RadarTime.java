package dev.travelboy.firmatempestas.compat.genviewer;

import net.minecraft.network.chat.Component;

/** Words for a time on the radar: "Now", "In 5 hours", "1 day, 3 hours ago". */
public final class RadarTime {
    private RadarTime() {}

    public static Component offset(int hours) {
        if (hours == 0) {
            return Component.translatable("firmatempestas.radar.time.now");
        }
        int abs = Math.abs(hours);
        int days = abs / 24, rest = abs % 24;
        Component span;
        if (days == 0) {
            span = hoursText(rest);
        } else if (rest == 0) {
            span = daysText(days);
        } else {
            span = Component.translatable("firmatempestas.radar.time.days_hours", daysText(days), hoursText(rest));
        }
        return Component.translatable(hours > 0 ? "firmatempestas.radar.time.ahead" : "firmatempestas.radar.time.back", span);
    }

    private static Component hoursText(int hours) {
        return Component.translatable(hours == 1 ? "firmatempestas.radar.time.hour" : "firmatempestas.radar.time.hours", hours);
    }

    private static Component daysText(int days) {
        return Component.translatable(days == 1 ? "firmatempestas.radar.time.day" : "firmatempestas.radar.time.days", days);
    }
}
