package dev.claudeclient.gui;

import dev.claudeclient.config.ConfigManager;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Configs panel. Works like the module panels: click to load, right-click or the dots for more. */
final class ConfigWidgets {
    private static final float HEADER = ModuleRow.HEADER, INDENT = ModuleRow.INDENT;

    private final ConfigManager configs;
    private final List<Widget> widgets = new ArrayList<>();
    private final Map<String, Entry> entries = new HashMap<>();
    private final Save save = new Save();
    private final Create create = new Create();
    private final Import importing = new Import();

    ConfigWidgets(ConfigManager configs) {
        this.configs = configs;
    }

    List<Widget> widgets() {
        return widgets;
    }

    /** Re-reads the folder, so files dropped in by hand show up when the GUI opens. */
    void refresh() {
        widgets.clear();
        widgets.add(save);
        for (String name : configs.list()) {
            Entry entry = entries.computeIfAbsent(name, Entry::new);
            entry.enabled = configs.countEnabled(name);
            widgets.add(entry);
        }
        widgets.add(create);
        widgets.add(importing);
    }

    /** A row that does something right away, and says for a moment how it went. */
    private abstract static class Action extends Widget {
        private float hover;
        private String answer;
        private long until;

        abstract String label();

        /** The answer to an earlier click must not hide that something changed since. */
        boolean isOutdated() {
            return false;
        }

        final void answer(String text) {
            answer = text;
            until = System.currentTimeMillis() + 2500;
        }

        /** How much the row stands out, 0 to 1. */
        float strength() {
            return 0;
        }

        @Override
        final float height() {
            return HEADER;
        }

        @Override
        final void draw(Render2D ui, float mouseX, float mouseY) {
            hover = ui.approach(hover, contains(mouseX, mouseY) ? 1 : 0);
            float strength = strength();
            ui.rect(x, y + 1, width, HEADER - 2, 7, Theme.mix(Theme.fade(Theme.CARD_HOVER, hover), Theme.ACCENT, strength));
            String text = System.currentTimeMillis() < until && !isOutdated() ? answer : label();
            int color = Theme.mix(Theme.mix(Theme.MUTED, Theme.TEXT, hover), Theme.ON_ACCENT, strength);
            ui.text(ui.regular, ui.fit(ui.regular, text, width - INDENT * 2), x + INDENT, y + HEADER / 2, color);
        }
    }

    /** Nothing gets into a config without this. Stands out while there is something to save. */
    private final class Save extends Action {
        private boolean failed;

        @Override
        float strength() {
            return configs.isChanged() ? 1 : 0;
        }

        @Override
        boolean isOutdated() {
            return configs.isChanged() && !failed;
        }

        @Override
        String label() {
            return configs.isChanged() ? "Save to " + configs.getCurrent() : "Everything is saved";
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button != 0 || !configs.isChanged()) return null;
            failed = !configs.save();
            answer(failed ? "Could not save" : "Saved");
            return null;
        }
    }

    /** Takes what Export put into someone's clipboard, or the content of a config file. */
    private final class Import extends Action {
        @Override
        String label() {
            return "+  Import config";
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button != 0) return null;
            String name = configs.importFrom(GuiScreen.getClipboardString());
            answer(name == null ? "Nothing to import" : "Added " + name);
            refresh();
            return null;
        }
    }

    /** A row whose header can turn into a text field for a config name. */
    private abstract static class NameRow extends Widget {
        /** Null while not typing. */
        String input;
        /** Why Enter did not work, or null. */
        private String problem;

        final void drawInput(Render2D ui) {
            float middle = y + HEADER / 2;
            ui.rect(x, y + 1, width, HEADER - 2, 7, Theme.CONTROL);
            boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
            ui.text(ui.regular, input + (caret ? "|" : ""), x + INDENT, middle, Theme.TEXT);
            if (problem != null) ui.textRight(ui.small, problem, x + width - INDENT, middle, Theme.BAD);
            else if (input.isEmpty()) ui.text(ui.regular, "Name, then Enter", x + INDENT + 5, middle, Theme.MUTED);
        }

        /** Returns null when it worked, or a short text that says why not. */
        abstract String submit(String name);

        @Override
        final boolean wantsKeys() {
            return input != null;
        }

        @Override
        final boolean key(char typed, int code) {
            if (code == Keyboard.KEY_ESCAPE) return false;
            if (code == Keyboard.KEY_RETURN || code == Keyboard.KEY_NUMPADENTER) {
                problem = input.isEmpty() ? null : submit(input);
                return problem != null;
            }
            problem = null;
            String longer = input + (typed == ' ' ? '-' : typed);
            if (code == Keyboard.KEY_BACK) input = input.substring(0, Math.max(0, input.length() - 1));
            else if (longer.matches(ConfigManager.NAME_PATTERN)) input = longer;
            return true;
        }

        @Override
        final void blur() {
            input = null;
            problem = null;
        }
    }

    private final class Entry extends NameRow {
        private static final float ACTION = 24;
        /** The first one saves here, or takes back the changes of the selected config. */
        private static final int SAVE = 0, EXPORT = 1, RENAME = 2, DUPLICATE = 3, DELETE = 4, ACTIONS = 5;

        private final String name;
        private final Widget bind;
        private int enabled;
        private boolean expanded, loading;
        /** The action that needs a second click, or -1. */
        private int confirming = -1;
        private long copied;
        private float on, open, hover;

        Entry(String name) {
            this.name = name;
            bind = new Explained(new SettingWidgets.Bind("Key", () -> configs.getKey(name), key -> configs.setKey(name, key)),
                    "Click, then press the key, mouse button or pedal that loads this config in the game.");
        }

        private boolean selected() {
            return name.equalsIgnoreCase(configs.getCurrent());
        }

        private float actionsHeight() {
            return ACTIONS * ACTION + 8 + bind.height();
        }

        @Override
        float height() {
            return HEADER + actionsHeight() * open;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            open = ui.approach(open, expanded ? 1 : 0);
            on = ui.approach(on, selected() ? 1 : 0);
            boolean onHeader = contains(mouseX, mouseY) && mouseY < y + HEADER;
            hover = ui.approach(hover, onHeader ? 1 : 0);
            if (!onHeader) loading = false;
            if (open > 0) ui.rect(x, y + 1, width, height() - 2, 7, Theme.fade(Theme.CARD, open));
            if (input != null) {
                drawInput(ui);
            } else {
                int base = Theme.fade(Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover), Math.max(hover, open));
                ui.rect(x, y + 1, width, HEADER - 2, 7, Theme.mix(base, Theme.ACCENT, on));
                int text = Theme.mix(Theme.MUTED, Theme.ON_ACCENT, on);
                String count = loading ? "" : (selected() ? configs.countEnabled(name) : enabled) + " on";
                float right = x + width - ModuleRow.DOTS, middle = y + HEADER / 2;
                ui.text(ui.regular, ui.fit(ui.regular, loading ? "Drop changes?" : name, right - x - INDENT - ui.width(ui.small, count) - 6), x + INDENT, middle, text);
                ui.textRight(ui.small, count, right, middle, Theme.fade(text, 0.75f));
                ModuleRow.drawDots(ui, this, text);
            }
            if (open > 0) drawActions(ui, mouseX, mouseY);
        }

        private void drawActions(Render2D ui, float mouseX, float mouseY) {
            ui.clip(x, y + HEADER, width, height() - HEADER);
            int pointed = contains(mouseX, mouseY) ? actionAt(mouseY) : -1;
            if (pointed != confirming) confirming = -1;
            for (int i = 0; i < ACTIONS; i++) {
                float top = y + HEADER + 4 + i * ACTION;
                boolean blocked = i == DELETE && selected() || i == SAVE && selected() && !configs.isChanged();
                if (i == pointed && !blocked) ui.rect(x + 4, top, width - 8, ACTION, 6, Theme.CONTROL);
                ui.text(ui.small, label(i, i == pointed), x + INDENT + 4, top + ACTION / 2, i == DELETE && !blocked && i == pointed ? Theme.BAD : blocked ? Theme.MUTED : Theme.TEXT);
            }
            float below = y + HEADER + 4 + ACTIONS * ACTION;
            bind.x = x + INDENT + 4;
            bind.y = below;
            bind.width = width - INDENT * 2 - 8;
            bind.draw(ui, mouseX, mouseY);
            ui.unclip();
        }

        private String label(int action, boolean pointed) {
            boolean sure = confirming == action;
            switch (action) {
                case SAVE:
                    if (selected()) return sure ? "Click again to undo" : "Undo unsaved changes";
                    return sure ? "Click again to overwrite" : "Save here";
                case EXPORT:
                    return System.currentTimeMillis() - copied < 2500 ? "Copied, now paste it" : "Export to clipboard";
                case RENAME:
                    return "Rename";
                case DUPLICATE:
                    return "Duplicate";
                default:
                    return selected() && pointed ? "Load another one first" : sure ? "Click again to delete" : "Delete";
            }
        }

        private int actionAt(float mouseY) {
            return (int) Math.floor((mouseY - y - HEADER - 4) / ACTION);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (mouseY < y + HEADER) {
                if (button == 1 || button == 0 && mouseX >= x + width - ModuleRow.DOTS) {
                    expanded = !expanded;
                } else if (button == 0 && !selected()) {
                    if (!loading && configs.hasChangedSettings()) {
                        loading = true;
                        return null;
                    }
                    loading = false;
                    configs.switchTo(name);
                    refresh();
                }
                return null;
            }
            if (bind.contains(mouseX, mouseY)) return bind.click(mouseX, mouseY, button);
            int action = button == 0 ? actionAt(mouseY) : -1;
            if (action == RENAME) {
                input = name;
                return this;
            }
            if (action == DUPLICATE) {
                configs.duplicate(name);
                refresh();
            } else if (action == EXPORT) {
                String text = configs.export(name);
                if (text == null) return null;
                GuiScreen.setClipboardString(text);
                copied = System.currentTimeMillis();
            } else if (action == DELETE && !selected() || action == SAVE && (!selected() || configs.isChanged())) {
                if (confirming != action) {
                    confirming = action;
                    return null;
                }
                confirming = -1;
                if (action == DELETE) configs.delete(name);
                else if (selected()) configs.switchTo(name);
                else configs.saveTo(name);
                refresh();
            }
            return null;
        }

        @Override
        String submit(String to) {
            if (!configs.rename(name, to)) return "Name taken";
            // The entry under the new name starts out like this one, so nothing jumps.
            Entry renamed = new Entry(to);
            renamed.on = on;
            renamed.open = open;
            renamed.expanded = expanded;
            entries.remove(name);
            entries.put(to, renamed);
            refresh();
            return null;
        }
    }

    /** Starts a config from scratch. For a copy there is Duplicate. */
    private final class Create extends NameRow {
        private float hover;
        /** The name that already got the warning about unsaved changes. */
        private String warned;

        @Override
        float height() {
            return HEADER;
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            hover = ui.approach(hover, contains(mouseX, mouseY) ? 1 : 0);
            if (input != null) {
                drawInput(ui);
                return;
            }
            ui.rect(x, y + 1, width, HEADER - 2, 7, Theme.fade(Theme.CARD_HOVER, hover));
            ui.text(ui.regular, "+  New config", x + INDENT, y + HEADER / 2, Theme.mix(Theme.MUTED, Theme.TEXT, hover));
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (input == null) input = "";
            warned = null;
            return this;
        }

        @Override
        String submit(String name) {
            if (configs.hasChangedSettings() && !name.equals(warned)) {
                warned = name;
                return "Drop changes?";
            }
            if (!configs.create(name)) return "Name taken";
            refresh();
            return null;
        }
    }
}
