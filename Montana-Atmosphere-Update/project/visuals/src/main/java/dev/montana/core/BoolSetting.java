package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BoolSetting extends Setting<Boolean> {
    private boolean value;
    private final boolean def;
    public float toggleAnim;

    public BoolSetting(String name, boolean def) {
        super(name);
        this.value = def;
        this.def = def;
        this.toggleAnim = def ? 1f : 0f;
    }

    public Boolean get() { return value; }
    public boolean on() { return value; }
    public void set(Boolean v) { value = v; }
    public void toggle() { value = !value; }
    public JsonElement save() { return new JsonPrimitive(value); }
    public void load(JsonElement e) { if (e != null && e.isJsonPrimitive()) value = e.getAsBoolean(); toggleAnim = value ? 1f : 0f; }
    public void reset() { value = def; }
}
