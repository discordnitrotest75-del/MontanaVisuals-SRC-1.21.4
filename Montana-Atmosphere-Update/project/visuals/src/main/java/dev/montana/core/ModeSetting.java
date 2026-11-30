package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting<String> {
    public final String[] modes;
    private int index;
    private final int def;
    public float openAnim;
    public boolean open;

    public ModeSetting(String name, String def, String... modes) {
        super(name);
        this.modes = modes;
        int d = 0;
        for (int i = 0; i < modes.length; i++) if (modes[i].equals(def)) d = i;
        this.def = d;
        this.index = d;
    }

    public String get() { return modes[index]; }
    public int index() { return index; }
    public boolean is(String m) { return modes[index].equalsIgnoreCase(m); }
    public void set(String v) { for (int i = 0; i < modes.length; i++) if (modes[i].equalsIgnoreCase(v)) index = i; }
    public void setIndex(int i) { index = Math.floorMod(i, modes.length); }
    public void cycle(int dir) { setIndex(index + dir); }
    public JsonElement save() { return new JsonPrimitive(modes[index]); }
    public void load(JsonElement e) { if (e != null && e.isJsonPrimitive()) set(e.getAsString()); }
    public void reset() { index = def; }
}
