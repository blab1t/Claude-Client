package dev.claudeclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Smooth shapes and text for the GUI. Positions are in "units", which grow with the window size and do not
 * depend on Minecraft's GUI scale setting. Draw between {@link #begin} and {@link #end}.
 */
public final class Render2D {
    /** For modules that draw on the game screen. */
    public static final Render2D OVERLAY = new Render2D();

    private static final String VERTEX = "#version 120\n"
            + "void main() { gl_Position = ftransform(); gl_TexCoord[0] = gl_MultiTexCoord0; gl_FrontColor = gl_Color; }";
    /** Distance to a rounded rectangle, turned into a soft edge. */
    private static final String FRAGMENT = "#version 120\n"
            + "uniform vec2 size; uniform float radius; uniform float soft;\n"
            + "void main() {\n"
            + "  vec2 q = abs(gl_TexCoord[0].st) - size + vec2(radius);\n"
            + "  float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;\n"
            + "  gl_FragColor = vec4(gl_Color.rgb, gl_Color.a * (1.0 - smoothstep(-soft, soft, d)));\n"
            + "}";

    /** Pixels per unit. */
    float scale;
    /** Seconds since the last frame, for animations. */
    float delta;
    /** Extra size on top of the window's. Changing it is slow, because the fonts are drawn again. */
    public float zoom = 1;
    public UiFont regular, small, title;

    private static int program, uSize, uRadius, uSoft;
    private long lastFrame;
    private final Deque<int[]> clips = new ArrayDeque<>();

    /** Fits the default panels next to each other in the current window. */
    void updateScale() {
        Minecraft mc = Minecraft.getMinecraft();
        float wanted = Math.max(0.8f, Math.min(mc.displayWidth / 960f, mc.displayHeight / 600f)) * zoom;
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

    public void begin() {
        Theme.update();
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
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    public void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    public float screenWidth() {
        return Minecraft.getMinecraft().displayWidth / scale;
    }

    /** Pixels in the current window per unit used by this renderer. */
    public float pixelScale() {
        return scale;
    }

    public float screenHeight() {
        return Minecraft.getMinecraft().displayHeight / scale;
    }

    /** Rounds a length to whole pixels, for things that have to fit together without a seam. */
    public float pixels(float length) {
        return Math.round(length * scale) / scale;
    }

    public void rect(float x, float y, float width, float height, float radius, int argb) {
        shape(x, y, width, height, radius, 0.7f, argb, argb, argb);
    }

    void shadow(float x, float y, float width, float height, float radius, float blur, int argb) {
        shape(x, y, width, height, radius + blur / 2, blur * scale, argb, argb, argb);
    }

    /** Changes from one color at the left to another at the right. Hard edges, so several fit next to each other. */
    void gradientRight(float x, float y, float width, float height, float radius, int left, int right) {
        shape(x, y, width, height, radius, 0.01f, left, right, left);
    }

    void gradientDown(float x, float y, float width, float height, float radius, int top, int bottom) {
        shape(x, y, width, height, radius, 0.01f, top, top, bottom);
    }

    /** Colors for the top left, top right and bottom left corner. The last one follows from them. */
    private void shape(float x, float y, float width, float height, float radius, float soft, int topLeft, int topRight, int bottomLeft) {
        float halfWidth = width * scale / 2, halfHeight = height * scale / 2;
        if (halfWidth <= 0 || halfHeight <= 0) return;
        float centerX = x * scale + halfWidth, centerY = y * scale + halfHeight;
        GL20.glUseProgram(program);
        GL20.glUniform2f(uSize, halfWidth, halfHeight);
        GL20.glUniform1f(uRadius, Math.min(radius * scale, Math.min(halfWidth, halfHeight)));
        GL20.glUniform1f(uSoft, soft);
        float w = halfWidth + soft, h = halfHeight + soft;
        GL11.glBegin(GL11.GL_QUADS);
        corner(centerX, centerY, -w, -h, topLeft);
        corner(centerX, centerY, -w, h, bottomLeft);
        corner(centerX, centerY, w, h, topLeft == topRight ? bottomLeft : topRight);
        corner(centerX, centerY, w, -h, topRight);
        GL11.glEnd();
        GL20.glUseProgram(0);
    }

    private static void corner(float centerX, float centerY, float dx, float dy, int argb) {
        color(argb);
        GL11.glTexCoord2f(dx, dy);
        GL11.glVertex2f(centerX + dx, centerY + dy);
    }

    /** A shape around a point, turned clockwise. Points are x, y pairs; the first one has to see all others. */
    public void polygon(float[] points, float x, float y, float size, float degrees, int fill, int edge) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x * scale, y * scale, 0);
        GlStateManager.rotate(degrees, 0, 0, 1);
        GlStateManager.scale(size * scale, size * scale, 1);
        GlStateManager.disableTexture2D();
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(1.2f * scale);
        for (int mode : new int[]{GL11.GL_TRIANGLE_FAN, GL11.GL_LINE_LOOP}) {
            color(mode == GL11.GL_LINE_LOOP ? edge : fill);
            GL11.glBegin(mode);
            for (int i = 0; i < points.length; i += 2) GL11.glVertex2f(points[i], points[i + 1]);
            GL11.glEnd();
        }
        GL11.glLineWidth(1);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.popMatrix();
    }

    /** A rounded label with a colored dot. Align 0 puts x at its left edge, 0.5 in the middle, 1 at its right edge. */
    public void pill(String text, float x, float centerY, float align, int dot) {
        float width = width(small, text) + 34, left = x - width * align;
        rect(left, centerY - 13, width, 26, 13, Theme.WINDOW);
        rect(left + 11, centerY - 3.5f, 7, 7, 3.5f, dot);
        text(small, text, left + 23, centerY, Theme.TEXT);
    }

    /** Centered text without a background, readable on anything. */
    public void shadowText(UiFont font, String text, float centerX, float centerY, int argb) {
        float left = centerX - width(font, text) / 2;
        text(font, text, left + 1, centerY + 1, Theme.fade(0xB0000000, (argb >>> 24) / 255f));
        text(font, text, left, centerY, argb);
    }

    /** Draws text vertically centered on centerY. */
    public void text(UiFont font, String text, float x, float centerY, int argb) {
        font.draw(text, Math.round(x * scale), Math.round(centerY * scale - font.height / 2f), argb);
    }

    void textRight(UiFont font, String text, float right, float centerY, int argb) {
        text(font, text, right - width(font, text), centerY, argb);
    }

    public float width(UiFont font, String text) {
        return font.width(text) / scale;
    }

    /** Cuts text that is too wide. */
    String fit(UiFont font, String text, float width) {
        if (width(font, text) <= width) return text;
        int length = text.length();
        while (length > 0 && width(font, text.substring(0, length) + "..") > width) length--;
        return text.substring(0, length).trim() + "..";
    }

    List<String> wrap(UiFont font, String text, float width) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && width(font, longer) > width) {
                lines.add(line);
                line = word;
            } else {
                line = longer;
            }
        }
        lines.add(line);
        return lines;
    }

    /** Limits drawing to an area, inside any area already set. Pair with {@link #unclip}. */
    public void clip(float x, float y, float width, float height) {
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

    public void unclip() {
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
    public float approach(float value, float target) {
        float next = value + (target - value) * (1f - (float) Math.exp(-delta * 16));
        return Math.abs(target - next) < 0.002f ? target : next;
    }

    static void color(int argb) {
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
    }

    private static void createProgram() {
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
