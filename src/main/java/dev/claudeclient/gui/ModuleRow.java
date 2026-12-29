package dev.claudeclient.gui;

import dev.claudeclient.module.Module;
import dev.claudeclient.setting.Setting;

import java.util.ArrayList;
import java.util.List;

/** One module: click to toggle, right-click or the dots to open its settings. */
final class ModuleRow extends Widget {
    static final float HEADER = 28, INDENT = 8, DOTS = 26;

    final Module module;
    private final Rows settings;
    boolean expanded;
    private float on, open, hover;

    ModuleRow(Module module) {
        this.module = module;
        List<Widget> rows = new ArrayList<>();
        rows.add(new Note(module.description));
        for (Setting<?> setting : module.getSettings()) rows.add(SettingWidgets.row(setting));
        rows.add(new Explained(new SettingWidgets.Bind("Key", module::getKey, module::setKey), "Click, then press the key that turns this on and off in the game."));
        settings = new Rows(rows);
    }

    @Override
    float height() {
        return HEADER + settings.height() * open;
    }

    @Override
    void draw(Render2D ui, float mouseX, float mouseY) {
        open = ui.approach(open, expanded ? 1 : 0);
        on = ui.approach(on, module.isEnabled() ? 1 : 0);
        boolean onHeader = contains(mouseX, mouseY) && mouseY < y + HEADER;
        hover = ui.approach(hover, onHeader ? 1 : 0);

        if (open > 0) ui.rect(x, y + 1, width, height() - 2, 7, Theme.fade(Theme.CARD, open));
        // Gray instead of the accent color: switched on, but paused by the whitelist.
        int base = Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover);
        int lit = module.isActive() ? Theme.ACCENT : Theme.CONTROL;
        ui.rect(x, y + 1, width, HEADER - 2, 7, Theme.mix(Theme.fade(base, Math.max(hover, open)), lit, on));
        int text = Theme.mix(Theme.MUTED, module.isActive() ? Theme.ON_ACCENT : Theme.TEXT, on);
        ui.text(ui.regular, ui.fit(ui.regular, module.name, width - INDENT - DOTS), x + INDENT, y + HEADER / 2, text);
        drawDots(ui, this, text);

        if (open == 0) return;
        settings.x = x;
        settings.y = y + HEADER;
        settings.width = width;
        ui.clip(x, y + HEADER, width, height() - HEADER);
        settings.draw(ui, mouseX, mouseY);
        ui.unclip();
    }

    /** Marks a row that has more to show. */
    static void drawDots(Render2D ui, Widget row, int color) {
        for (int i = 0; i < 3; i++) ui.rect(row.x + row.width - 17 + i * 4, row.y + HEADER / 2 - 1, 2, 2, 1, color);
    }

    @Override
    Widget click(float mouseX, float mouseY, int button) {
        if (mouseY >= y + HEADER) return settings.click(mouseX, mouseY, button);
        if (button == 1 || button == 0 && mouseX >= x + width - DOTS) expanded = !expanded;
        else if (button == 0) module.toggle();
        return null;
    }
}
