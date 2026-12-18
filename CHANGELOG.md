# Changelog

## 1.0.1 (Minecraft 1.21.1, NeoForge)

- Fix: translucent blue rectangles in rain and snow in some modpacks. TFC draws rain without resetting the blend
  function, and another renderer can leave a sampler object or mipmapped filtering on the rain texture. Each of TFC's
  rain and snow draws now gets the vanilla blend function, no sampler object and non-mipmapped filtering. The GL state
  found is logged once per distinct state. Client config `rendering.rainRenderFix` (default true) turns it off.

## 1.0.0 (Minecraft 1.21.1, NeoForge)

- First release: local weather for TerraFirmaCraft, a server and a client config, and the GenViewer Weather Regions
  and Weather Radar layers. See the README.
