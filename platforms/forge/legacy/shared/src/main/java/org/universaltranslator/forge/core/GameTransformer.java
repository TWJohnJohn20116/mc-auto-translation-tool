package org.universaltranslator.forge.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Has the game call {@code GameHooks}, which the mixins do on every other loader.
 *
 * <p>Each line names the method as Forge runs it and as the sources here call it, then the hook. The build runs all
 * of them over the classes of the game and fails when one finds nothing. {@code OwnHooks} has the ones only one
 * version of the game needs.
 */
public final class GameTransformer implements IClassTransformer {
    private static final Logger LOGGER = LogManager.getLogger("universal_translator");
    private static final String LANGUAGE_MENU = "org/universaltranslator/fabric/LanguageMenu";
    private static final String LANGUAGE_SCREEN = "net.minecraft.client.gui.screens.LanguageSelectScreen";
    private static final String DRAW_STRING = "(Ljava/lang/String;FFIZ)I";
    private static final String DRAW_SCREEN = "(IIF)V";
    private static final String ADD_MESSAGE = "(Lnet/minecraft/network/chat/Component;IIZ)V";

    /** By the name of the class. */
    static final Map<String, List<Hook>> HOOKS = new LinkedHashMap<>();

    static {
        on("net.minecraft.client.gui.Font",
                Hook.argument("func_175065_a", "drawInternal", DRAW_STRING, 1, "translate"),
                Hook.argument("func_175065_a", "drawInternal", DRAW_STRING, 4, "inkText"),
                Hook.argument("func_175065_a", "drawInternal", DRAW_STRING, 5, "dropShadow"),
                Hook.argument("func_78274_b", "drawAligned", "(Ljava/lang/String;IIIIZ)I", 1, "translate"),
                Hook.argument("func_78256_a", "width", "(Ljava/lang/String;)I", 1, "translate"));
        on("net.minecraft.client.gui.GuiComponent",
                Hook.argument("func_73734_a", "fill", "(IIIII)V", 4, "inkCursor"));
        on("net.minecraft.client.gui.Gui",
                Hook.start("func_180475_a", "displayScoreboardSidebar", null, "enterScoreboard"),
                Hook.end("func_180475_a", "displayScoreboardSidebar", null, "leave"));
        // Forge draws these two itself, in methods only it has.
        on("net.minecraftforge.client.GuiIngameForge",
                Hook.start("renderTitle", "renderTitle", DRAW_SCREEN, "enterTitle"),
                Hook.end("renderTitle", "renderTitle", DRAW_SCREEN, "leave"),
                Hook.start("renderRecordOverlay", "renderRecordOverlay", DRAW_SCREEN, "enterActionBar"),
                Hook.end("renderRecordOverlay", "renderRecordOverlay", DRAW_SCREEN, "leave"));
        on("net.minecraft.client.gui.components.PlayerTabOverlay",
                Hook.start("func_175249_a", "render", null, "enterPlayerList"),
                Hook.end("func_175249_a", "render", null, "leave"));
        on("net.minecraft.client.gui.components.ChatComponent",
                Hook.start("func_146230_a", "render", "(I)V", "enterChat", 0),
                Hook.end("func_146230_a", "render", "(I)V", "leaveInput"),
                Hook.call("func_146237_a", "addMessage", ADD_MESSAGE,
                        "func_178908_a", "wrapComponents", "wrapMessage", 1, 2),
                // Looks for the word under the pointer by measuring one after the other.
                Hook.start("func_146236_a", "getClickedComponentAt", null, "enterInput"),
                Hook.end("func_146236_a", "getClickedComponentAt", null, "leaveInput"));
        on("net.minecraft.client.gui.components.ComponentRenderUtils",
                Hook.start("func_178908_a", "wrapComponents", null, "enterInput"),
                Hook.end("func_178908_a", "wrapComponents", null, "leaveInput"));
        on("net.minecraft.client.gui.components.EditBox",
                Hook.start("func_146194_f", "renderButton", "()V", "enterInput"),
                Hook.end("func_146194_f", "renderButton", "()V", "leaveInput"));
        on("net.minecraft.client.gui.screens.inventory.SignEditScreen",
                Hook.start("func_73863_a", "render", DRAW_SCREEN, "enterInput"),
                Hook.end("func_73863_a", "render", DRAW_SCREEN, "leaveInput"));
        on("net.minecraft.client.gui.screens.inventory.BookEditScreen",
                Hook.start("func_73863_a", "render", DRAW_SCREEN, "enterBook", 0),
                Hook.end("func_73863_a", "render", DRAW_SCREEN, "leaveBook", 0),
                Hook.call("func_73863_a", "render", DRAW_SCREEN,
                        "func_178908_a", "wrapComponents", "wrapPage"),
                // Looks for the word under the pointer by measuring one after the other.
                Hook.start("func_175385_b", "getClickedComponentAt", null, "enterInput"),
                Hook.end("func_175385_b", "getClickedComponentAt", null, "leaveInput"));
        on("net.minecraft.client.gui.screens.TitleScreen",
                Hook.start("func_73863_a", "render", DRAW_SCREEN, "keepSplash", 0));
        on("net.minecraft.client.resources.language.Locale",
                Hook.end("func_135022_a", "loadFrom", null, "readGameTexts", 1, 2));
        on("net.minecraft.client.player.LocalPlayer",
                Hook.unless("func_71165_d", "chat", "(Ljava/lang/String;)V", "allowsToSend", 1));
        // Only gets an interface.
        on(LANGUAGE_SCREEN);
        OwnHooks.add();
    }

    static void on(String className, Hook... hooks) {
        HOOKS.computeIfAbsent(className, missing -> new ArrayList<>()).addAll(Arrays.asList(hooks));
    }

    @Override
    public byte[] transform(String name, String transformedName, byte[] original) {
        if (original == null || !HOOKS.containsKey(transformedName)) {
            return original;
        }
        try {
            ClassNode node = read(original);
            for (Hook missing : apply(transformedName, node)) {
                LOGGER.error("{} has no place for {}; some texts will not be translated", transformedName, missing);
            }
            return write(node);
        } catch (RuntimeException failure) {
            LOGGER.error("Could not change {}; some texts will not be translated", transformedName, failure);
            return original;
        }
    }

    static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    static byte[] write(ClassNode node) {
        // The hooks only add frames that say nothing has changed, so the ones of the game stay right.
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Writes the hooks into the class and returns the ones that found no place. */
    static List<Hook> apply(String className, ClassNode node) {
        List<Hook> missing = new ArrayList<>();
        for (Hook hook : HOOKS.get(className)) {
            if (!hook.writeInto(node)) {
                missing.add(hook);
            }
        }
        if (LANGUAGE_SCREEN.equals(className)) {
            node.interfaces.add(LANGUAGE_MENU);
        }
        return missing;
    }
}
