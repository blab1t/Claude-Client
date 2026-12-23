package dev.claudeclient.gui;

import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.setting.Setting;
import org.lwjgl.input.Keyboard;

/** Controls shown in an expanded module. A new setting type needs a class here and a case in {@link #of}. */
final class SettingWidgets {
    private SettingWidgets() {}

    static Widget of(Setting<?> setting) {
        if ("Show in HUD".equals(setting.name) && setting instanceof BooleanSetting) return new Eye((BooleanSetting) setting);
        if (setting instanceof BooleanSetting) return new Toggle((BooleanSetting) setting);
        if (setting instanceof NumberSetting) return new Slider((NumberSetting) setting);
        if (setting instanceof ModeSetting) return new Choice((ModeSetting) setting);
        if (setting instanceof ColorSetting) return new Swatches((ColorSetting) setting);
        throw new IllegalArgumentException("No widget for " + setting.getClass());
    }

    private abstract static class Line extends Widget {
        private final String label;

        Line(String label) {
            this.label = label;
        }

        @Override
        float height() {
            return 24;
        }

        final float middle() {
            return y + 12;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            ui.text(ui.small, label, x, middle(), Theme.MUTED);
        }
    }

    private static final class Toggle extends Line {
        private final BooleanSetting setting;
        private float on;

        Toggle(BooleanSetting setting) {
            super(setting.name);
            this.setting = setting;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            super.draw(ui, mouseX, mouseY);
            on = ui.approach(on, setting.get() ? 1 : 0);
            drawSwitch(ui, x + width, middle(), on);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button == 0) setting.set(!setting.get());
            return null;
        }
    }

    /** Compact eye control for hiding one module from the on-screen module list. */
    private static final class Eye extends Line {
        private final BooleanSetting setting;
        private float on;

        Eye(BooleanSetting setting) {
            super(setting.name);
            this.setting = setting;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            super.draw(ui, mouseX, mouseY);
            on = ui.approach(on, setting.get() ? 1 : 0);
            float cx = x + width - 12, cy = middle();
            int tone = Theme.mix(Theme.CONTROL, Theme.ACCENT, on);
            ui.rect(cx - 10, cy - 6, 20, 12, 6, tone);
            ui.rect(cx - 3, cy - 3, 6, 6, 3, Theme.mix(Theme.MUTED, Theme.TEXT, on));
            ui.rect(cx - 1, cy - 1, 2, 2, 1, Theme.mix(Theme.CONTROL, Theme.WINDOW, on));
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button == 0) setting.set(!setting.get());
            return null;
        }
    }

    private static final class Slider extends Line {
        private final NumberSetting setting;
        private float shown;

        Slider(NumberSetting setting) {
            super(setting.name);
            this.setting = setting;
        }

        @Override
        float height() {
            return 34;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            super.draw(ui, mouseX, mouseY);
            ui.textRight(ui.small, setting.format(), x + width, middle(), Theme.TEXT);
            shown = ui.approach(shown, (float) ((setting.get() - setting.min) / (setting.max - setting.min)));
            float track = y + 25;
            ui.rect(x, track - 1.5f, width, 3, 1.5f, Theme.CONTROL);
            ui.rect(x, track - 1.5f, Math.max(3, width * shown), 3, 1.5f, Theme.ACCENT);
            ui.rect(x + (width - 10) * shown, track - 5, 10, 10, 5, Theme.TEXT);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button != 0) return null;
            drag(mouseX);
            return this;
        }

        @Override
        void drag(float mouseX) {
            setting.set(setting.min + (mouseX - x) / width * (setting.max - setting.min));
        }
    }

    private static final class Choice extends Line {
        private final ModeSetting setting;

        Choice(ModeSetting setting) {
            super(setting.name);
            this.setting = setting;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            super.draw(ui, mouseX, mouseY);
            float w = ui.width(ui.small, setting.get()) + 16;
            ui.rect(x + width - w, middle() - 9, w, 18, 6, contains(mouseX, mouseY) ? Theme.ACCENT : Theme.CONTROL);
            ui.text(ui.small, setting.get(), x + width - w + 8, middle(), contains(mouseX, mouseY) ? Theme.ON_ACCENT : Theme.TEXT);
        }

        /** Left for the next option, right for the previous one. */
        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button <= 1) setting.cycle(button == 0 ? 1 : -1);
            return null;
        }
    }

    private static final class Swatches extends Line {
        private final ColorSetting setting;

        Swatches(ColorSetting setting) {
            super(setting.name);
            this.setting = setting;
        }

        @Override
        float height() {
            return 42;
        }

        private float step() {
            return width / ColorSetting.PALETTE.length;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            super.draw(ui, mouseX, mouseY);
            float centerY = y + 30;
            for (int i = 0; i < ColorSetting.PALETTE.length; i++) {
                int color = ColorSetting.PALETTE[i];
                float centerX = x + (i + 0.5f) * step();
                if (setting.get() == color) {
                    ui.rect(centerX - 8, centerY - 8, 16, 16, 8, Theme.TEXT);
                    ui.rect(centerX - 6.5f, centerY - 6.5f, 13, 13, 6.5f, Theme.CARD);
                }
                ui.rect(centerX - 5, centerY - 5, 10, 10, 5, 0xFF000000 | color);
            }
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            int index = (int) Math.floor((mouseX - x) / step());
            if (button == 0 && mouseY >= y + 20 && index >= 0 && index < ColorSetting.PALETTE.length) setting.set(ColorSetting.PALETTE[index]);
            return null;
        }
    }

    static final class Bind extends Line {
        private final Module module;
        private boolean listening;

        Bind(Module module) {
            super("Key");
            this.module = module;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            super.draw(ui, mouseX, mouseY);
            String key = module.getKey() == 0 ? "None" : Keyboard.getKeyName(module.getKey());
            String text = listening ? "Press key, Esc clears" : key;
            float w = ui.width(ui.small, text) + 16;
            ui.rect(x + width - w, middle() - 9, w, 18, 6, Theme.CONTROL);
            ui.text(ui.small, text, x + width - w + 8, middle(), listening ? Theme.ACCENT : Theme.TEXT);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            listening = true;
            return this;
        }

        @Override
        boolean wantsKeys() {
            return listening;
        }

        @Override
        boolean key(char typed, int code) {
            module.setKey(code == Keyboard.KEY_ESCAPE ? 0 : code);
            return false;
        }

        @Override
        void blur() {
            listening = false;
        }
    }
}
