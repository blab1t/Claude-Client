package dev.claudeclient.gui;

import java.util.List;

/** Draggable, collapsible window for one category or the configs. */
final class Panel {
    static final float WIDTH = 150, HEADER = 34;
    private static final float PADDING = 6, RADIUS = 11;

    final String title;
    final List<Widget> widgets;
    float x, y;
    boolean open = true;
    private float shown = 1;

    Panel(String title, List<Widget> widgets) {
        this.title = title;
        this.widgets = widgets;
    }

    private float bodyHeight() {
        float total = PADDING;
        for (Widget widget : widgets) total += widget.height();
        return total;
    }

    float height() {
        return HEADER + bodyHeight() * shown;
    }

    void draw(Render2D ui, float mouseX, float mouseY) {
        shown = ui.approach(shown, open ? 1 : 0);
        float height = height();
        ui.shadow(x, y + 4, WIDTH, height, RADIUS, 12, 0x59000000);
        ui.rect(x, y, WIDTH, height, RADIUS, Theme.WINDOW);
        ui.text(ui.title, title, x + 13, y + HEADER / 2, Theme.TEXT);
        // Minus while open, plus while closed.
        ui.rect(x + WIDTH - 22, y + HEADER / 2 - 0.75f, 9, 1.5f, 0.5f, Theme.MUTED);
        float bar = 9 * (1 - shown);
        ui.rect(x + WIDTH - 18.25f, y + HEADER / 2 - bar / 2, 1.5f, bar, 0.5f, Theme.MUTED);
        if (shown == 0) return;

        ui.clip(x, y + HEADER, WIDTH, height - HEADER);
        float rowY = y + HEADER;
        for (Widget widget : widgets) {
            widget.x = x + PADDING;
            widget.y = rowY;
            widget.width = WIDTH - PADDING * 2;
            widget.draw(ui, mouseX, mouseY);
            rowY += widget.height();
        }
        ui.unclip();
    }

    boolean contains(float mouseX, float mouseY) {
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + height();
    }

    boolean onHeader(float mouseY) {
        return mouseY < y + HEADER;
    }

    Widget widgetAt(float mouseX, float mouseY) {
        if (!open) return null;
        for (Widget widget : widgets) {
            if (widget.contains(mouseX, mouseY)) return widget;
        }
        return null;
    }
}
