package dev.claudeclient.module;

public enum Category {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    PLAYER("Player"),
    RENDER("Render"),
    MISC("Misc"),
    OTHER("Other");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
