package dev.claudeclient.gui;

import java.util.List;

/** Widgets below each other on a card. */
final class Rows extends Widget {
    private static final float INDENT = 8, TOP = 4, BOTTOM = 4;

    private final List<Widget> rows;

    Rows(List<Widget> rows) {
        this.rows = rows;
    }

    @Override
    float height() {
        float total = TOP + BOTTOM;
        for (Widget row : rows) if (row.isShown()) total += row.height();
        return total;
    }

    @Override
    void draw(Render2D ui, float mouseX, float mouseY) {
        float rowY = y + TOP;
        for (Widget row : rows) {
            if (!row.isShown()) continue;
            row.x = x + INDENT;
            row.y = rowY;
            row.width = width - INDENT * 2;
            row.draw(ui, mouseX, mouseY);
            rowY += row.height();
        }
    }

    @Override
    Widget click(float mouseX, float mouseY, int button) {
        for (Widget row : rows) {
            if (row.isShown() && row.contains(mouseX, mouseY)) return row.click(mouseX, mouseY, button);
        }
        return null;
    }
}
