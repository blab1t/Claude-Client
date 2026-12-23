package dev.claudeclient.gui;

import dev.claudeclient.module.Module;
import dev.claudeclient.setting.Setting;

import java.util.ArrayList;
import java.util.List;

/** One module: click to toggle, right-click or the dots to open its settings. */
final class ModuleRow extends Widget {
    private static final float HEADER = 28, INDENT = 8, DOTS = 26;

    private final Module module;
    private final List<Widget> settings = new ArrayList<>();
    boolean expanded;
    private float on, open, hover;

    ModuleRow(Module module) {
        this.module = module;
        for (Setting<?> setting : module.getSettings()) settings.add(SettingWidgets.of(setting));
        settings.add(new SettingWidgets.Bind(module));
    }

    private float settingsHeight() {
        float total = 8;
        for (Widget setting : settings) total += setting.height();
        return total;
    }

    @Override
    float height() {
        return HEADER + settingsHeight() * open;
    }

    @Override
    void draw(Render2D ui, float mouseX, float mouseY) {
        open = ui.approach(open, expanded ? 1 : 0);
        on = ui.approach(on, module.isEnabled() ? 1 : 0);
        boolean onHeader = contains(mouseX, mouseY) && mouseY < y + HEADER;
        hover = ui.approach(hover, onHeader ? 1 : 0);

        if (open > 0) ui.rect(x, y + 1, width, height() - 2, 7, Theme.fade(Theme.CARD, open));
        // Gray instead of orange: switched on, but paused by the whitelist.
        int base = Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover);
        int lit = module.isActive() ? Theme.ACCENT : Theme.CONTROL;
        ui.rect(x, y + 1, width, HEADER - 2, 7, Theme.mix(Theme.fade(base, Math.max(hover, open)), lit, on));
        int text = Theme.mix(Theme.MUTED, module.isActive() ? Theme.ON_ACCENT : Theme.TEXT, on);
        ui.text(ui.regular, module.name, x + INDENT, y + HEADER / 2, text);
        for (int i = 0; i < 3; i++) ui.rect(x + width - 17 + i * 4, y + HEADER / 2 - 1, 2, 2, 1, text);

        if (open == 0) return;
        ui.clip(x, y + HEADER, width, height() - HEADER);
        float rowY = y + HEADER + 2;
        for (Widget setting : settings) {
            setting.x = x + INDENT;
            setting.y = rowY;
            setting.width = width - INDENT * 2;
            setting.draw(ui, mouseX, mouseY);
            rowY += setting.height();
        }
        ui.unclip();
    }

    @Override
    Widget click(float mouseX, float mouseY, int button) {
        if (mouseY < y + HEADER) {
            if (button == 1 || button == 0 && mouseX >= x + width - DOTS) expanded = !expanded;
            else if (button == 0) module.toggle();
            return null;
        }
        for (Widget setting : settings) {
            if (setting.contains(mouseX, mouseY)) return setting.click(mouseX, mouseY, button);
        }
        return null;
    }

    @Override
    String hint() {
        return module.description + "  Right-click for settings.";
    }
}
