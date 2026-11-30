package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class TextSetting extends Setting<String> {
    private String value;
    private final String def;
    public boolean editing;

    public TextSetting(String name, String def) {
        super(name);
        this.value = def;
        this.def = def;
    }

    public String get() { return value; }
    public void set(String v) { value = v == null ? "" : v; }
    public JsonElement save() { return new JsonPrimitive(value); }
    public void load(JsonElement e) { if (e != null && e.isJsonPrimitive()) value = e.getAsString(); }
    public void reset() { value = def; }
}
