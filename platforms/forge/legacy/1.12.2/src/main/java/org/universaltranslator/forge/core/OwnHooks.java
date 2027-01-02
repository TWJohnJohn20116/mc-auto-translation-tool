package org.universaltranslator.forge.core;

/** The hooks of {@link GameTransformer} for Minecraft 1.12.2 alone. */
final class OwnHooks {
    static final String MINECRAFT = "1.12.2";

    private OwnHooks() {
    }

    static void add() {
        GameTransformer.on("net.minecraft.client.gui.components.BossHealthOverlay",
                Hook.start("func_184051_a", "render", "()V", "enterBossBar"),
                Hook.end("func_184051_a", "render", "()V", "leave"));
        GameTransformer.on("net.minecraft.client.gui.screens.Screen",
                Hook.result("func_191927_a", "getTooltipFromItem", null, "translateTooltip"));
    }
}
