package dev.claudeclient.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Makes the filter in EntityRenderer.getMouseOver, a small class of its own, ask Crosshair.canHit about each entity. */
public final class CrosshairTransformer implements IClassTransformer {
    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        // OptiFine may number the inner classes differently.
        if (basicClass == null || !transformedName.startsWith("net.minecraft.client.renderer.EntityRenderer$")) return basicClass;
        ClassNode filter = new ClassNode();
        new ClassReader(basicClass).accept(filter, 0);
        boolean changed = false;
        for (MethodNode method : filter.methods) {
            // Only "apply" in a dev game, so the name does not help. The one that takes an Object just calls the other one.
            if (!method.desc.matches("\\(L[^;]+;\\)Z") || method.desc.equals("(Ljava/lang/Object;)Z")) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction.getOpcode() != Opcodes.IRETURN) continue;
                InsnList ask = new InsnList();
                ask.add(new VarInsnNode(Opcodes.ALOAD, 1));
                ask.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/claudeclient/util/Crosshair", "canHit",
                        "(Z" + method.desc.substring(1), false));
                method.instructions.insertBefore(instruction, ask);
                changed = true;
            }
        }
        if (!changed) return basicClass;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        filter.accept(writer);
        return writer.toByteArray();
    }
}
