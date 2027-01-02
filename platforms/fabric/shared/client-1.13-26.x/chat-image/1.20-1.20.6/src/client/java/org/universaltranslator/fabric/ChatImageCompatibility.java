package org.universaltranslator.fabric;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.universaltranslator.core.DebugLog;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Normalizes translatable chat arguments before ChatImage 1.4.7 inspects them.
 *
 * <p>ChatImage assumes every argument of a translatable component is another
 * {@link Component}. Vanilla and ChatPatches legitimately retain plain strings in
 * that array, so restoring a large chat history otherwise throws and logs once
 * per message on the render thread. Converting those values to literal text is
 * display-equivalent for Minecraft's translatable chat placeholders.</p>
 */
public final class ChatImageCompatibility {
    private static final int MAX_COMPONENT_DEPTH = 64;
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private ChatImageCompatibility() {
    }

    public static Component normalizeArguments(Component message) {
        if (message == null || !LoadedMods.CHAT_IMAGE) {
            return message;
        }
        Normalization normalized = normalize(
                message, new IdentityHashMap<Component, Normalization>(), 0);
        if (normalized.replacements > 0 && REPORTED.compareAndSet(false, true)) {
            // Once per session, through DebugLog so the debug-log switch controls it and the line is
            // stamped like every other tool line. A bare System.out.println bypassed both.
            DebugLog.global().log("chatimage", "compatibility", "normalized");
        }
        return normalized.text;
    }

    private static Normalization normalize(
            Component message,
            IdentityHashMap<Component, Normalization> memoized,
            int depth
    ) {
        if (message == null || depth > MAX_COMPONENT_DEPTH) {
            return new Normalization(message, 0);
        }
        Normalization cached = memoized.get(message);
        if (cached != null) {
            return cached == Normalization.IN_PROGRESS
                    ? new Normalization(message, 0) : cached;
        }
        memoized.put(message, Normalization.IN_PROGRESS);

        int replacements = 0;
        boolean contentChanged = false;
        Object[] normalizedArguments = null;
        if (message.getContents() instanceof TranslatableContents) {
            Object[] arguments = ((TranslatableContents) message.getContents()).getArgs();
            normalizedArguments = arguments.clone();
            for (int index = 0; index < arguments.length; index++) {
                Object argument = arguments[index];
                if (argument instanceof Component) {
                    Normalization normalized = normalize(
                            (Component) argument, memoized, depth + 1);
                    normalizedArguments[index] = normalized.text;
                    replacements += normalized.replacements;
                    contentChanged |= normalized.text != argument;
                } else {
                    String literal = argument instanceof FormattedText
                            ? ((FormattedText) argument).getString()
                            : argument == null ? "" : String.valueOf(argument);
                    normalizedArguments[index] = Component.literal(literal);
                    replacements++;
                    contentChanged = true;
                }
            }
        }

        List<Component> normalizedSiblings = new ArrayList<Component>(message.getSiblings().size());
        boolean siblingsChanged = false;
        for (Component sibling : message.getSiblings()) {
            Normalization normalized = normalize(sibling, memoized, depth + 1);
            normalizedSiblings.add(normalized.text);
            replacements += normalized.replacements;
            siblingsChanged |= normalized.text != sibling;
        }
        if (!contentChanged && !siblingsChanged) {
            Normalization unchanged = new Normalization(message, replacements);
            memoized.put(message, unchanged);
            return unchanged;
        }

        MutableComponent replacement;
        if (contentChanged) {
            TranslatableContents content =
                    (TranslatableContents) message.getContents();
            replacement = content.getFallback() == null
                    ? Component.translatable(content.getKey(), normalizedArguments)
                    : Component.translatableWithFallback(
                            content.getKey(), content.getFallback(), normalizedArguments);
        } else {
            replacement = message.plainCopy();
        }
        replacement.setStyle(message.getStyle());
        for (Component sibling : normalizedSiblings) {
            replacement.append(sibling);
        }
        Normalization result = new Normalization(replacement, replacements);
        memoized.put(message, result);
        return result;
    }

    private static final class LoadedMods {
        private static final boolean CHAT_IMAGE =
                FabricLoader.getInstance().isModLoaded("chatimage");
    }

    private static final class Normalization {
        private static final Normalization IN_PROGRESS =
                new Normalization(null, 0);

        private final Component text;
        private final int replacements;

        private Normalization(Component text, int replacements) {
            this.text = text;
            this.replacements = replacements;
        }
    }
}
