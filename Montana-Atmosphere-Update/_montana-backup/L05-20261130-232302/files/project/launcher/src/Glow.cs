// Montana Launcher - flat dark buttons with square corners and a soft white glow on hover and press.
using System;
using System.Drawing;

namespace MontanaLauncher
{
    // Time-based button state: hover 160 ms, press 90 ms, press flash 250 ms. Values are eased for drawing.
    sealed class GlowAnim
    {
        float h, p, f;
        public float Hover { get { return Ease.InOut(h); } }
        public float Press { get { return Ease.Out(p); } }
        public float Flash { get { return f * f; } }
        public void Pulse() { if (Glow.Motion) f = 1; }
        // Returns true while anything still moves.
        public bool Step(float dt, bool hot, bool down)
        {
            float th = hot ? 1 : 0, tp = down ? 1 : 0;
            if (!Glow.Motion) { h = th; p = tp; f = 0; return false; }
            h = Toward(h, th, dt / 0.16f); p = Toward(p, tp, dt / 0.09f); f = Math.Max(0, f - dt / 0.25f);
            return h != th || p != tp || f > 0;
        }
        static float Toward(float v, float target, float step) { return v < target ? Math.Min(target, v + step) : Math.Max(target, v - step); }
    }

    static class Glow
    {
        // Settings "Анимации" off = low graphics: states switch instantly, no press flash.
        public static bool Motion = true;

        // Body, border and outer glow; the caller draws the label. The glow takes `spread` px around `r`.
        public static void Paint(Graphics g, RectangleF r, GlowAnim a, bool enabled, bool primary, int spread)
        {
            float glow = enabled ? Math.Min(1, Math.Max(a.Hover * 0.85f, a.Press) + a.Flash * 0.5f) : 0;
            float dim = enabled ? 1 : 0.5f;
            if (glow > 0.01f)
                for (int i = 1; i <= spread; i++)
                {
                    float fall = 1 - (i - 1f) / spread;
                    using (var pen = new Pen(Color.FromArgb((int)((primary ? 64 : 46) * glow * fall * fall), 255, 255, 255), 1f))
                        g.DrawRectangle(pen, r.X - i, r.Y - i, r.Width + 2 * i, r.Height + 2 * i);
                }
            // slightly transparent near-black body: the wallpaper and particles stay faintly visible behind it
            using (var b = new SolidBrush(Color.FromArgb((int)((primary ? 190 : 165) * dim), 10, 10, 10))) g.FillRectangle(b, r);
            int tint = enabled ? (int)(18 * a.Hover + 34 * a.Flash) : 0;
            if (tint > 0) using (var b = new SolidBrush(Color.FromArgb(tint, 255, 255, 255))) g.FillRectangle(b, r);
            using (var pen = new Pen(Color.FromArgb((int)(((primary ? 96 : 60) + 120 * glow) * dim), 255, 255, 255), 1f))
                g.DrawRectangle(pen, r.X, r.Y, r.Width, r.Height);
        }

        public static Color Label(bool enabled, float hover) { return enabled ? Ui.Mix(Color.FromArgb(232, 232, 232), Color.White, hover) : Color.FromArgb(140, 140, 140); }
    }
}
