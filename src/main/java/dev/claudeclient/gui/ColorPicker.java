package dev.claudeclient.gui;

import dev.claudeclient.setting.ColorSetting;

import java.awt.Color;

/** Shows a color. Click it to open quick colors, a square for the shade and a bar for the hue. */
final class ColorPicker extends SettingWidgets.Line {
    private static final float QUICK = 20, SQUARE = 64, GAP = 7, BAR = 9;
    private static final float OPEN = QUICK + SQUARE + GAP + BAR + GAP;

    private final ColorSetting setting;
    private boolean open, onBar;
    private float shown;
    /** Kept apart from the setting: gray has no hue, but the bar should stay where it is. */
    private float hue, saturation, brightness;
    private int known = -1;

    ColorPicker(ColorSetting setting) {
        super(setting.name);
        this.setting = setting;
    }

    @Override
    float height() {
        return header() + OPEN * shown;
    }

    @Override
    void draw(Render2D ui, float mouseX, float mouseY) {
        drawLabel(ui, 28);
        shown = ui.approach(shown, open ? 1 : 0);
        int color = setting.argb(0xFF);
        ui.rect(x + width - 28, middle() - 8, 28, 16, 6, Theme.CONTROL);
        ui.rect(x + width - 26, middle() - 6, 24, 12, 4, color);
        if (shown == 0) return;

        if (setting.get() != known) read();
        ui.clip(x - 4, y + header(), width + 8, OPEN * shown);
        float step = width / ColorSetting.PALETTE.length, dots = y + header() + QUICK / 2 - 2;
        for (int i = 0; i < ColorSetting.PALETTE.length; i++) {
            float centerX = x + (i + 0.5f) * step;
            boolean chosen = setting.get() == ColorSetting.PALETTE[i];
            ui.rect(centerX - 6.5f, dots - 6.5f, 13, 13, 6.5f, chosen ? Theme.TEXT : Theme.CONTROL);
            ui.rect(centerX - 5, dots - 5, 10, 10, 5, 0xFF000000 | ColorSetting.PALETTE[i]);
        }

        float top = y + header() + QUICK;
        ui.rect(x, top, width, SQUARE, 6, 0xFF000000 | Color.HSBtoRGB(hue, 1, 1));
        ui.gradientRight(x, top, width, SQUARE, 6, 0xFFFFFFFF, 0x00FFFFFF);
        ui.gradientDown(x, top, width, SQUARE, 6, 0x00000000, 0xFF000000);
        knob(ui, x + width * saturation, top + SQUARE * (1 - brightness), color);

        float bar = top + SQUARE + GAP, sixth = (width - BAR) / 6;
        // Both ends are red, so a red bar below gives the colors round ends.
        ui.rect(x, bar, width, BAR, BAR / 2, 0xFFFF0000);
        for (int i = 0; i < 6; i++) {
            ui.gradientRight(x + BAR / 2 + sixth * i, bar, sixth, BAR, 0, Color.HSBtoRGB(i / 6f, 1, 1), Color.HSBtoRGB((i + 1) / 6f, 1, 1));
        }
        knob(ui, x + BAR / 2 + (width - BAR) * hue, bar + BAR / 2, 0xFF000000 | Color.HSBtoRGB(hue, 1, 1));
        ui.unclip();
    }

    private static void knob(Render2D ui, float centerX, float centerY, int color) {
        ui.shadow(centerX - 6, centerY - 6, 12, 12, 6, 3, 0x80000000);
        ui.rect(centerX - 6, centerY - 6, 12, 12, 6, 0xFFFFFFFF);
        ui.rect(centerX - 4, centerY - 4, 8, 8, 4, color);
    }

    private void read() {
        known = setting.get();
        float[] hsb = Color.RGBtoHSB(known >> 16 & 255, known >> 8 & 255, known & 255, null);
        if (hsb[1] > 0 && hsb[2] > 0) hue = hsb[0];
        saturation = hsb[1];
        brightness = hsb[2];
    }

    @Override
    Widget click(float mouseX, float mouseY, int button) {
        float inside = mouseY - y - header();
        if (inside < 0) {
            open = !open;
            return null;
        }
        if (button != 0) return null;
        if (inside < QUICK) {
            int index = (int) ((mouseX - x) / width * ColorSetting.PALETTE.length);
            setting.set(ColorSetting.PALETTE[Math.max(0, Math.min(index, ColorSetting.PALETTE.length - 1))]);
            return null;
        }
        onBar = inside > QUICK + SQUARE + GAP / 2;
        drag(mouseX, mouseY);
        return this;
    }

    @Override
    void drag(float mouseX, float mouseY) {
        if (onBar) {
            // The far end is red again, but would jump back to the start.
            hue = Math.min(0.999f, limit((mouseX - x - BAR / 2) / (width - BAR)));
        } else {
            saturation = limit((mouseX - x) / width);
            brightness = 1 - limit((mouseY - y - header() - QUICK) / SQUARE);
        }
        setting.set(Color.HSBtoRGB(hue, saturation, brightness));
        known = setting.get();
    }

    private static float limit(float value) {
        return Math.max(0, Math.min(1, value));
    }
}
