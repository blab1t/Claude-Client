package dev.claudeclient.gui;

import java.util.List;

/** Draggable, collapsible window for one category, the configs or the colors. Long lists scroll inside it. */
final class Panel {
    static final float WIDTH = 150, HEADER = 34, GAP = 8;
    private static final float PADDING = 6, RADIUS = 11, LEAST_ROOM = 90;

    final String title;
    final List<Widget> widgets;
    float x, y;
    /** Where the user put it. It may be drawn elsewhere to fit on the screen. */
    float wantedX, wantedY;
    boolean open = true;
    private float shown = 1;
    /** Height the list may take up before it would leave the screen. */
    private float room = Float.MAX_VALUE;
    private float scroll, scrolled;

    Panel(String title, List<Widget> widgets) {
        this.title = title;
        this.widgets = widgets;
    }

    private float listHeight() {
        float total = PADDING;
        for (Widget widget : widgets) total += widget.height();
        return total;
    }

    float height() {
        return HEADER + Math.min(listHeight(), room) * shown;
    }

    /** Moves the list, never the panel. */
    void scroll(float by) {
        scroll += by;
    }

    void draw(Render2D ui, float mouseX, float mouseY) {
        room = Math.max(LEAST_ROOM, ui.screenHeight() - y - HEADER - GAP);
        float list = listHeight();
        scroll = Math.max(0, Math.min(scroll, list - room));
        scrolled = ui.approach(scrolled, scroll);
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

        // Rows scrolled out of view must not react to the mouse.
        boolean onList = mouseY >= y + HEADER;
        ui.clip(x, y + HEADER, WIDTH, height - HEADER - (list > room ? 3 : 0));
        float rowY = y + HEADER - scrolled;
        for (Widget widget : widgets) {
            widget.x = x + PADDING;
            widget.y = rowY;
            widget.width = WIDTH - PADDING * 2;
            widget.draw(ui, onList ? mouseX : -1, onList ? mouseY : -1);
            rowY += widget.height();
        }
        if (list > room) {
            float track = room - 8;
            ui.rect(x + WIDTH - 4.5f, y + HEADER + track * scrolled / list, 2.5f, track * room / list, 1.25f, Theme.mix(Theme.CONTROL, Theme.MUTED, 0.4f));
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
        if (!open || onHeader(mouseY)) return null;
        for (Widget widget : widgets) {
            if (widget.contains(mouseX, mouseY)) return widget;
        }
        return null;
    }
}
