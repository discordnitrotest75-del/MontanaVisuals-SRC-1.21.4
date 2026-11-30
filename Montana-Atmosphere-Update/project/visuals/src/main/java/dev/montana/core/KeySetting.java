package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Клавиша (GLFW key или кнопка мыши = -100 - button) + режим (переключение/удержание). */
public class KeySetting extends Setting<Integer> {
    public static final int NONE = -1;
    private int key;
    private final int def;
    public boolean hold;
    public boolean listening;

    public KeySetting(String name, int def) {
        super(name);
        this.key = def;
        this.def = def;
    }

    public Integer get() { return key; }
    public void set(Integer v) { key = v; }

    public JsonElement save() {
        JsonObject o = new JsonObject();
        o.addProperty("key", key);
        o.addProperty("hold", hold);
        return o;
    }

    public void load(JsonElement e) {
        if (e == null) return;
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("key")) key = o.get("key").getAsInt();
            if (o.has("hold")) hold = o.get("hold").getAsBoolean();
        } else if (e.isJsonPrimitive()) key = e.getAsInt();
    }

    public void reset() { key = def; hold = false; }
}
