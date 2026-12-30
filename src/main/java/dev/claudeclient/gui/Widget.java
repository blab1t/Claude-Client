package dev.claudeclient.gui;

/** A piece of the GUI. Whoever owns it sets the position right before drawing. All sizes are in units. */
abstract class Widget {
    float x, y, width;

    abstract float height();

    /** Rows leave out what is not shown. */
    boolean isShown() {
        return true;
    }

    abstract void draw(Render2D ui, float mouseX, float mouseY);

    /** Returns the widget that should receive drags and keys, or null. */
    Widget click(float mouseX, float mouseY, int button) {
        return null;
    }

    /** Called every frame while the left button that clicked this widget is still down. */
    void drag(float mouseX, float mouseY) {}

    /** Handles a key while focused. Returns false to give up focus. */
    boolean key(char typed, int code) {
        return false;
    }

    /** Handles a mouse button or a part of a controller while focused. Returns false when it has no use for them. */
    boolean press(int code) {
        return false;
    }

    /** True while this widget wants the keyboard. */
    boolean wantsKeys() {
        return false;
    }

    void blur() {}

    final boolean contains(float mouseX, float mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height();
    }

    static void drawSwitch(Render2D ui, float right, float centerY, float on) {
        ui.rect(right - 28, centerY - 8, 28, 16, 8, Theme.mix(Theme.CONTROL, Theme.ACCENT, on));
        ui.rect(right - 26 + 12 * on, centerY - 6, 12, 12, 6, Theme.TEXT);
    }
}
