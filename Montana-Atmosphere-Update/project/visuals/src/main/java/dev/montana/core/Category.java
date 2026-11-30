package dev.montana.core;

public enum Category {
    VISUALS("Visuals", "eye"), HUD("HUD", "layout-dashboard"), UTILITIES("Utilities", "wrench"), COSMETICS("Cosmetics", "sparkles");

    public final String title;
    public final String icon;

    Category(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }
}
