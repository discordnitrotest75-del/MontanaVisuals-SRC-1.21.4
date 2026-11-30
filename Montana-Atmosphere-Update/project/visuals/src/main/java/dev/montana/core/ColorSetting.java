package dev.montana.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.montana.render.Colors;

/**
 * Цвет с тремя режимами: цвет клиента (акцент темы), радуга, свой цвет из палитры.
 * Альфа хранится отдельно и применяется во всех режимах.
 */
public class ColorSetting extends Setting<Integer> {
    public enum Mode { CLIENT, RAINBOW, CUSTOM, GRADIENT }

    public Mode mode;
    private int rgb;
    public int rgb2;
    public float alpha;
    public float rainbowSpeed = 1f;
    private final Mode defMode;
    private final int defRgb;
    private final float defAlpha;

    public ColorSetting(String name, Mode mode, int argb) {
        super(name);
        this.mode = Mode.CUSTOM;
        this.rgb = 0xFFFFFF;
        this.rgb2 = 0xFFFFFF;
        this.alpha = ((argb >>> 24) & 255) / 255f;
        if (alpha == 0) alpha = 1f;
        this.defMode = this.mode;
        this.defRgb = rgb;
        this.defAlpha = alpha;
    }

    public ColorSetting(String name) {
        this(name, Mode.CLIENT, 0xFFFFFFFF);
    }

    /** Цвет для конкретного места (offset 0..1 сдвигает радугу/градиент, чтобы эффекты переливались). */
    public int get(float offset) {
        int c;
        switch (mode) {
            case RAINBOW -> c = Colors.rainbow(offset, rainbowSpeed);
            case CUSTOM -> c = rgb;
            case GRADIENT -> c = Colors.lerpRgb(rgb, rgb2, 0.5f + 0.5f * (float) Math.sin((System.currentTimeMillis() % 100000L) / 1000.0 * rainbowSpeed * 2.0 + offset * Math.PI * 2));
            default -> c = Colors.accent(offset);
        }
        return Colors.withAlphaF(c, alpha);
    }

    public Integer get() { return get(0f); }

    public int rgb() { return rgb; }
    public void setRgb(int v) { rgb = v & 0xFFFFFF; if(mode!=Mode.GRADIENT)mode=Mode.CUSTOM; }
    public void setMode(Mode value) { if(value!=null)mode=value; }
    public void set(Integer v) { rgb = v & 0xFFFFFF; alpha = ((v >>> 24) & 255) / 255f; mode = Mode.CUSTOM; }

    public JsonElement save() {
        JsonObject o = new JsonObject();
        o.addProperty("mode", mode.name());
        o.addProperty("rgb", rgb);
        o.addProperty("rgb2", rgb2);
        o.addProperty("alpha", alpha);
        o.addProperty("speed", rainbowSpeed);
        return o;
    }

    public void load(JsonElement e) {
        if (e == null || !e.isJsonObject()) return;
        JsonObject o = e.getAsJsonObject();
        // A partial settings update with RGB but no explicit mode must never inherit CLIENT.
        try { if (o.has("mode")) setMode(Mode.valueOf(o.get("mode").getAsString()));
              else if(o.has("rgb")&&mode!=Mode.GRADIENT)mode=Mode.CUSTOM; } catch (Exception ignored) {}
        if (o.has("rgb")) rgb = o.get("rgb").getAsInt() & 0xFFFFFF;
        if (o.has("rgb2")) rgb2 = o.get("rgb2").getAsInt() & 0xFFFFFF;
        if (o.has("alpha")) alpha = dev.montana.fx.RenderSafety.bounded(o.get("alpha").getAsFloat(),defAlpha,0,1);
        if (o.has("speed")) rainbowSpeed = dev.montana.fx.RenderSafety.bounded(o.get("speed").getAsFloat(),1,.05f,10);
    }

    public void reset() { mode = defMode; rgb = defRgb; rgb2 = defRgb; alpha = defAlpha; rainbowSpeed = 1f; }
}
