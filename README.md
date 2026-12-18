# Firma Tempestas

Local weather for TerraFirmaCraft (Minecraft 1.21.1, NeoForge).

In TerraFirmaCraft it rains everywhere at the same moment, and the rain is only hidden where the climate is too dry.
Firma Tempestas gives every place its own weather instead. Rain bands, showers and thunderstorms drift across the
world with the prevailing wind, and each place gets them about as often as its TFC rainfall and season call for.
Deserts stay mostly clear. Wet coasts and rainforests get rain often. Lands with a wet season get it in that season.
You can watch a storm come in from the west, ride out of it, or wait for it to pass.

With [TFC GenViewer](https://github.com/Notenoughmail/TFCGenViewer) installed, two map layers are added: **Weather
Regions** (what kind of weather each area gets over the year) and **Weather Radar** (rain, snow and storms, from one
day back to three days ahead).

## What changes in the world

Everything builds on TFC's own weather code, so TFC's mechanics keep working and simply follow the local weather:

- **Rain and snow** fall only under a weather system, light, moderate or heavy. Rain or snow is TFC's choice from the
  temperature where it falls, so a mountain can be white while the valley below is wet.
- **Snow cover** piles up and melts with the local weather (TFC's snow accumulation and catch-up).
- **Wet things** (crops, fires, cauldrons and anything else that asks "is it raining here") follow the local weather.
- **Sky and clouds:** the sky greys and dims as cloud cover builds, before any rain falls. Clouds fade out under clear
  skies and fill in when it clouds over (vanilla clouds and Sodium's clouds).
- **Fog:** morning fog patches in humid climates, likelier after rain and in the lowlands, plus a haze in heavy rain.
  Each area has its own fog instead of one foggy morning for the whole world.
- **Wind:** over land the wind blows from the climate band's prevailing direction, like Earth's trade winds near the
  equator, westerlies in the middle latitudes and easterlies near the poles. It picks up in showers and storms.
  TFC's windmills, wind vanes, anemometers, falling leaves and slanting rain all use it. Ocean winds stay TFC's own
  (ships rely on them).
- **Thunderstorms** form in the strongest shower cells on warm, humid afternoons, and as storm cells inside the heavy
  core of rain bands in hot climates. Lightning only strikes under a thunderstorm. Lightning itself looks like
  vanilla's, at vanilla's rate.
- **`/time set rain`** and **`/time set clear`** skip ahead until it rains, or clears, where you are.

## How the weather is made

- Two kinds of systems: large rain bands (about 1000 to 3000 blocks across, lasting a day or more) and small shower
  cells (a few hundred blocks, a few hours). Both drift with the prevailing wind of their climate band, and fade in
  and out in overlapping two-day generations. Most rain is light; only the cores of strong systems are heavy.
- Showers are an afternoon thing in warm places and cover at most about 15% of the land at their peak.
- How often it rains at a place follows TFC's instant rainfall there, which includes TFC's wet and dry seasons. About
  3% of the time at 50 mm, 15% at 250 mm and 31% at 500 mm. Warm places get a larger share as afternoon showers.
- The weather is a fixed function of the world seed, place and calendar time. Nothing is saved, it costs little, and
  the past and future can be worked out exactly. Server, clients and the radar always agree.

## GenViewer map layers (optional)

Open GenViewer's in-game viewer (its key, K by default) and pick a layer. Both come in Grid Scale and Chunk Scale.

- **Weather Regions:** each area coloured by its kind of weather over the year: Frozen, Desert, Dry, Wet and dry
  seasons (the tropics), Summer rains, Dry summers, Storm belt, Snowy winters, Wet all year, Changeable. Click on the map until the colour description
  shows to read the name and what it means. Also works on the world-creation preview.
- **Weather Radar:** a plain map (land shaded by how wet it is, sea dark blue) with the weather on top: clouds,
  light to heavy rain, thunderstorms, light to heavy snow. A label shows which time you are looking at.
  - **Time** slider: from one day ago to three days ahead, in hours. The map updates as you drag.
  - **Play:** moves slowly and smoothly through that time, a quarter hour at a step, then starts over. The new picture
    replaces the old one only when it is ready, so the map never blanks or flickers. Turning Play off goes back to
    the slider's time.
  - The forecast is always right: what the radar shows for tomorrow is what will happen.
  - Click on the map until the colour description shows to read the weather at that spot.

The layers need the mod on the server too (GenViewer only offers layers its server knows).

## Configuration

`serverconfig/firmatempestas-server.toml` in the world folder (sent to every client, so everyone sees the
same weather):

| Option | Default | Range | What it does |
|---|---|---|---|
| `weather.enabled` | true | | Local weather. False gives TFC's own world-wide rain back. |
| `weather.rainAmount` | 1.0 | 0.1 to 3.0 | Multiplies how often it rains or snows everywhere. |
| `weather.showers` | 1.0 | 0.0 to 2.0 | Multiplies the share of rain that comes as afternoon showers and thunderstorms. |
| `weather.thunderstorms` | true | | Thunderstorms with lightning can form. |
| `weather.speed` | 1.0 | 0.25 to 4.0 | Multiplies how fast weather systems drift. |
| `weather.size` | 1.0 | 0.5 to 2.0 | Multiplies the size of rain bands and shower cells. |
| `weather.fog` | true | | Local fog. False gives TFC's own fog back. |
| `weather.prevailingWind` | true | | Wind over land blows from the prevailing direction. False keeps TFC's wind direction. |

`config/firmatempestas-client.toml`:

| Option | Default | Range | What it does |
|---|---|---|---|
| `sky.cloudCover` | true | | Clouds fade under clear skies and fill in with cloud cover. |
| `sky.overcastSky` | 0.55 | 0.0 to 1.0 | How grey an overcast sky gets, as a share of a downpour's darkening. |
| `rendering.rainRenderFix` | true | | Resets the drawing state other renderers can leave behind before TFC draws rain and snow (fixes translucent blue rectangles in the rain). |

There are no recipes, items or blocks, so there is nothing for data packs or KubeJS to change.

## Compatibility

- Works with TFC's overworld climate. Dimensions with another climate model keep their own weather.
- Iris shaders: rain, snow and the sky's rain level are TFC's and vanilla's own, which shaders already read.
- Sodium: its cloud renderer fades with cloud cover too.
- Distant Horizons: far terrain is drawn without weather, as without this mod.

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1 |
| TerraFirmaCraft | 4.2.16 or newer |
| TFC GenViewer | 2.1.2 or newer, optional (for the map layers) |

Install it on the server and on every client.

## Building from source

`gradlew build`. The jar is in `build/libs`. `gradlew runGameTestServer` runs the game tests (climate calibration,
local and moving weather, limited storms, wind bands, TFC formulas, weather regions). The game-test sources also add
a dev-only `/ftdebug here|scan|lightning` command to the dev client; it is not in the mod jar. `libs/` holds the TFC GenViewer jar (MIT) to
compile against.

## Branches

`1.21.1` is the only branch so far.

## License

MIT. Made by Travelboy22.
