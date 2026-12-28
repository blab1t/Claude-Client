package dev.claudeclient.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Replaces the vanilla hurt-camera multiplier with a runtime-controlled value. */
public final class HurtCameraTransformer implements IClassTransformer {
    private static final String ENTITY_RENDERER = "net.minecraft.client.renderer.EntityRenderer";
    private static final String NO_HURT_CAM = "dev/claudeclient/module/impl/NoHurtCam";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !isEntityRenderer(name) && !isEntityRenderer(transformedName)) return basicClass;

        ClassNode renderer = new ClassNode();
        new ClassReader(basicClass).accept(renderer, 0);
        int replacements = 0;
        for (MethodNode method : renderer.methods) {
            if (!"(F)V".equals(method.desc) || !isHurtCameraMethod(method.name)) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof LdcInsnNode)) continue;
                Object value = ((LdcInsnNode) instruction).cst;
                if (!(value instanceof Float) || Float.compare((Float) value, 14.0f) != 0) continue;
                method.instructions.insert(instruction, new MethodInsnNode(Opcodes.INVOKESTATIC, NO_HURT_CAM,
                        "cameraRoll", "(F)F", false));
                replacements++;
            }
        }
        if (replacements != 1) return basicClass;

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        renderer.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isEntityRenderer(String name) {
        return ENTITY_RENDERER.equals(name) || "bfk".equals(name);
    }

    private static boolean isHurtCameraMethod(String name) {
        return "hurtCameraEffect".equals(name) || "func_78482_e".equals(name) || "d".equals(name);
    }
}
