package dev.claudeclient.gui;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Small gray text over as many lines as it needs. */
final class Note extends Widget {
    private static final float LINE = 14;

    private final Supplier<String> text;
    /** Known after the first frame. */
    private List<String> lines = Collections.emptyList();

    Note(String text) {
        this(() -> text);
    }

    /** For a text that changes. */
    Note(Supplier<String> text) {
        this.text = text;
    }

    @Override
    float height() {
        return lines.size() * LINE + 6;
    }

    @Override
    void draw(Render2D ui, float mouseX, float mouseY) {
        lines = ui.wrap(ui.small, text.get(), width);
        for (int i = 0; i < lines.size(); i++) ui.text(ui.small, lines.get(i), x, y + (i + 0.5f) * LINE, Theme.MUTED);
    }
}
