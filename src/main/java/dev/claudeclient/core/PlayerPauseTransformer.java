package dev.claudeclient.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;

/** Makes EntityPlayerSP.onUpdateWalkingPlayer, which sends the movement, do nothing while PlayerPause.paused is set. */
public final class PlayerPauseTransformer implements IClassTransformer {
    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !"net.minecraft.client.entity.EntityPlayerSP".equals(transformedName)) return basicClass;
        ClassNode player = new ClassNode();
        new ClassReader(basicClass).accept(player, 0);
        for (MethodNode method : player.methods) {
            if (!"()V".equals(method.desc) || !isMovementMethod(method.name)) continue;
            LabelNode goOn = new LabelNode();
            InsnList start = new InsnList();
            start.add(new FieldInsnNode(Opcodes.GETSTATIC, "dev/claudeclient/util/PlayerPause", "paused", "Z"));
            start.add(new JumpInsnNode(Opcodes.IFEQ, goOn));
            start.add(new InsnNode(Opcodes.RETURN));
            start.add(goOn);
            start.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(start);
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        player.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isMovementMethod(String name) {
        return "onUpdateWalkingPlayer".equals(name) || "func_175161_p".equals(name) || "p".equals(name);
    }
}
