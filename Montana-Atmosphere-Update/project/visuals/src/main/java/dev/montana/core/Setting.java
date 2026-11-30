package dev.montana.core;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
    public final String name;
    public String description = "";
    /** Название группы (заголовок секции в окне настроек), null = без группы. */
    public String group;
    public BooleanSupplier visible = () -> true;
    /** Анимация появления в окне настроек. */
    public float anim = 1f;

    protected Setting(String name) {
        this.name = name;
    }

    public abstract T get();

    public abstract void set(T v);

    public abstract JsonElement save();

    public abstract void load(JsonElement e);

    public abstract void reset();

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S visibleIf(BooleanSupplier b) {
        this.visible = b;
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S desc(String d) {
        this.description = d;
        return (S) this;
    }

    public boolean isVisible() {
        try {
            return visible.getAsBoolean();
        } catch (Throwable t) {
            return true;
        }
    }
}
