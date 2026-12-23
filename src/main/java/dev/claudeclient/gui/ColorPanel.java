package dev.claudeclient.gui;

import dev.claudeclient.setting.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The Colors panel: ready-made color schemes and the single colors. */
final class ColorPanel {
    private ColorPanel() {}

    static List<Widget> widgets() {
        List<Widget> rows = new ArrayList<>();
        rows.add(new Presets());
        for (Setting<?> setting : Theme.SETTINGS) rows.add(SettingWidgets.row(setting));
        return Collections.<Widget>singletonList(new Rows(rows));
    }

    private static final class Presets extends SettingWidgets.Line {
        Presets() {
            super("Scheme");
        }

        @Override
        float height() {
            return 46;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            drawLabel(ui, 40);
            int used = Theme.preset(), pointed = contains(mouseX, mouseY) && mouseY >= y + 22 ? at(mouseX) : -1;
            int named = pointed >= 0 ? pointed : used;
            ui.textRight(ui.small, named < 0 ? "Custom" : Theme.PRESET_NAMES[named], x + width, middle(), Theme.TEXT);
            float step = width / Theme.PRESETS.length, centerY = y + 33;
            for (int i = 0; i < Theme.PRESETS.length; i++) {
                float centerX = x + (i + 0.5f) * step;
                ui.rect(centerX - 7, centerY - 7, 14, 14, 7, i == used ? Theme.TEXT : Theme.CONTROL);
                ui.rect(centerX - 5.5f, centerY - 5.5f, 11, 11, 5.5f, 0xFF000000 | Theme.PRESETS[i][1]);
                ui.rect(centerX - 3, centerY - 3, 6, 6, 3, 0xFF000000 | Theme.PRESETS[i][0]);
            }
        }

        private int at(float mouseX) {
            return Math.max(0, Math.min(Theme.PRESETS.length - 1, (int) ((mouseX - x) / width * Theme.PRESETS.length)));
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button == 0 && mouseY >= y + 22) Theme.usePreset(at(mouseX));
            return null;
        }
    }
}
