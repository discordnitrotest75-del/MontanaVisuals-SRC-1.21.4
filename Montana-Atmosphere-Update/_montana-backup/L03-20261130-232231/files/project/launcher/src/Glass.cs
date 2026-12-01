// Montana Launcher - "Liquid Glass" surfaces: frosted translucent capsules with rim light, used by every button.
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;

namespace MontanaLauncher
{
    // Time-based button state: hover 180 ms, press 90 ms, press flash 250 ms. Values are eased for drawing.
    sealed class GlassAnim
    {
        float h, p, f;
        public float Hover { get { return Ease.InOut(h); } }
        public float Press { get { return Ease.Out(p); } }
        public float Flash { get { return f * f; } }
        public void Pulse() { if (Glass.Motion) f = 1; }
        // Capsule scale: grows to `grow` on hover (1.02-1.05), 0.98 while pressed.
        public float Scale(float grow) { if (!Glass.Motion) return 1; float s = 1 + (grow - 1) * Hover; return s + (0.98f - s) * Press; }
        // Returns true while anything still moves.
        public bool Step(float dt, bool hot, bool down)
        {
            float th = hot ? 1 : 0, tp = down ? 1 : 0;
            if (!Glass.Motion) { h = th; p = tp; f = 0; return false; }
            h = Toward(h, th, dt / 0.18f); p = Toward(p, tp, dt / 0.09f); f = Math.Max(0, f - dt / 0.25f);
            return h != th || p != tp || f > 0;
        }
        static float Toward(float v, float target, float step) { return v < target ? Math.Min(target, v + step) : Math.Max(target, v - step); }
    }

    static class Glass
    {
        // Settings "Анимации" off = low graphics: no backdrop blur, no scaling, instant states.
        public static bool Motion = true;

        public static RectangleF Scaled(RectangleF rest, float scale)
        {
            float w = rest.Width * scale, h = rest.Height * scale;
            return new RectangleF(rest.X + (rest.Width - w) / 2, rest.Y + (rest.Height - h) / 2, w, h);
        }

        // Cheap backdrop blur for a cached background: shrink 12x with box filtering, scale back up bicubic.
        public static Bitmap Blur(Bitmap source)
        {
            int w = source.Width, h = source.Height, sw = Math.Max(2, w / 12), sh = Math.Max(2, h / 12);
            var result = new Bitmap(w, h, PixelFormat.Format32bppPArgb);
            using (var small = new Bitmap(sw, sh, PixelFormat.Format32bppPArgb))
            using (var wrap = new ImageAttributes())
            {
                wrap.SetWrapMode(WrapMode.TileFlipXY);   // no dark fringe at the edges
                using (var g = Graphics.FromImage(small)) { g.InterpolationMode = InterpolationMode.HighQualityBilinear; g.DrawImage(source, new Rectangle(0, 0, sw, sh), 0, 0, w, h, GraphicsUnit.Pixel, wrap); }
                using (var g = Graphics.FromImage(result)) { g.InterpolationMode = InterpolationMode.HighQualityBicubic; g.PixelOffsetMode = PixelOffsetMode.HighQuality; g.DrawImage(small, new Rectangle(0, 0, w, h), 0, 0, sw, sh, GraphicsUnit.Pixel, wrap); }
            }
            return result;
        }

        // Paints the capsule body; the caller draws the label on top. `backdrop` is a pre-blurred copy of what
        // lies behind, in the same coordinates as `r` (null on solid backgrounds or with Motion off).
        // `behind` is an optional hook to draw live content (particles) between the backdrop and the frost.
        public static void Paint(Graphics g, RectangleF r, float radius, Bitmap backdrop, GlassAnim a, bool enabled, bool primary, Action<GraphicsPath> behind)
        {
            float hover = enabled ? a.Hover : 0, flash = enabled ? a.Flash : 0, dim = enabled ? 1 : 0.45f;
            radius = Math.Min(radius, Math.Min(r.Width, r.Height) / 2);
            using (var path = Ui.Round(r, radius))
            {
                if (hover > 0.01f)   // soft outer glow
                    for (int i = 1; i <= 3; i++)
                        using (var pen = new Pen(Color.FromArgb((int)((30 - i * 8) * hover), 255, 255, 255), 1.5f))
                        using (var p = Ui.Round(RectangleF.Inflate(r, i * 1.4f, i * 1.4f), radius + i * 1.4f)) g.DrawPath(pen, p);
                var state = g.Save();
                g.SetClip(path, CombineMode.Intersect);
                if (backdrop != null && Motion)
                {
                    // slight magnification of the blurred backdrop reads as refraction through a thick lens
                    var src = RectangleF.Inflate(r, -r.Width * 0.03f, -r.Height * 0.06f);
                    g.InterpolationMode = InterpolationMode.Bilinear;   // the source is already blurred; bicubic adds nothing
                    g.DrawImage(backdrop, r, src, GraphicsUnit.Pixel);
                    if (behind != null) behind(path);
                }
                // dark base keeps white labels readable on any wallpaper, white frost on top of it
                using (var b = new SolidBrush(Color.FromArgb((int)(92 * dim), 0, 0, 0))) g.FillPath(b, path);
                int top = (int)(((primary ? 96 : 38) + 22 * hover) * dim), bottom = (int)(((primary ? 50 : 14) + 10 * hover) * dim);
                using (var b = new LinearGradientBrush(RectangleF.Inflate(r, 0, 1), Color.FromArgb(top, 255, 255, 255), Color.FromArgb(bottom, 255, 255, 255), 90f)) g.FillPath(b, path);
                // inner highlight on the upper half and a faint caustic along the bottom
                var sheen = new RectangleF(r.X, r.Y, r.Width, r.Height * 0.5f);
                using (var b = new LinearGradientBrush(RectangleF.Inflate(sheen, 0, 1), Color.FromArgb((int)((46 + 24 * hover) * dim), 255, 255, 255), Color.FromArgb(0, 255, 255, 255), 90f)) g.FillRectangle(b, sheen);
                var caustic = new RectangleF(r.X, r.Bottom - r.Height * 0.3f, r.Width, r.Height * 0.3f);
                using (var b = new LinearGradientBrush(RectangleF.Inflate(caustic, 0, 1), Color.FromArgb(0, 255, 255, 255), Color.FromArgb((int)(22 * dim), 255, 255, 255), 90f)) g.FillRectangle(b, caustic);
                if (flash > 0.01f)
                    using (var b = new PathGradientBrush(path) { CenterColor = Color.FromArgb((int)(110 * flash), 255, 255, 255), SurroundColors = new[] { Color.FromArgb(0, 255, 255, 255) } }) g.FillPath(b, path);
                g.Restore(state);
                // barely visible chromatic fringe: cold on the left, warm on the right
                if (enabled)
                {
                    using (var pen = new Pen(Color.FromArgb(34, 140, 200, 255), 1f)) using (var p = Ui.Round(new RectangleF(r.X - 0.6f, r.Y, r.Width, r.Height), radius)) g.DrawPath(pen, p);
                    using (var pen = new Pen(Color.FromArgb(30, 255, 190, 150), 1f)) using (var p = Ui.Round(new RectangleF(r.X + 0.6f, r.Y, r.Width, r.Height), radius)) g.DrawPath(pen, p);
                }
                // rim light: bright on top, dimmer at the sides, catches light again at the bottom
                using (var rim = new LinearGradientBrush(RectangleF.Inflate(r, 0, 1), Color.White, Color.White, 90f))
                {
                    int t = (int)(((primary ? 200 : 150) + 55 * hover) * dim), m = (int)((36 + 30 * hover) * dim), btm = (int)((80 + 40 * hover) * dim);
                    rim.InterpolationColors = new ColorBlend { Colors = new[] { Color.FromArgb(t, 255, 255, 255), Color.FromArgb(m, 255, 255, 255), Color.FromArgb(btm, 255, 255, 255) }, Positions = new[] { 0f, 0.55f, 1f } };
                    using (var pen = new Pen(rim, 1f)) using (var p = Ui.Round(RectangleF.Inflate(r, -0.5f, -0.5f), Math.Max(0, radius - 0.5f))) g.DrawPath(pen, p);
                }
            }
        }

        public static Color Label(bool enabled, float hover) { return enabled ? Ui.Mix(Color.FromArgb(235, 235, 235), Color.White, hover) : Color.FromArgb(150, 150, 150); }
    }
}
