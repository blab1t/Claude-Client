package dev.claudeclient.gui;

import dev.claudeclient.config.ConfigManager;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;

/** The Configs panel: switch between, create and delete configs. */
final class ConfigWidgets {
    private final ConfigManager configs;
    private final List<Widget> widgets = new ArrayList<>();
    private final Create create = new Create();

    ConfigWidgets(ConfigManager configs) {
        this.configs = configs;
    }

    List<Widget> widgets() {
        return widgets;
    }

    /** Re-reads the folder, so files dropped in by hand show up when the GUI opens. */
    void refresh() {
        widgets.clear();
        for (String name : configs.list()) widgets.add(new Entry(name));
        widgets.add(create);
    }

    private abstract static class Card extends Widget {
        @Override
        float height() {
            return 28;
        }

        final float middle() {
            return y + 14;
        }

        final void background(Render2D ui, boolean hovered) {
            if (hovered) ui.rect(x, y + 1, width, height() - 2, 7, Theme.CARD_HOVER);
        }
    }

    private final class Entry extends Card {
        private final String name;
        private boolean confirming;
        private float deleteLeft;

        Entry(String name) {
            this.name = name;
        }

        private boolean selected() {
            return name.equalsIgnoreCase(configs.getCurrent());
        }

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            boolean hovered = contains(mouseX, mouseY);
            if (!hovered) confirming = false;
            background(ui, hovered);
            if (selected()) ui.rect(x, y + 1, width, height() - 2, 7, Theme.ACCENT);
            ui.text(ui.regular, name, x + 8, middle(), selected() ? Theme.ON_ACCENT : Theme.MUTED);
            String action = confirming ? "Sure?" : "Delete";
            deleteLeft = x + width - 8 - ui.width(ui.small, action);
            if (!selected() && hovered) ui.text(ui.small, action, deleteLeft, middle(), confirming ? Theme.ACCENT : Theme.MUTED);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (button != 0 || selected()) return null;
            if (mouseX < deleteLeft - 8) {
                configs.switchTo(name);
                refresh();
            } else if (confirming) {
                configs.delete(name);
                refresh();
            } else {
                confirming = true;
            }
            return null;
        }

        @Override
        String hint() {
            return selected() ? "Selected. Changes save on their own." : confirming ? "Click again to delete this config." : "Click to load.";
        }
    }

    private final class Create extends Card {
        /** Null while not typing. */
        private String input;
        private boolean failed;

        @Override
        void draw(Render2D ui, float mouseX, float mouseY) {
            background(ui, input != null || contains(mouseX, mouseY));
            if (input == null) {
                ui.text(ui.regular, "+  New config", x + 8, middle(), Theme.MUTED);
                return;
            }
            boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
            ui.text(ui.regular, input + (caret ? "|" : ""), x + 8, middle(), Theme.TEXT);
            if (failed) ui.textRight(ui.small, "Name taken", x + width - 8, middle(), Theme.ACCENT);
        }

        @Override
        Widget click(float mouseX, float mouseY, int button) {
            if (input == null) input = "";
            return this;
        }

        @Override
        boolean wantsKeys() {
            return input != null;
        }

        @Override
        boolean key(char typed, int code) {
            if (code == Keyboard.KEY_ESCAPE) return false;
            if (code == Keyboard.KEY_RETURN || code == Keyboard.KEY_NUMPADENTER) {
                if (input.isEmpty()) return false;
                failed = !configs.create(input);
                if (!failed) refresh();
                return failed;
            }
            failed = false;
            if (code == Keyboard.KEY_BACK) {
                if (!input.isEmpty()) input = input.substring(0, input.length() - 1);
            } else if ((input + typed).matches(ConfigManager.NAME_PATTERN)) {
                input += typed;
            }
            return true;
        }

        @Override
        void blur() {
            input = null;
            failed = false;
        }

        @Override
        String hint() {
            return "Copies the current setup. Type a name, then press Enter.";
        }
    }
}
