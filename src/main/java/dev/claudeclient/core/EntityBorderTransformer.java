package dev.claudeclient.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Makes Entity.getCollisionBorderSize, the border around an entity in which clicks still count, ask Crosshair.border. */
public final class EntityBorderTransformer implements IClassTransformer {
    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !transformedName.equals("net.minecraft.entity.Entity")) return basicClass;
        ClassNode entity = new ClassNode();
        new ClassReader(basicClass).accept(entity, 0);
        boolean changed = false;
        for (MethodNode method : entity.methods) {
            if (!method.desc.equals("()F")) continue;
            // The name differs outside a dev game. It is the only one that does nothing but return 0.1.
            AbstractInsnNode value = next(method.instructions.getFirst()), end = value == null ? null : next(value.getNext());
            if (!(value instanceof LdcInsnNode) || !Float.valueOf(0.1f).equals(((LdcInsnNode) value).cst) || end == null || end.getOpcode() != Opcodes.FRETURN) continue;
            InsnList ask = new InsnList();
            ask.add(new VarInsnNode(Opcodes.ALOAD, 0));
            ask.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/claudeclient/util/Crosshair", "border", "(FL" + entity.name + ";)F", false));
            method.instructions.insertBefore(end, ask);
            changed = true;
        }
        if (!changed) return basicClass;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        entity.accept(writer);
        return writer.toByteArray();
    }

    /** Skips labels and line numbers. */
    private static AbstractInsnNode next(AbstractInsnNode from) {
        while (from != null && from.getOpcode() < 0) from = from.getNext();
        return from;
    }
}
