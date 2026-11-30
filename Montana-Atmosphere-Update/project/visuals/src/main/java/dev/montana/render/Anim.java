package dev.montana.render;

/** Плавные анимации, не зависящие от FPS. */
public final class Anim {
    private static long last = System.nanoTime();
    private static float dt = 0.016f;
    public static float speedMul = 1f;

    private Anim() {}

    /** Вызывать раз в кадр. */
    public static void frame() {
        long now = System.nanoTime();
        dt = dev.montana.fx.RenderSafety.delta((now - last) / 1e9f);
        last = now;
    }

    public static float dt() { return dt; }

    /** Экспоненциальное приближение к цели; speed ~ 10 = быстро. */
    public static float to(float cur, float target, float speed) {
        return dev.montana.fx.RenderSafety.follow(cur,target,speed,speedMul,dt);
    }

    public static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    public static float easeOutCubic(float t) { t = clamp01(t); float f = 1 - t; return 1 - f * f * f; }
    public static float easeInOut(float t) { t = clamp01(t); return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2; }
    public static float easeOutBack(float t) { t = clamp01(t); float c1 = 1.70158f, c3 = c1 + 1; return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2); }
    public static float easeOutElastic(float t) {
        t = clamp01(t);
        if (t == 0 || t == 1) return t;
        return (float) (Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * (2 * Math.PI / 3)) + 1);
    }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
}
