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

    /** CSS-style cubic-bezier(x1, y1, x2, y2) easing; solves x(u) = t with a few Newton steps, then bisection as a fallback. */
    public static float bezier(float x1, float y1, float x2, float y2, float t) {
        t = clamp01(t);
        if (t == 0 || t == 1) return t;
        float u = t;
        for (int i = 0; i < 6; i++) {
            float x = cubic(x1, x2, u) - t, dx = 3 * (1 - u) * (1 - u) * x1 + 6 * (1 - u) * u * (x2 - x1) + 3 * u * u * (1 - x2);
            if (Math.abs(x) < 1e-4f) return cubic(y1, y2, u);
            if (Math.abs(dx) < 1e-5f) break;
            u = clamp01(u - x / dx);
        }
        float lo = 0, hi = 1;
        for (int i = 0; i < 20; i++) { u = (lo + hi) / 2; if (cubic(x1, x2, u) < t) lo = u; else hi = u; }
        return cubic(y1, y2, u);
    }

    private static float cubic(float p1, float p2, float u) { float v = 1 - u; return 3 * v * v * u * p1 + 3 * v * u * u * p2 + u * u * u; }
}
