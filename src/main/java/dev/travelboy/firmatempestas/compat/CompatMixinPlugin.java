package dev.travelboy.firmatempestas.compat;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.neoforged.fml.loading.LoadingModList;

/**
 * Mixins into other mods apply only when that mod is installed: those under {@code compat.genviewer} need TFC GenViewer,
 * those under {@code compat.sodium} need Sodium. The mod works without either.
 */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
    private boolean genViewer, sodium;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        genViewer = mods != null && mods.getModFileById("tfcgenviewer") != null;
        sodium = mods != null && mods.getModFileById("sodium") != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".compat.genviewer.")) {
            return genViewer;
        }
        if (mixinClassName.contains(".compat.sodium.")) {
            return sodium;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
