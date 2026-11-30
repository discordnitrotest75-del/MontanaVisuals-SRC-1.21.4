package dev.montana.render;

import dev.montana.modules.ThemeModule;

public final class Colors {
    private Colors() {}

    public static int argb(int a, int r, int g, int b) { return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b); }
    public static int clamp(int v) { return v < 0 ? 0 : Math.min(255, v); }
    public static int alpha(int c) { return c >>> 24; }
    public static int withAlpha(int c, int a) { return (clamp(a) << 24) | (c & 0xFFFFFF); }
    public static int withAlphaF(int c, float a) { return withAlpha(c, (int) (a * 255f + 0.5f)); }
    public static int mulAlpha(int c, float k) { return withAlpha(c, (int) ((c >>> 24) * Math.max(0f, Math.min(1f, k)))); }
    public static float r(int c) { return (c >> 16 & 255) / 255f; }
    public static float g(int c) { return (c >> 8 & 255) / 255f; }
    public static float b(int c) { return (c & 255) / 255f; }
    public static float a(int c) { return (c >>> 24) / 255f; }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int lerpRgb(int a, int b, float t) { return lerp(a | 0xFF000000, b | 0xFF000000, t) & 0xFFFFFF; }

    public static int brighten(int c, float k) {
        int r = (int) ((c >> 16 & 255) * k), g = (int) ((c >> 8 & 255) * k), b = (int) ((c & 255) * k);
        return (c & 0xFF000000) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int hsv(float h, float s, float v) {
        return java.awt.Color.HSBtoRGB(h, s, v) & 0xFFFFFF;
    }

    public static float[] toHsv(int rgb) {
        return java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
    }

    public static double time() { return (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000.0; }

    public static int rainbow(float offset, float speed) {
        float h = (float) ((time() * 0.12 * speed + offset) % 1.0);
        return hsv(h, 0.62f, 1f);
    }

    /** Акцент клиента с переливом (offset 0..1). */
    public static int accent(float offset) {
        ThemeModule t = ThemeModule.I;
        int a = t != null ? t.accent() : 0x2E8BFF;
        int b = t != null ? t.accent2() : 0x22D3EE;
        float k = 0.5f + 0.5f * (float) Math.sin(time() * 1.6 + offset * Math.PI * 2);
        return lerpRgb(a, b, k);
    }

    public static int accent() { return (ThemeModule.I != null ? ThemeModule.I.accent() : 0x2E8BFF) | 0xFF000000; }
    public static int accent2() { return (ThemeModule.I != null ? ThemeModule.I.accent2() : 0x22D3EE) | 0xFF000000; }
}
