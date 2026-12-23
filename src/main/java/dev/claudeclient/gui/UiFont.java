package dev.claudeclient.gui;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Smooth system font baked into a texture at twice its size, so letters can sit between pixels. Covers Latin-1. */
public final class UiFont {
    private static final int FIRST = 32, LAST = 255, COLUMNS = 16, PAD = 3, OVERSAMPLE = 2;
    private static final String FAMILY = findFamily();

    /** In pixels on screen, like every size this class takes or returns. */
    final float height;
    private final float[] advance = new float[LAST + 1];
    private final int cellWidth, cellHeight, textureWidth, textureHeight;
    private final DynamicTexture texture;

    UiFont(float pixels, boolean bold) {
        Font font = new Font(FAMILY, bold ? Font.BOLD : Font.PLAIN, 1).deriveFont(pixels * OVERSAMPLE);
        Graphics2D probe = graphics(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), font);
        FontMetrics metrics = probe.getFontMetrics();
        int widest = 0;
        for (int c = FIRST; c <= LAST; c++) {
            advance[c] = font.createGlyphVector(probe.getFontRenderContext(), String.valueOf((char) c)).getGlyphMetrics(0).getAdvance();
            widest = Math.max(widest, (int) Math.ceil(advance[c]));
        }
        probe.dispose();
        int lineHeight = metrics.getAscent() + metrics.getDescent();
        height = lineHeight / (float) OVERSAMPLE;
        cellWidth = widest + PAD * 2;
        cellHeight = lineHeight + PAD * 2;
        textureWidth = cellWidth * COLUMNS;
        textureHeight = cellHeight * ((LAST - FIRST) / COLUMNS + 1);

        BufferedImage image = new BufferedImage(textureWidth, textureHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = graphics(image, font);
        for (int c = FIRST; c <= LAST; c++) {
            int cell = c - FIRST, left = cell % COLUMNS * cellWidth, top = cell / COLUMNS * cellHeight;
            // Some glyphs are taller than their line and would show up under the letters above them.
            graphics.setClip(left, top, cellWidth, cellHeight);
            graphics.drawString(String.valueOf((char) c), left + PAD, top + PAD + metrics.getAscent());
        }
        graphics.dispose();
        texture = new DynamicTexture(image);
        GlStateManager.bindTexture(texture.getGlTextureId());
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }

    private static Graphics2D graphics(BufferedImage image, Font font) {
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.setColor(Color.WHITE);
        graphics.setFont(font);
        return graphics;
    }

    private static String findFamily() {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : new String[]{"Inter", "Segoe UI", "Helvetica Neue", "Noto Sans", "DejaVu Sans"}) {
            if (installed.contains(name)) return name;
        }
        return Font.SANS_SERIF;
    }

    float width(String text) {
        float width = 0;
        for (int i = 0; i < text.length(); i++) width += advance[glyph(text.charAt(i))];
        return width / OVERSAMPLE;
    }

    void draw(String text, int left, int y, int argb) {
        float x = left;
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(texture.getGlTextureId());
        Render2D.color(argb);
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < text.length(); i++) {
            int c = glyph(text.charAt(i)), cell = c - FIRST;
            float u = cell % COLUMNS * cellWidth, v = cell / COLUMNS * cellHeight;
            float cellX = x - PAD / (float) OVERSAMPLE, top = y - PAD / (float) OVERSAMPLE;
            float right = cellX + cellWidth / (float) OVERSAMPLE, bottom = top + cellHeight / (float) OVERSAMPLE;
            vertex(cellX, top, u, v);
            vertex(cellX, bottom, u, v + cellHeight);
            vertex(right, bottom, u + cellWidth, v + cellHeight);
            vertex(right, top, u + cellWidth, v);
            x += advance[c] / OVERSAMPLE;
        }
        GL11.glEnd();
    }

    private void vertex(float x, float y, float u, float v) {
        GL11.glTexCoord2f(u / textureWidth, v / textureHeight);
        GL11.glVertex2f(x, y);
    }

    private static int glyph(char c) {
        return c >= FIRST && c <= LAST ? c : '?';
    }

    void delete() {
        texture.deleteGlTexture();
    }
}
