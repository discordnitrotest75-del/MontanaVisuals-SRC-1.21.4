package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/** Кнопка-действие в окне настроек (например «Открыть редактор»). */
public class ButtonSetting extends Setting<Runnable> {
    private final Runnable action;
    public float pressAnim;

    public ButtonSetting(String name, Runnable action) {
        super(name);
        this.action = action;
    }

    public Runnable get() { return action; }
    public void set(Runnable v) {}
    public void run() { action.run(); }
    public JsonElement save() { return JsonNull.INSTANCE; }
    public void load(JsonElement e) {}
    public void reset() {}
}
