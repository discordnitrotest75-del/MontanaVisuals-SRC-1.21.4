package dev.montana.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import java.util.LinkedHashSet;
import java.util.Set;

/** Несколько галочек в одном списке (например «что скрывать»). */
public class MultiSetting extends Setting<Set<String>> {
    public final String[] options;
    private final Set<String> value = new LinkedHashSet<>();
    private final Set<String> def = new LinkedHashSet<>();
    public boolean open;
    public float openAnim;

    public MultiSetting(String name, String[] options, String... defaults) {
        super(name);
        this.options = options;
        for (String d : defaults) { def.add(d); value.add(d); }
    }

    public Set<String> get() { return value; }
    public boolean has(String o) { return value.contains(o); }
    public void set(Set<String> v) { value.clear(); value.addAll(v); }
    public void toggle(String o) { if (!value.remove(o)) value.add(o); }

    public JsonElement save() {
        JsonArray a = new JsonArray();
        for (String s : value) a.add(s);
        return a;
    }

    public void load(JsonElement e) {
        if (e == null || !e.isJsonArray()) return;
        value.clear();
        for (JsonElement x : e.getAsJsonArray()) value.add(x.getAsString());
    }

    public void reset() { set(def); }
}
