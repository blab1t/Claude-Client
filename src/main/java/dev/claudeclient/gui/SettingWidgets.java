package dev.claudeclient.gui;

import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.KeySetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.setting.Setting;
import dev.claudeclient.util.Controllers;
import dev.claudeclient.util.Keys;
import org.lwjgl.input.Keyboard;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Controls shown in an expanded module. A new setting type needs a class here and a case in {@link #of}. */
final class SettingWidgets {
    private SettingWidgets() {}

    /** The control for a setting, together with the text about it. */
    static Widget row(Setting<?> setting) {
        return new Explained(of(setting), setting.getDescription()) {
            @Override
            boolean isShown() {
                return setting.isShown();
            }
        };
    }

    private static Widget of(Setting<?> setting) {
        if ("Show in HUD".equals(setting.name) && setting instanceof BooleanSetting) return new Eye((BooleanSetting) setting);
        if (setting instanceof BooleanSetting) return new Toggle((BooleanSetting) setting);
        if (setting instanceof NumberSetting) return new Slider((NumberSetting) setting);
        if (setting instanceof ModeSetting) return new Choice((ModeSetting) setting);
        if (setting instanceof ColorSetting) return new ColorPicker((ColorSetting) setting);
        if (setting instanceof KeySetting) return new Bind(setting.name, ((KeySetting) setting)::get, ((KeySetting) setting)::set);
        throw new IllegalArgumentException("No widget for " + setting.getClass());
    }

    /** A label with a control at the right. */
    abstract static class Line extends Widget {
        private static final float ROW = 24, LINE = 12;

        private final String label;
        /** Known after the first frame. */
        private int lines = 1;

        Line(String label) {
            this.label = label;
        }

        /** Height of the part with the label. */
        final float header() {
            return ROW + LINE * (lines - 1);
        }

        @Override
        float height() {
            return header();
        }

        final float middle() {
            return y + header() / 2;
        }

        /** Continues below when the label does not fit next to a control of that width. */
        final void drawLabel(Render2D ui, float control) {
            List<String> parts = ui.wrap(ui.small, label, width - control - 4);
            lines = parts.size();
            for (int i = 0; i < lines; i++) ui.text(ui.small, parts.get(i), x, y + ROW / 2 + LINE * i, Theme.MUTED);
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
            drawLabel(ui, 28);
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
            drawLabel(ui, 28);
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
            return header() + 10;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            drawLabel(ui, 24);
            ui.textRight(ui.small, setting.format(), x + width, middle(), Theme.TEXT);
            shown = ui.approach(shown, (float) ((setting.get() - setting.min) / (setting.max - setting.min)));
            float track = y + header() + 1;
            ui.rect(x, track - 1.5f, width, 3, 1.5f, Theme.CONTROL);
            ui.rect(x, track - 1.5f, Math.max(3, width * shown), 3, 1.5f, Theme.ACCENT);
            ui.rect(x + (width - 10) * shown, track - 5, 10, 10, 5, Theme.TEXT);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button != 0) return null;
            drag(mouseX, mouseY);
            return this;
        }

        @Override
        void drag(float mouseX, float mouseY) {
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
            // The widest option decides, so that the row does not change its height while clicking through them.
            float widest = 0;
            for (String mode : setting.modes) widest = Math.max(widest, ui.width(ui.small, mode) + 16);
            drawLabel(ui, widest);
            float w = ui.width(ui.small, setting.get()) + 16;
            ui.rect(x + width - w, middle() - 9, w, 18, 6, contains(mouseX, mouseY) ? Theme.ACCENT : Theme.CONTROL);
            ui.text(ui.small, setting.get(), x + width - w + 8, middle(), contains(mouseX, mouseY) ? Theme.ON_ACCENT : Theme.TEXT);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button == 0) setting.next();
            return null;
        }
    }

    static final class Bind extends Line {
        private final IntSupplier key;
        private final IntConsumer change;
        private boolean listening;

        Bind(String label, IntSupplier key, IntConsumer change) {
            super(label);
            this.key = key;
            this.change = change;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            drawLabel(ui, 28);
            String text = listening ? "Press key, Esc clears" : Keys.name(key.getAsInt());
            float w = ui.width(ui.small, text) + 16;
            ui.rect(x + width - w, middle() - 9, w, 18, 6, Theme.CONTROL);
            ui.text(ui.small, text, x + width - w + 8, middle(), listening ? Theme.ACCENT : Theme.TEXT);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            listening = true;
            Controllers.listen(true);
            return this;
        }

        @Override
        boolean wantsKeys() {
            return listening;
        }

        @Override
        boolean key(char typed, int code) {
            change.accept(code == Keyboard.KEY_ESCAPE ? 0 : code);
            return false;
        }

        @Override
        boolean press(int code) {
            change.accept(code);
            return true;
        }

        @Override
        void blur() {
            listening = false;
            Controllers.listen(false);
        }
    }
}
