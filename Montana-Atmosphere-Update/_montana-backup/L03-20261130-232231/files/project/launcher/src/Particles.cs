// Montana Launcher - soft glowing particles around the Play button (replaced the square "snow").
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;

namespace MontanaLauncher
{
    // GDI+ has neither additive blending nor a cheap per-draw alpha (ImageAttributes is slow), so every
    // size x alpha x tint combination is baked once per scale into a small premultiplied bitmap and blitted 1:1.
    sealed class GlowSprites : IDisposable
    {
        public const int Sizes = 8, Alphas = 24, Tints = 2;
        readonly Bitmap[] cells = new Bitmap[Sizes * Alphas * Tints];
        public readonly float Scale;
        public GlowSprites(float scale)
        {
            Scale = scale;
            for (int s = 0; s < Sizes; s++)
            {
                float r = Radius(s, scale);
                int side = (int)Math.Ceiling(r * 2) | 1;
                var profile = Profile(side, r);
                for (int t = 0; t < Tints; t++)
                    for (int a = 0; a < Alphas; a++)
                        cells[(s * Alphas + a) * Tints + t] = Bake(side, profile, (a + 1f) / Alphas, t);
            }
        }
        // Halo radius in pixels (7..28 at 96 dpi); the bright core is ~1/8 of it.
        public static float Radius(int size, float scale) { return (7f + size * 3f) * scale; }
        public Bitmap Get(int size, int alpha, int tint)
        {
            size = Math.Max(0, Math.Min(Sizes - 1, size)); alpha = Math.Max(0, Math.Min(Alphas - 1, alpha));
            return cells[(size * Alphas + alpha) * Tints + tint];
        }
        static float[] Profile(int side, float r)
        {
            var p = new float[side * side]; float c = (side - 1) / 2f;
            for (int y = 0; y < side; y++)
                for (int x = 0; x < side; x++)
                {
                    float n = (float)Math.Sqrt((x - c) * (x - c) + (y - c) * (y - c)) / r;
                    if (n >= 1) continue;
                    float core = (float)Math.Exp(-(n / 0.12f) * (n / 0.12f)), halo = (float)Math.Pow(1 - n, 2.5);
                    p[y * side + x] = Math.Min(1f, core * 0.75f + halo * 0.45f);
                }
            return p;
        }
        static Bitmap Bake(int side, float[] profile, float alpha, int tint)
        {
            var bmp = new Bitmap(side, side, PixelFormat.Format32bppPArgb);
            var data = bmp.LockBits(new Rectangle(0, 0, side, side), ImageLockMode.WriteOnly, PixelFormat.Format32bppPArgb);
            var row = new int[side];
            // tint 1 is a faint cold white, the only hue shift that fits the monochrome palette
            float cr = tint == 0 ? 1f : 0.84f, cg = tint == 0 ? 1f : 0.91f;
            for (int y = 0; y < side; y++)
            {
                for (int x = 0; x < side; x++)
                {
                    float a = profile[y * side + x] * alpha;
                    int ia = (int)(a * 255 + 0.5f);
                    row[x] = ia << 24 | (int)(ia * cr) << 16 | (int)(ia * cg) << 8 | ia;
                }
                Marshal.Copy(row, 0, data.Scan0 + y * data.Stride, side);
            }
            bmp.UnlockBits(data);
            return bmp;
        }
        public void Dispose() { foreach (var c in cells) if (c != null) c.Dispose(); }
    }

    // Particle cloud around an anchor rectangle (Play + gear). Time-based; Step only runs while the hero animates.
    sealed class GlowField : IDisposable
    {
        sealed class P { public float X, Y, Ox, Oy, Vx, Vy, Age, Life, Phase, Rate, Size, Bright, Speed, Boost, G0x, G0y, G1x, G1y, Ghost; public int Tint; }
        public const int MaxParticles = 96;
        readonly List<P> items = new List<P>();
        readonly Random random = new Random(23);
        readonly Stopwatch watch = new Stopwatch();
        GlowSprites sprites;
        RectangleF anchor; SizeF panel; PointF center; float rx, ry, dpi = 1, time, mouseK, review;
        PointF mouse; bool mouseIn;
        int target, active;
        double ema;
        public int Active { get { return active; } }
        public double FrameMs { get { return ema; } }   // smoothed CPU cost of Step + Draw
        public Rectangle Bounds { get; private set; }

        public void Layout(RectangleF anchorRect, Size panelSize, float dpiScale)
        {
            if (panelSize.Width < 20 || panelSize.Height < 20) return;
            anchor = anchorRect; panel = panelSize; dpi = dpiScale;
            center = new PointF(anchor.X + anchor.Width / 2, anchor.Y + anchor.Height / 2);
            rx = anchor.Width / 2 + 120 * dpi; ry = anchor.Height / 2 + 100 * dpi;
            // fewer particles and smaller sprites when the window shrinks
            target = Math.Max(20, Math.Min(MaxParticles, (int)(Math.PI * rx * ry / (1500 * dpi * dpi))));
            active = ema > 1.8 ? Math.Min(Math.Max(active, 16), target) : target;
            float scale = (float)Math.Round(dpi * Math.Max(0.8f, Math.Min(1.15f, panel.Height / 520f)) * 20) / 20;
            if (sprites == null || Math.Abs(sprites.Scale - scale) > 0.01f) { if (sprites != null) sprites.Dispose(); sprites = new GlowSprites(scale); }
            float margin = GlowSprites.Radius(GlowSprites.Sizes - 1, scale) + 4;
            var box = RectangleF.FromLTRB(center.X - rx - margin, center.Y - ry - margin, center.X + rx + margin, center.Y + ry + margin);
            Bounds = Rectangle.Intersect(Rectangle.Ceiling(box), new Rectangle(0, 0, panelSize.Width, panelSize.Height));
            while (items.Count < MaxParticles) { var p = new P(); Spawn(p); p.Age = (float)random.NextDouble() * p.Life * 0.7f; items.Add(p); }
            foreach (var p in items) if (Ellipse(p.X, p.Y) > 1) { Spawn(p); p.Age = (float)random.NextDouble() * p.Life * 0.7f; }
        }

        void Spawn(P p)
        {
            double ang = random.NextDouble() * Math.PI * 2, rad = Math.Sqrt(random.NextDouble()) * 0.95;
            p.X = center.X + (float)(Math.Cos(ang) * rad * rx); p.Y = center.Y + (float)(Math.Sin(ang) * rad * ry);
            p.Ox = p.Oy = p.Vx = p.Vy = p.Boost = 0; p.G0x = p.G1x = p.X; p.G0y = p.G1y = p.Y;
            p.Age = 0; p.Life = 5 + (float)random.NextDouble() * 6;
            p.Phase = (float)(random.NextDouble() * Math.PI * 2); p.Rate = 0.8f + (float)random.NextDouble() * 1.4f;
            p.Size = (float)Math.Pow(random.NextDouble(), 1.3) * (GlowSprites.Sizes - 2);
            p.Bright = 0.5f + (float)random.NextDouble() * 0.5f; p.Speed = 0.7f + (float)random.NextDouble() * 0.6f;
            p.Tint = random.Next(3) == 0 ? 1 : 0;
        }

        float Sway(P p) { return (float)Math.Sin(p.Phase * 0.7f) * 2 * dpi; }
        float Ellipse(float x, float y) { float dx = (x - center.X) / rx, dy = (y - center.Y) / ry; return dx * dx + dy * dy; }
        static float Smooth(float a, float b, float x) { float t = Math.Max(0, Math.Min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

        public void MouseMove(Point p) { mouse = p; mouseIn = true; }
        public void MouseLeave() { mouseIn = false; }

        public void Step(float dt)
        {
            if (sprites == null) return;
            watch.Restart();
            int steps = Math.Max(1, (int)Math.Ceiling(dt / 0.034f));
            float h = dt / steps;
            for (int s = 0; s < steps; s++) Integrate(h);
            review += dt;
            if (review >= 1)   // auto downscale when the frame budget is exceeded, slow recovery otherwise
            {
                review = 0;
                if (ema > 1.8) active = Math.Max(16, (int)(active * 0.8f));
                else if (ema < 0.9 && active < target) active = Math.Min(target, active + 4);
            }
            watch.Stop(); Cost(watch.Elapsed.TotalMilliseconds, false);
        }

        void Integrate(float dt)
        {
            time += dt;
            mouseK = Math.Max(0, Math.Min(1, mouseK + (mouseIn ? dt : -dt) / 0.25f));
            float radius = 100 * dpi, k = 1f / (110 * dpi), maxOffset = 50 * dpi;
            for (int i = 0; i < active; i++)
            {
                var p = items[i];
                p.Age += dt; p.Phase += p.Rate * dt;
                // divergence-free drift: velocity is the curl of a sum-of-sines stream function
                float u = p.X * k + time * 0.13f, v = p.Y * k - time * 0.11f, w = (p.X * 0.7f - p.Y) * k * 0.6f + time * 0.07f;
                float vx = -(float)(Math.Sin(u) * Math.Sin(v)) - 0.36f * (float)Math.Cos(w);
                float vy = -(float)(Math.Cos(u) * Math.Cos(v)) - 0.25f * (float)Math.Cos(w);
                p.X += vx * 10 * dpi * p.Speed * dt; p.Y += (vy * 10 - 3) * dpi * p.Speed * dt;
                // mouse repulsion (1 - d/r)^2 on top of a damped spring back to the drift position
                float fx = -7 * p.Ox - 4.2f * p.Vx, fy = -7 * p.Oy - 4.2f * p.Vy, glow = 0;
                if (mouseK > 0)
                {
                    float dx = p.X + p.Ox - mouse.X, dy = p.Y + p.Oy - mouse.Y, d = (float)Math.Sqrt(dx * dx + dy * dy);
                    if (d < radius && d > 0.01f)
                    {
                        float f = (1 - d / radius); f *= f * mouseK; glow = f;
                        fx += dx / d * f * 650 * dpi; fy += dy / d * f * 650 * dpi;
                    }
                }
                p.Vx += fx * dt; p.Vy += fy * dt; p.Ox += p.Vx * dt; p.Oy += p.Vy * dt;
                float len = (float)Math.Sqrt(p.Ox * p.Ox + p.Oy * p.Oy);
                if (len > maxOffset) { p.Ox *= maxOffset / len; p.Oy *= maxOffset / len; }
                p.Boost += (glow * 0.35f - p.Boost) * Math.Min(1, dt * 6);
                p.Ghost += dt;
                if (p.Ghost >= 0.045f) { p.Ghost = 0; p.G1x = p.G0x; p.G1y = p.G0y; p.G0x = p.X + p.Ox + Sway(p); p.G0y = p.Y + p.Oy; }
                if (p.Age >= p.Life || Ellipse(p.X, p.Y) > 1.05f) Spawn(p);
            }
        }

        // master: 0..1 fade of the whole cloud (the hero's intro)
        public void Draw(Graphics g, bool animated, float master) { Render(g, animated, master, RectangleF.Empty); }
        // Particles seen through a glass button: larger and fainter, inside the caller's clip (the capsule).
        public void DrawFrosted(Graphics g, RectangleF area, float master) { Render(g, false, master * 0.55f, area); }

        void Render(Graphics g, bool animated, float master, RectangleF frost)
        {
            if (sprites == null || active == 0) return;
            bool frosted = !frost.IsEmpty;
            watch.Restart();
            var state = g.Save();
            g.InterpolationMode = InterpolationMode.NearestNeighbor; g.PixelOffsetMode = PixelOffsetMode.None;
            // a plain rectangle clip is much cheaper per blit than the hero's rounded path; edge fading keeps corners clean
            if (!frosted) g.SetClip(Rectangle.Intersect(Bounds, new Rectangle(1, 1, (int)panel.Width - 2, (int)panel.Height - 2)), CombineMode.Replace);
            var reach = RectangleF.Inflate(frost, 30 * dpi, 30 * dpi);
            float border = 28 * dpi;
            for (int i = 0; i < active; i++)
            {
                var p = items[i];
                float x = p.X + p.Ox + Sway(p), y = p.Y + p.Oy;
                if (frosted && !reach.Contains(x, y)) continue;
                float pulse = 0.5f + 0.5f * (float)Math.Sin(p.Phase);
                float life = Smooth(0, 1.2f, p.Age) * (1 - Smooth(p.Life - 1.6f, p.Life, p.Age));
                float edge = 1 - Smooth(0.55f, 1f, Ellipse(x, y));
                float wall = Smooth(0, border, Math.Min(Math.Min(x, y), Math.Min(panel.Width - x, panel.Height - y)));
                // keep the Play label readable: particles dim while they pass behind the buttons
                float ox = Math.Max(Math.Max(anchor.Left - x, x - anchor.Right), Math.Max(anchor.Top - y, y - anchor.Bottom));
                float behind = frosted ? 1 : 0.35f + 0.65f * Smooth(0, 14 * dpi, ox);
                float a = master * life * edge * wall * behind * p.Bright * (0.6f + 0.4f * pulse) * (1 + p.Boost);
                int level = (int)(Math.Min(1, a) * GlowSprites.Alphas + 0.5f) - 1;
                if (level < 0) continue;
                int size = (int)(p.Size * (0.85f + 0.3f * pulse) + 0.5f) + (frosted ? 2 : 0);
                float gdx = x - p.G1x, gdy = y - p.G1y;
                if (animated && gdx * gdx + gdy * gdy > 6.25f * dpi * dpi)
                {
                    Blit(g, sprites.Get(size - 2, level * 22 / 100, p.Tint), p.G1x, p.G1y);
                    Blit(g, sprites.Get(size - 1, level * 45 / 100, p.Tint), p.G0x, p.G0y);
                }
                Blit(g, sprites.Get(size, level, p.Tint), x, y);
            }
            g.Restore(state);
            watch.Stop(); Cost(watch.Elapsed.TotalMilliseconds, !frosted);
        }

        static void Blit(Graphics g, Bitmap b, float cx, float cy)
        {
            g.DrawImage(b, (int)(cx - b.Width / 2f + 0.5f), (int)(cy - b.Height / 2f + 0.5f), b.Width, b.Height);
        }

        double pending;
        void Cost(double ms, bool frameEnd)
        {
            pending += ms; if (!frameEnd) return;
            ema = ema == 0 ? pending : ema * 0.9 + pending * 0.1; pending = 0;
        }

        public void Dispose() { if (sprites != null) sprites.Dispose(); }
    }
}
