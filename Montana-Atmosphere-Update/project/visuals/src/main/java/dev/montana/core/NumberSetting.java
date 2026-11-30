package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    public final double min, max, step;
    private double value;
    private final double def;
    public String suffix = "";
    public float drawValue = Float.NaN;

    public NumberSetting(String name, double min, double max, double step, double def) {
        super(name);
        this.min = min;
        this.max = max;
        this.step = step;
        this.def = def;
        this.value = def;
    }

    public NumberSetting suffix(String s) { this.suffix = s; return this; }

    public Double get() { return value; }
    public float f() { return (float) value; }
    public int i() { return (int) Math.round(value); }
    public double d() { return value; }

    public void set(Double v) {
        double x = v==null||!Double.isFinite(v)?def:Math.max(min, Math.min(max, v));
        if (step > 0) x = Math.round((x - min) / step) * step + min;
        x = Math.max(min, Math.min(max, x));
        value = Math.round(x * 10000.0) / 10000.0;
    }

    public double norm() { return (value - min) / (max - min); }

    public String display() {
        if (step >= 1) return (long) Math.round(value) + suffix;
        if (step >= 0.1) return String.format(java.util.Locale.ROOT, "%.1f", value) + suffix;
        return String.format(java.util.Locale.ROOT, "%.2f", value) + suffix;
    }

    public JsonElement save() { return new JsonPrimitive(value); }
    public void load(JsonElement e) { if (e != null && e.isJsonPrimitive()) set(e.getAsDouble()); }
    public void reset() { value = def; }
}
