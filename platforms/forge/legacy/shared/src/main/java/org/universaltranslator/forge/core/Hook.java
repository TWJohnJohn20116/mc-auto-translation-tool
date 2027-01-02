package org.universaltranslator.forge.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/** One call to {@code GameHooks} in a method of the game. */
final class Hook {
    static final String OWNER = "org/universaltranslator/forge/GameHooks";

    /** Writes the call into a method; answers false when it found no place for it. */
    private interface Writer {
        boolean write(ClassNode owner, MethodNode method, Hook hook);
    }

    private final String runtimeName;
    private final String sourceName;
    /** Null where the name is enough to tell the method from the others of its class. */
    private final String descriptor;
    private final String target;
    private final Writer writer;
    /** The method {@link #call} looks for, or null. */
    private String callee;
    /** What the call turned out to look like, for the check of the build. */
    private String targetDescriptor;

    private Hook(String runtimeName, String sourceName, String descriptor, String target, Writer writer) {
        this.runtimeName = runtimeName;
        this.sourceName = sourceName;
        this.descriptor = descriptor;
        this.target = target;
        this.writer = writer;
    }

    /** Exchanges the argument in {@code slot} for what the hook makes of it. */
    static Hook argument(String runtimeName, String sourceName, String descriptor, int slot, String target) {
        return new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            Type type = typeAt(owner, method, slot);
            InsnList code = new InsnList();
            code.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
            code.add(hook.to(type, type));
            code.add(new VarInsnNode(type.getOpcode(Opcodes.ISTORE), slot));
            method.instructions.insert(code);
            return true;
        });
    }

    /** Calls the hook before anything else, with what is in {@code slots}. */
    static Hook start(String runtimeName, String sourceName, String descriptor, String target, int... slots) {
        return new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            method.instructions.insert(hook.with(owner, method, Type.VOID_TYPE, slots));
            return true;
        });
    }

    /** Calls the hook each time the method returns, with what is in {@code slots}. */
    static Hook end(String runtimeName, String sourceName, String descriptor, String target, int... slots) {
        return new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            List<AbstractInsnNode> returns = returns(method);
            for (AbstractInsnNode place : returns) {
                method.instructions.insertBefore(place, hook.with(owner, method, Type.VOID_TYPE, slots));
            }
            return !returns.isEmpty();
        });
    }

    /** Returns what the hook makes of the result. */
    static Hook result(String runtimeName, String sourceName, String descriptor, String target) {
        return new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            Type type = Type.getReturnType(method.desc);
            List<AbstractInsnNode> returns = returns(method);
            for (AbstractInsnNode place : returns) {
                method.instructions.insertBefore(place, hook.to(type, type));
            }
            return !returns.isEmpty();
        });
    }

    /** Leaves the method at once unless the hook agrees. */
    static Hook unless(String runtimeName, String sourceName, String descriptor, String target, int slot) {
        return new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            LabelNode goOn = new LabelNode();
            InsnList code = hook.with(owner, method, Type.BOOLEAN_TYPE, slot);
            code.add(new JumpInsnNode(Opcodes.IFNE, goOn));
            code.add(new InsnNode(Opcodes.RETURN));
            code.add(goOn);
            code.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            // Two frames may not stand at the same place.
            code.add(new InsnNode(Opcodes.NOP));
            method.instructions.insert(code);
            return true;
        });
    }

    /** Calls the hook in place of a static method, with its arguments followed by what is in {@code slots}. */
    static Hook call(String runtimeName, String sourceName, String descriptor, String runtimeCallee,
            String sourceCallee, String target, int... slots) {
        Hook result = new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            for (AbstractInsnNode place : method.instructions.toArray()) {
                if (place.getOpcode() != Opcodes.INVOKESTATIC) {
                    continue;
                }
                MethodInsnNode call = (MethodInsnNode) place;
                if (!call.name.equals(runtimeCallee) && !call.name.equals(sourceCallee)) {
                    continue;
                }
                InsnList code = new InsnList();
                List<Type> arguments = new ArrayList<>();
                for (Type argument : Type.getArgumentTypes(call.desc)) {
                    arguments.add(argument);
                }
                hook.load(owner, method, code, arguments, slots);
                code.add(hook.to(Type.getReturnType(call.desc), arguments.toArray(new Type[0])));
                method.instructions.insertBefore(place, code);
                method.instructions.remove(place);
                return true;
            }
            return false;
        });
        result.callee = runtimeCallee + " " + sourceCallee;
        return result;
    }

    /** Exchanges the first argument each time the method calls one of its own that has the name {@code callee}. */
    static Hook passed(String runtimeName, String sourceName, String descriptor, String callee, String target) {
        return new Hook(runtimeName, sourceName, descriptor, target, (owner, method, hook) -> {
            boolean found = false;
            for (AbstractInsnNode place : method.instructions.toArray()) {
                if (place.getOpcode() != Opcodes.INVOKEVIRTUAL || !((MethodInsnNode) place).name.equals(callee)) {
                    continue;
                }
                Type[] arguments = Type.getArgumentTypes(((MethodInsnNode) place).desc);
                // The ones after it lie on top of it and wait in variables the method does not have.
                int free = method.maxLocals;
                InsnList code = new InsnList();
                InsnList back = new InsnList();
                for (int index = arguments.length - 1; index > 0; index--) {
                    Type argument = arguments[index];
                    code.add(new VarInsnNode(argument.getOpcode(Opcodes.ISTORE), free));
                    back.insert(new VarInsnNode(argument.getOpcode(Opcodes.ILOAD), free));
                    free += argument.getSize();
                }
                code.add(hook.to(arguments[0], arguments[0]));
                code.add(back);
                method.instructions.insertBefore(place, code);
                found = true;
            }
            return found;
        });
    }

    boolean writeInto(ClassNode owner) {
        for (Object candidate : owner.methods) {
            MethodNode method = (MethodNode) candidate;
            if ((method.name.equals(runtimeName) || method.name.equals(sourceName))
                    && (descriptor == null || descriptor.equals(method.desc))) {
                return writer.write(owner, method, this);
            }
        }
        return false;
    }

    String target() {
        return target;
    }

    /** The methods of the game it names, each as Forge runs it and as the sources call it. */
    List<String> names() {
        List<String> names = new ArrayList<>();
        names.add(runtimeName + " " + sourceName);
        if (callee != null) {
            names.add(callee);
        }
        return names;
    }

    /** Null until the hook was written. */
    String targetDescriptor() {
        return targetDescriptor;
    }

    private InsnList with(ClassNode owner, MethodNode method, Type result, int... slots) {
        InsnList code = new InsnList();
        List<Type> arguments = new ArrayList<>();
        load(owner, method, code, arguments, slots);
        code.add(to(result, arguments.toArray(new Type[0])));
        return code;
    }

    private void load(ClassNode owner, MethodNode method, InsnList code, List<Type> arguments, int... slots) {
        for (int slot : slots) {
            Type type = typeAt(owner, method, slot);
            code.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
            arguments.add(type);
        }
    }

    private MethodInsnNode to(Type result, Type... arguments) {
        targetDescriptor = Type.getMethodDescriptor(result, arguments);
        return new MethodInsnNode(Opcodes.INVOKESTATIC, OWNER, target, targetDescriptor, false);
    }

    private static Type typeAt(ClassNode owner, MethodNode method, int slot) {
        int next = 0;
        if ((method.access & Opcodes.ACC_STATIC) == 0) {
            if (slot == 0) {
                return Type.getObjectType(owner.name);
            }
            next = 1;
        }
        for (Type argument : Type.getArgumentTypes(method.desc)) {
            if (next == slot) {
                return argument;
            }
            next += argument.getSize();
        }
        throw new IllegalArgumentException(method.name + method.desc + " has no argument in slot " + slot);
    }

    private static List<AbstractInsnNode> returns(MethodNode method) {
        List<AbstractInsnNode> returns = new ArrayList<>();
        for (AbstractInsnNode place : method.instructions.toArray()) {
            if (place.getOpcode() >= Opcodes.IRETURN && place.getOpcode() <= Opcodes.RETURN) {
                returns.add(place);
            }
        }
        return returns;
    }

    @Override
    public String toString() {
        return target + " in " + sourceName + " (" + runtimeName + ")";
    }
}
