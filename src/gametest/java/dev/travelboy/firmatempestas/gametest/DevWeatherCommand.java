package dev.travelboy.firmatempestas.gametest;

import com.mojang.brigadier.CommandDispatcher;
import dev.travelboy.firmatempestas.FirmaTempestas;
import dev.travelboy.firmatempestas.weather.LocalWeather;
import dev.travelboy.firmatempestas.weather.WeatherSample;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.climate.Climate;
import net.dries007.tfc.util.climate.ClimateModel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Dev-only command for testing (game-test sources, never in the mod jar):
 * {@code /ftdebug here} prints the weather where you stand and what TFC and vanilla make of it;
 * {@code /ftdebug lightning} counts lightning bolts since the game started;
 * {@code /ftdebug scan} counts raining spots in the loaded 256 block square around you, now and in 6 hours.
 */
@EventBusSubscriber(modid = FirmaTempestas.MOD_ID)
public final class DevWeatherCommand {
    private DevWeatherCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("ftdebug")
            .then(Commands.literal("here").executes(c -> here(c.getSource())))
            .then(Commands.literal("scan").executes(c -> scan(c.getSource())))
            .then(Commands.literal("lightning").executes(c -> {
                c.getSource().sendSystemMessage(Component.literal("lightning bolts since start: " + bolts + (lastBolt == null ? "" : ", last at " + lastBolt.toShortString())));
                return 1;
            })));
    }

    private static int bolts;
    private static BlockPos lastBolt;

    @SubscribeEvent
    public static void onJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof net.minecraft.world.entity.LightningBolt bolt) {
            bolts++;
            lastBolt = bolt.blockPosition();
        }
    }

    private static int here(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        ClimateModel model = Climate.get(level);
        WeatherSample s = LocalWeather.at(level, pos);
        float temp = model.getInstantTemperature(level, pos);
        source.sendSystemMessage(Component.literal(String.format(
            "%s cloud %.2f precip %.2f shower %s thunder %s | rainfall %.0f temp %.1f | isRaining %s isThundering %s isRainingAt %s | calendar %d",
            s.condition(temp), s.cloud(), s.precip(), s.shower(), s.thunder(), model.getInstantRainfall(level, pos), temp,
            level.isRaining(), level.isThundering(), level.isRainingAt(level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos)),
            Calendars.SERVER.getCalendarTicks())));
        return 1;
    }

    private static int scan(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        ClimateModel model = Climate.get(level);
        long now = Calendars.SERVER.getCalendarTicks();
        int days = Calendars.SERVER.getCalendarDaysInMonth();
        StringBuilder out = new StringBuilder();
        for (long t : new long[]{now, now + 6000}) {
            int wet = 0, total = 0;
            // Only loaded chunks give real climate data; others read TFC's defaults, so stay near the player
            for (int dx = -128; dx <= 128; dx += 32) {
                for (int dz = -128; dz <= 128; dz += 32) {
                    BlockPos p = pos.offset(dx, 0, dz);
                    if (!level.hasChunkAt(p)) continue;
                    if (LocalWeather.at(level, model, p, t, days).precipitating()) wet++;
                    total++;
                }
            }
            out.append(t == now ? "now " : "+6h ").append(wet).append('/').append(total).append(" wet; ");
        }
        source.sendSystemMessage(Component.literal(out.toString()));
        return 1;
    }
}
