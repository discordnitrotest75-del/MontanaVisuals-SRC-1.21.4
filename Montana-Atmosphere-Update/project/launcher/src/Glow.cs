// Montana Launcher - flat dark buttons (square, or slightly rounded for Play) with a soft white glow on hover and press.
using System;
using System.Drawing;
using System.Drawing.Drawing2D;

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
        // radius > 0 rounds the corners (anti-aliased); 0 keeps the launcher's square look.
        public static void Paint(Graphics g, RectangleF r, GlowAnim a, bool enabled, bool primary, int spread, float radius = 0)
        {
            if (radius > 0) { PaintRound(g, r, a, enabled, primary, spread, radius); return; }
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

        static void PaintRound(Graphics g, RectangleF r, GlowAnim a, bool enabled, bool primary, int spread, float radius)
        {
            float glow = enabled ? Math.Min(1, Math.Max(a.Hover * 0.85f, a.Press) + a.Flash * 0.5f) : 0;
            float dim = enabled ? 1 : 0.5f;
            var mode = g.SmoothingMode; g.SmoothingMode = SmoothingMode.AntiAlias;
            if (glow > 0.01f)
                for (int i = 1; i <= spread; i++)
                {
                    float fall = 1 - (i - 1f) / spread;
                    using (var ring = Rounded(RectangleF.Inflate(r, i, i), radius + i))
                    using (var pen = new Pen(Color.FromArgb((int)((primary ? 64 : 46) * glow * fall * fall), 255, 255, 255), 1f)) g.DrawPath(pen, ring);
                }
            using (var body = Rounded(r, radius))
            {
                using (var b = new SolidBrush(Color.FromArgb((int)((primary ? 190 : 165) * dim), 10, 10, 10))) g.FillPath(b, body);
                int tint = enabled ? (int)(18 * a.Hover + 34 * a.Flash) : 0;
                if (tint > 0) using (var b = new SolidBrush(Color.FromArgb(tint, 255, 255, 255))) g.FillPath(b, body);
            }
            // the border sits half a pixel inside so its 1 px line stays crisp
            using (var edge = Rounded(RectangleF.Inflate(r, -0.5f, -0.5f), radius - 0.5f))
            using (var pen = new Pen(Color.FromArgb((int)(((primary ? 96 : 60) + 120 * glow) * dim), 255, 255, 255), 1f)) g.DrawPath(pen, edge);
            g.SmoothingMode = mode;
        }

        public static GraphicsPath Rounded(RectangleF r, float rad)
        {
            var p = new GraphicsPath(); float d = Math.Min(rad * 2, Math.Min(r.Width, r.Height));
            p.AddArc(r.X, r.Y, d, d, 180, 90); p.AddArc(r.Right - d, r.Y, d, d, 270, 90);
            p.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90); p.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
            p.CloseFigure(); return p;
        }

        // Clean anti-aliased caption (Segoe UI Semibold), vertically centred in `r`; the whole string is laid out
        // by GDI+ in one call so the font's own spacing and kerning are kept. Text drawing is slow in GDI+,
        // so each text/font/colour is rendered once into a small cached bitmap.
        public static void Caption(Graphics g, string s, Font font, Color color, RectangleF r)
        {
            string key = s + "\n" + font.Name + font.Size + "\n" + color.ToArgb();
            Bitmap bmp;
            if (!captions.TryGetValue(key, out bmp))
            {
                if (captions.Count > 48) { foreach (var old in captions.Values) old.Dispose(); captions.Clear(); }   // progress labels change
                captions[key] = bmp = Render(s, font, color);
            }
            g.DrawImageUnscaled(bmp, (int)Math.Round(r.X), (int)Math.Round(r.Y + (r.Height - bmp.Height) / 2));
        }
        static readonly System.Collections.Generic.Dictionary<string, Bitmap> captions = new System.Collections.Generic.Dictionary<string, Bitmap>();
        static Bitmap Render(string s, Font font, Color color)
        {
            var fmt = StringFormat.GenericTypographic; SizeF size;
            using (var probe = new Bitmap(1, 1)) using (var m = Graphics.FromImage(probe)) size = m.MeasureString(s, font, PointF.Empty, fmt);
            var bmp = new Bitmap(Math.Max(1, (int)Math.Ceiling(size.Width) + 2), Math.Max(1, (int)Math.Ceiling(size.Height) + 2), System.Drawing.Imaging.PixelFormat.Format32bppPArgb);
            using (var g = Graphics.FromImage(bmp)) using (var b = new SolidBrush(color))
            { g.TextRenderingHint = System.Drawing.Text.TextRenderingHint.AntiAlias; g.DrawString(s, font, b, 1, 1, fmt); }
            return bmp;
        }

        public static Color Label(bool enabled, float hover) { return enabled ? Ui.Mix(Color.FromArgb(232, 232, 232), Color.White, hover) : Color.FromArgb(140, 140, 140); }
    }
}
