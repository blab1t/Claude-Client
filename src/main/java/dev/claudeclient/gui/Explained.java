package dev.claudeclient.gui;

/** Adds a small text below a control. Using the control opens it, a right-click opens or closes it. Only one is open at a time. */
final class Explained extends Widget {
    private static final float INDENT = 9;
    private static Explained current;

    private final Widget control;
    private final Note note;
    private float open;

    Explained(Widget control, String text) {
        this.control = control;
        note = text.isEmpty() ? null : new Note(text);
    }

    @Override
    float height() {
        return control.height() + (note == null ? 0 : note.height() * open);
    }

    @Override
    void draw(Render2D ui, float mouseX, float mouseY) {
        control.x = x;
        control.y = y;
        control.width = width;
        control.draw(ui, mouseX, mouseY);
        open = ui.approach(open, current == this ? 1 : 0);
        if (note == null || open == 0) return;
        float top = y + control.height(), height = note.height() * open;
        ui.clip(x, top, width, height);
        ui.rect(x, top + 1, 2, note.height() - 8, 1, Theme.ACCENT);
        note.x = x + INDENT;
        note.y = top;
        note.width = width - INDENT;
        note.draw(ui, mouseX, mouseY);
        ui.unclip();
    }

    @Override
    Widget click(float mouseX, float mouseY, int button) {
        boolean onControl = control.contains(mouseX, mouseY);
        if (button == 1) {
            current = onControl && current != this ? this : null;
            return null;
        }
        current = onControl ? this : null;
        return onControl ? control.click(mouseX, mouseY, button) : null;
    }
}
