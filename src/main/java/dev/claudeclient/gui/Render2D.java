package dev.claudeclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Smooth shapes and text for the GUI. Positions are in "units", which grow with the window size and do not
 * depend on Minecraft's GUI scale setting.
 */
final class Render2D {
    private static final String VERTEX = "#version 120\n"
            + "void main() { gl_Position = ftransform(); gl_TexCoord[0] = gl_MultiTexCoord0; }";
    /** Distance to a rounded rectangle, turned into a soft edge. */
    private static final String FRAGMENT = "#version 120\n"
            + "uniform vec2 size; uniform float radius; uniform float soft; uniform vec4 color;\n"
            + "void main() {\n"
            + "  vec2 q = abs(gl_TexCoord[0].st) - size + vec2(radius);\n"
            + "  float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;\n"
            + "  gl_FragColor = vec4(color.rgb, color.a * (1.0 - smoothstep(-soft, soft, d)));\n"
            + "}";

    /** Pixels per unit. */
    float scale;
    /** Seconds since the last frame, for animations. */
    float delta;
    UiFont regular, small, title;

    private long lastFrame;
    private int program, uSize, uRadius, uSoft, uColor;
    private final Deque<int[]> clips = new ArrayDeque<>();

    /** Fits the default panels next to each other in the current window. */
    void updateScale() {
        Minecraft mc = Minecraft.getMinecraft();
        float wanted = Math.max(0.8f, Math.min(mc.displayWidth / 960f, mc.displayHeight / 600f));
        if (wanted != scale) {
            scale = wanted;
            if (regular != null) {
                regular.delete();
                small.delete();
                title.delete();
            }
            regular = new UiFont(13 * scale, false);
            small = new UiFont(11 * scale, false);
            title = new UiFont(14 * scale, true);
        }
    }

    void begin() {
        updateScale();
        if (program == 0) createProgram();
        long now = System.nanoTime();
        delta = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        float toPixels = 1f / new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
        GlStateManager.pushMatrix();
        GlStateManager.scale(toPixels, toPixels, 1f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
    }

    void end() {
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    void rect(float x, float y, float width, float height, float radius, int argb) {
        shape(x, y, width, height, radius, 0.7f, argb);
    }

    void shadow(float x, float y, float width, float height, float radius, float blur, int argb) {
        shape(x, y, width, height, radius + blur / 2, blur * scale, argb);
    }

    private void shape(float x, float y, float width, float height, float radius, float soft, int argb) {
        float halfWidth = width * scale / 2, halfHeight = height * scale / 2;
        if (halfWidth <= 0 || halfHeight <= 0) return;
        float centerX = x * scale + halfWidth, centerY = y * scale + halfHeight;
        GL20.glUseProgram(program);
        GL20.glUniform2f(uSize, halfWidth, halfHeight);
        GL20.glUniform1f(uRadius, Math.min(radius * scale, Math.min(halfWidth, halfHeight)));
        GL20.glUniform1f(uSoft, soft);
        GL20.glUniform4f(uColor, (argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        float w = halfWidth + soft, h = halfHeight + soft;
        GL11.glBegin(GL11.GL_QUADS);
        corner(centerX, centerY, -w, -h);
        corner(centerX, centerY, -w, h);
        corner(centerX, centerY, w, h);
        corner(centerX, centerY, w, -h);
        GL11.glEnd();
        GL20.glUseProgram(0);
    }

    private static void corner(float centerX, float centerY, float dx, float dy) {
        GL11.glTexCoord2f(dx, dy);
        GL11.glVertex2f(centerX + dx, centerY + dy);
    }

    /** Draws text vertically centered on centerY. */
    void text(UiFont font, String text, float x, float centerY, int argb) {
        font.draw(text, Math.round(x * scale), Math.round(centerY * scale - font.height / 2f), argb);
    }

    void textRight(UiFont font, String text, float right, float centerY, int argb) {
        text(font, text, right - width(font, text), centerY, argb);
    }

    float width(UiFont font, String text) {
        return font.width(text) / scale;
    }

    /** Limits drawing to an area, inside any area already set. Pair with {@link #unclip}. */
    void clip(float x, float y, float width, float height) {
        int left = Math.round(x * scale), top = Math.round(y * scale);
        int right = Math.round((x + width) * scale), bottom = Math.round((y + height) * scale);
        if (!clips.isEmpty()) {
            int[] outer = clips.peek();
            left = Math.max(left, outer[0]);
            top = Math.max(top, outer[1]);
            right = Math.min(right, outer[2]);
            bottom = Math.min(bottom, outer[3]);
        }
        clips.push(new int[]{left, top, Math.max(left, right), Math.max(top, bottom)});
        applyClip();
    }

    void unclip() {
        clips.pop();
        applyClip();
    }

    private void applyClip() {
        if (clips.isEmpty()) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        int[] c = clips.peek();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(c[0], Minecraft.getMinecraft().displayHeight - c[3], c[2] - c[0], c[3] - c[1]);
    }

    /** Moves an animated value towards its target, equally fast at any frame rate. */
    float approach(float value, float target) {
        float next = value + (target - value) * (1f - (float) Math.exp(-delta * 16));
        return Math.abs(target - next) < 0.002f ? target : next;
    }

    static void color(int argb) {
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
    }

    private void createProgram() {
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, compile(GL20.GL_VERTEX_SHADER, VERTEX));
        GL20.glAttachShader(program, compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT));
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            throw new IllegalStateException("GUI shader: " + GL20.glGetProgramInfoLog(program, 1024));
        }
        uSize = GL20.glGetUniformLocation(program, "size");
        uRadius = GL20.glGetUniformLocation(program, "radius");
        uSoft = GL20.glGetUniformLocation(program, "soft");
        uColor = GL20.glGetUniformLocation(program, "color");
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            throw new IllegalStateException("GUI shader: " + GL20.glGetShaderInfoLog(shader, 1024));
        }
        return shader;
    }
}
