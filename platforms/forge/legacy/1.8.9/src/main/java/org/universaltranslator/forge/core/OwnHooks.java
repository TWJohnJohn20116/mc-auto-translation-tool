package org.universaltranslator.forge.core;

/** The hooks of {@link GameTransformer} for Minecraft 1.8.9 alone. */
final class OwnHooks {
    static final String MINECRAFT = "1.8.9";

    private OwnHooks() {
    }

    static void add() {
        GameTransformer.on("net.minecraft.client.gui.Gui",
                Hook.start("func_73828_d", "renderBossBars", "()V", "enterBossBar"),
                Hook.end("func_73828_d", "renderBossBars", "()V", "leave"));
        // The method that draws the tooltip of an item also makes its lines. What it calls belongs to Forge.
        GameTransformer.on("net.minecraft.client.gui.screens.Screen",
                Hook.passed("func_146285_a", "renderTooltip", "(Lnet/minecraft/world/item/ItemStack;II)V",
                        "drawHoveringText", "translateTooltip"));
    }
}
