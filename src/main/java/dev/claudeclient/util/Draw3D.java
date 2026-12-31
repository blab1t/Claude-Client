package dev.claudeclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.List;

/** World overlays that show through walls. Call between {@link #begin} and {@link #end}, in world coordinates. */
public final class Draw3D {
    public static final float LINE_WIDTH = 1.6f;
    private static final RenderManager CAMERA = Minecraft.getMinecraft().getRenderManager();

    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16), PROJECTION = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer RESULT = BufferUtils.createFloatBuffer(3);
    private static final IntBuffer VIEWPORT = BufferUtils.createIntBuffer(16);

    private Draw3D() {}

    public static void begin() {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(LINE_WIDTH);
    }

    public static void end() {
        GL11.glLineWidth(1f);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    /** Bounding box at the position the entity is drawn at this frame. */
    public static AxisAlignedBB box(Entity entity, float partialTicks) {
        // Until its first tick an entity has no last position yet, only zeros, and the box would be far away from it.
        if (entity.ticksExisted == 0) return entity.getEntityBoundingBox();
        double x = (entity.posX - entity.lastTickPosX) * (partialTicks - 1);
        double y = (entity.posY - entity.lastTickPosY) * (partialTicks - 1);
        double z = (entity.posZ - entity.lastTickPosZ) * (partialTicks - 1);
        return entity.getEntityBoundingBox().offset(x, y, z);
    }

    public static void outline(AxisAlignedBB b, int argb) {
        color(argb);
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < 4; i++) {
            double x = (i & 1) == 0 ? b.minX : b.maxX, z = (i & 2) == 0 ? b.minZ : b.maxZ;
            double y = (i & 1) == 0 ? b.minY : b.maxY;
            vertex(x, b.minY, z);
            vertex(x, b.maxY, z);
            vertex(b.minX, y, z);
            vertex(b.maxX, y, z);
            vertex(x, (i & 2) == 0 ? b.minY : b.maxY, b.minZ);
            vertex(x, (i & 2) == 0 ? b.minY : b.maxY, b.maxZ);
        }
        GL11.glEnd();
    }

    public static void fill(AxisAlignedBB box, int argb) {
        for (EnumFacing side : EnumFacing.VALUES) face(box, side, argb);
    }

    public static void face(AxisAlignedBB b, EnumFacing side, int argb) {
        color(argb);
        GL11.glBegin(GL11.GL_QUADS);
        switch (side.getAxis()) {
            case X:
                double x = side == EnumFacing.EAST ? b.maxX : b.minX;
                vertex(x, b.minY, b.minZ);
                vertex(x, b.minY, b.maxZ);
                vertex(x, b.maxY, b.maxZ);
                vertex(x, b.maxY, b.minZ);
                break;
            case Y:
                double y = side == EnumFacing.UP ? b.maxY : b.minY;
                vertex(b.minX, y, b.minZ);
                vertex(b.minX, y, b.maxZ);
                vertex(b.maxX, y, b.maxZ);
                vertex(b.maxX, y, b.minZ);
                break;
            default:
                double z = side == EnumFacing.SOUTH ? b.maxZ : b.minZ;
                vertex(b.minX, b.minY, z);
                vertex(b.maxX, b.minY, z);
                vertex(b.maxX, b.maxY, z);
                vertex(b.minX, b.maxY, z);
        }
        GL11.glEnd();
    }

    public static void line(List<Vec3> points, float width, int argb) {
        color(argb);
        GL11.glLineWidth(width);
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (Vec3 point : points) vertex(point.xCoord, point.yCoord, point.zCoord);
        GL11.glEnd();
        GL11.glLineWidth(LINE_WIDTH);
    }

    /** Text facing the camera that stays readable from far away. */
    public static void label(String text, double x, double y, double z, int argb) {
        double dx = x - CAMERA.viewerPosX, dy = y - CAMERA.viewerPosY, dz = z - CAMERA.viewerPosZ;
        double size = Math.max(0.02, Math.sqrt(dx * dx + dy * dy + dz * dz) * 0.003);
        FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
        GlStateManager.enableTexture2D();
        GlStateManager.pushMatrix();
        GlStateManager.translate(dx, dy, dz);
        GlStateManager.rotate(-CAMERA.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(CAMERA.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-size, -size, size);
        font.drawStringWithShadow(text, -font.getStringWidth(text) / 2f, -font.FONT_HEIGHT, argb);
        GlStateManager.popMatrix();
        GlStateManager.disableTexture2D();
    }

    /** Where a world position is on screen, in GUI coordinates, or null when it is behind the camera. */
    public static float[] project(double x, double y, double z) {
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT);
        if (!GLU.gluProject((float) (x - CAMERA.viewerPosX), (float) (y - CAMERA.viewerPosY), (float) (z - CAMERA.viewerPosZ),
                MODELVIEW, PROJECTION, VIEWPORT, RESULT) || RESULT.get(2) > 1) return null;
        Minecraft mc = Minecraft.getMinecraft();
        int factor = new ScaledResolution(mc).getScaleFactor();
        return new float[]{RESULT.get(0) / factor, (mc.displayHeight - RESULT.get(1)) / factor};
    }

    private static void vertex(double x, double y, double z) {
        GL11.glVertex3d(x - CAMERA.viewerPosX, y - CAMERA.viewerPosY, z - CAMERA.viewerPosZ);
    }

    private static void color(int argb) {
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
    }
}
