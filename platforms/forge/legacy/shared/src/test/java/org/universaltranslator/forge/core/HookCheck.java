package org.universaltranslator.forge.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Runs {@link GameTransformer} over the classes of the game and fails when a hook finds no place. */
public final class HookCheck {
    private HookCheck() {
    }

    /** @param arguments the path of names.tiny */
    public static void main(String[] arguments) throws IOException {
        List<String> problems = new ArrayList<>();
        Set<String> targets = new HashSet<>();
        for (Object candidate : GameTransformer.read(bytes(Hook.OWNER)).methods) {
            MethodNode method = (MethodNode) candidate;
            int wanted = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
            if ((method.access & wanted) == wanted) {
                targets.add(method.name + method.desc);
            }
        }
        // The classes here have the names of the sources; the game runs with the others.
        Set<String> names = new HashSet<>();
        for (String line : Files.readAllLines(Paths.get(arguments[0]), StandardCharsets.UTF_8)) {
            String[] parts = line.split("\t");
            if (parts.length == 6) {
                names.add(parts[4] + " " + parts[5]);
            }
        }
        int written = 0;
        for (Map.Entry<String, List<Hook>> entry : GameTransformer.HOOKS.entrySet()) {
            String className = entry.getKey();
            ClassNode node = GameTransformer.read(bytes(className.replace('.', '/')));
            for (Hook missing : GameTransformer.apply(className, node)) {
                problems.add(className + " has no place for " + missing);
            }
            for (Hook hook : entry.getValue()) {
                if (hook.targetDescriptor() != null && !targets.contains(hook.target() + hook.targetDescriptor())) {
                    problems.add("GameHooks has no " + hook.target() + hook.targetDescriptor());
                }
                for (String pair : hook.names()) {
                    if (pair.startsWith("func_") && !names.contains(pair)) {
                        problems.add("names.tiny does not list " + pair);
                    }
                }
                written++;
            }
            verify(className, GameTransformer.read(GameTransformer.write(node)), problems);
        }
        for (String problem : problems) {
            System.err.println(problem);
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException(problems.size() + " hooks do not fit the game");
        }
        System.out.println("All " + written + " hooks found their place in "
                + GameTransformer.HOOKS.size() + " classes");
    }

    private static void verify(String className, ClassNode node, List<String> problems) {
        for (Object candidate : node.methods) {
            MethodNode method = (MethodNode) candidate;
            try {
                new Analyzer<BasicValue>(new BasicVerifier()).analyze(node.name, method);
            } catch (AnalyzerException broken) {
                problems.add(className + "." + method.name + ": " + broken.getMessage());
            }
        }
    }

    private static byte[] bytes(String className) throws IOException {
        try (InputStream input = HookCheck.class.getResourceAsStream("/" + className + ".class")) {
            if (input == null) {
                throw new IllegalStateException(className + " is not on the class path");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int read = input.read(buffer); read >= 0; read = input.read(buffer)) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }
}
