package dev.travelboy.firmatempestas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.dries007.tfc.util.climate.OverworldClimateModel;

/** The world's climate seed. TFC sends the whole model to clients, so server and clients share it. */
@Mixin(value = OverworldClimateModel.class, remap = false)
public interface OverworldClimateModelAccessor {
    @Accessor("climateSeed")
    long firmatempestas$climateSeed();
}
