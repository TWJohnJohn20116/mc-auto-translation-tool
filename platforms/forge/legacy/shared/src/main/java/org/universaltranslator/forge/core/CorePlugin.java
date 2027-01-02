package org.universaltranslator.forge.core;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

/** Registers {@link GameTransformer}. */
@IFMLLoadingPlugin.Name("MC Auto Translation Tool Core")
@IFMLLoadingPlugin.MCVersion(OwnHooks.MINECRAFT)
// After 1000 Forge has given the classes of the game their names, which is how GameTransformer finds the methods.
@IFMLLoadingPlugin.SortingIndex(1001)
@IFMLLoadingPlugin.TransformerExclusions("org.universaltranslator.forge.core")
public final class CorePlugin implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() {
        return new String[] {GameTransformer.class.getName()};
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
