// Montana Launcher - soft white fireflies drifting over the whole wallpaper of the home hero.
using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;

namespace MontanaLauncher
{
    // GDI+ has no additive blending and per-draw alpha (ImageAttributes) is slow, so each size x alpha
    // is baked once per scale into a small premultiplied bitmap and blitted 1:1.
    sealed class FireflySprites : IDisposable
    {
        // 32 alpha steps: a slow fade never visibly steps (16 steps showed as flicker)
        public const int Sizes = 6, Alphas = 32;
        readonly Bitmap[] cells = new Bitmap[Sizes * Alphas];
        public readonly float Scale;
        public FireflySprites(float scale)
        {
            Scale = scale;
            for (int s = 0; s < Sizes; s++)
            {
                float r = Radius(s, scale);
                int side = (int)Math.Ceiling(r * 2) | 1;
                var profile = Profile(side, r);
                for (int a = 0; a < Alphas; a++) cells[s * Alphas + a] = Bake(side, profile, (a + 1f) / Alphas);
            }
        }
        // halo radius 8..22 px at 96 dpi; the bright core is ~1/7 of it
        public static float Radius(int size, float scale) { return (8f + size * 2.8f) * scale; }
        public Bitmap Get(int size, int alpha)
        {
            size = Math.Max(0, Math.Min(Sizes - 1, size)); alpha = Math.Max(0, Math.Min(Alphas - 1, alpha));
            return cells[size * Alphas + alpha];
        }
        static float[] Profile(int side, float r)
        {
            var p = new float[side * side]; float c = (side - 1) / 2f;
            for (int y = 0; y < side; y++)
                for (int x = 0; x < side; x++)
                {
                    float n = (float)Math.Sqrt((x - c) * (x - c) + (y - c) * (y - c)) / r;
                    if (n >= 1) continue;
                    float core = (float)Math.Exp(-(n / 0.14f) * (n / 0.14f)), halo = (float)Math.Pow(1 - n, 2.2);
                    p[y * side + x] = Math.Min(1f, core + halo * 0.6f);
                }
            return p;
        }
        static Bitmap Bake(int side, float[] profile, float alpha)
        {
            var bmp = new Bitmap(side, side, PixelFormat.Format32bppPArgb);
            var data = bmp.LockBits(new Rectangle(0, 0, side, side), ImageLockMode.WriteOnly, PixelFormat.Format32bppPArgb);
            var row = new int[side];
            for (int y = 0; y < side; y++)
            {
                for (int x = 0; x < side; x++) { int ia = (int)(profile[y * side + x] * alpha * 255 + 0.5f); row[x] = ia << 24 | ia << 16 | ia << 8 | ia; }
                Marshal.Copy(row, 0, data.Scan0 + y * data.Stride, side);
            }
            bmp.UnlockBits(data);
            return bmp;
        }
        public void Dispose() { foreach (var c in cells) if (c != null) c.Dispose(); }
    }

    // Time-based; Step and Draw only run while the hero is visible and the window is not minimized.
    sealed class Fireflies : IDisposable
    {
        struct P { public float X, Y, Vx, Vy, Ox, Oy, Heading, Turn, Speed, Age, Life, Phase, Rate, Size, Bright; }
        public const int MaxCount = 48;
        readonly P[] items = new P[MaxCount];
        readonly Random random = new Random(7);
        readonly Stopwatch watch = new Stopwatch();
        FireflySprites sprites;
        SizeF panel; float dpi = 1, mouseK, margin;
        RectangleF[] avoid = new RectangleF[0];
        PointF mouse; bool mouseIn;
        int count; double ema;
        Rectangle dirty;
        public int Count { get { return count; } }
        public double FrameMs { get { return ema; } }    // smoothed CPU cost of Step + Draw
        // area that changed in the last Step: the old and the new bounds of the whole swarm
        public Rectangle Dirty { get { return dirty; } }

        public void Layout(Size size, float dpiScale)
        {
            if (size.Width < 40 || size.Height < 40) return;
            bool first = panel.Width == 0;
            float sx = first ? 1 : size.Width / panel.Width, sy = first ? 1 : size.Height / panel.Height;
            panel = size; dpi = dpiScale;
            // about one firefly per 115x115 dp of wallpaper, 16..48
            count = Math.Max(16, Math.Min(MaxCount, (int)(size.Width * size.Height / (13000 * dpi * dpi))));
            float scale = (float)Math.Round(dpi * 20) / 20;
            if (sprites == null || Math.Abs(sprites.Scale - scale) > 0.01f) { if (sprites != null) sprites.Dispose(); sprites = new FireflySprites(scale); }
            margin = FireflySprites.Radius(FireflySprites.Sizes - 1, scale) + 2;
            // the window grows from a tiny size while it opens: stretch the swarm with it so it stays spread out
            for (int i = 0; i < MaxCount; i++)
                if (first) { Spawn(ref items[i]); items[i].Age = (float)random.NextDouble() * items[i].Life * 0.8f; }
                else { items[i].X *= sx; items[i].Y *= sy; }
            dirty = new Rectangle(0, 0, size.Width, size.Height);
        }
        // the Play button and title stay readable: fireflies fade while they pass behind these
        public void Avoid(params RectangleF[] rects) { avoid = rects; }

        void Spawn(ref P p)
        {
            p.X = (float)random.NextDouble() * panel.Width; p.Y = (float)random.NextDouble() * panel.Height;
            p.Vx = p.Vy = p.Ox = p.Oy = 0;
            p.Heading = (float)(random.NextDouble() * Math.PI * 2); p.Turn = 0;
            p.Speed = (6 + (float)random.NextDouble() * 10) * dpi;
            p.Age = 0; p.Life = 6 + (float)random.NextDouble() * 7;
            p.Phase = (float)(random.NextDouble() * Math.PI * 2); p.Rate = 1.2f + (float)random.NextDouble() * 1.8f;
            p.Size = (float)Math.Pow(random.NextDouble(), 1.3) * (FireflySprites.Sizes - 1);
            p.Bright = 0.65f + (float)random.NextDouble() * 0.35f;
        }

        static float Smooth(float a, float b, float x) { float t = Math.Max(0, Math.Min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }
        public void MouseMove(Point p) { mouse = p; mouseIn = true; }
        public void MouseLeave() { mouseIn = false; }

        public void Step(float dt)
        {
            if (sprites == null) return;
            watch.Restart();
            mouseK = Math.Max(0, Math.Min(1, mouseK + (mouseIn ? dt : -dt) / 0.25f));
            float radius = 100 * dpi, minX = float.MaxValue, minY = float.MaxValue, maxX = float.MinValue, maxY = float.MinValue;
            for (int i = 0; i < count; i++)
            {
                var p = items[i];
                p.Age += dt; p.Phase += p.Rate * dt;
                // wander: the heading turns smoothly at a randomly changing rate
                p.Turn += ((float)random.NextDouble() - 0.5f) * 0.55f * (float)Math.Sqrt(dt); p.Turn *= 1 - Math.Min(1, dt * 0.8f);
                p.Turn = Math.Max(-1.2f, Math.Min(1.2f, p.Turn));
                p.Heading += p.Turn * dt;
                p.X += (float)Math.Cos(p.Heading) * p.Speed * dt; p.Y += ((float)Math.Sin(p.Heading) * p.Speed - 2 * dpi) * dt;
                // mouse repulsion (1 - d/r)^2 against a damped spring that brings the offset back
                float fx = -8 * p.Ox - 4.5f * p.Vx, fy = -8 * p.Oy - 4.5f * p.Vy;
                if (mouseK > 0)
                {
                    float dx = p.X + p.Ox - mouse.X, dy = p.Y + p.Oy - mouse.Y, d = (float)Math.Sqrt(dx * dx + dy * dy);
                    if (d < radius && d > 0.01f) { float f = 1 - d / radius; f *= f * mouseK * 700 * dpi; fx += dx / d * f; fy += dy / d * f; }
                }
                p.Vx += fx * dt; p.Vy += fy * dt; p.Ox += p.Vx * dt; p.Oy += p.Vy * dt;
                float len = (float)Math.Sqrt(p.Ox * p.Ox + p.Oy * p.Oy), max = 50 * dpi;
                if (len > max) { p.Ox *= max / len; p.Oy *= max / len; }
                if (p.Age >= p.Life || p.X < -margin || p.Y < -margin || p.X > panel.Width + margin || p.Y > panel.Height + margin) Spawn(ref p);
                items[i] = p;
                float x = p.X + p.Ox, y = p.Y + p.Oy;
                minX = Math.Min(minX, x); minY = Math.Min(minY, y); maxX = Math.Max(maxX, x); maxY = Math.Max(maxY, y);
            }
            var now = count == 0 ? Rectangle.Empty : Rectangle.Ceiling(RectangleF.FromLTRB(minX - margin, minY - margin, maxX + margin, maxY + margin));
            dirty = last.IsEmpty ? now : Rectangle.Union(last, now); last = now;
            watch.Stop(); pending += watch.Elapsed.TotalMilliseconds;
        }

        // master: 0..1 fade of the whole layer (the hero's intro)
        public void Draw(Graphics g, float master)
        {
            if (sprites == null || count == 0) return;
            watch.Restart();
            var state = g.Save();
            // sub-pixel placement: whole-pixel snapping made slow fireflies hop one pixel every few frames
            g.InterpolationMode = InterpolationMode.Bilinear; g.PixelOffsetMode = PixelOffsetMode.Half;
            float border = 24 * dpi;
            for (int i = 0; i < count; i++)
            {
                var p = items[i];
                float x = p.X + p.Ox, y = p.Y + p.Oy;
                float blink = 0.5f + 0.5f * (float)Math.Sin(p.Phase);
                float life = Smooth(0, 1.5f, p.Age) * (1 - Smooth(p.Life - 2f, p.Life, p.Age));
                float wall = Smooth(0, border, Math.Min(Math.Min(x, y), Math.Min(panel.Width - x, panel.Height - y)));
                float behind = 1;
                foreach (var r in avoid)
                {
                    float o = Math.Max(Math.Max(r.Left - x, x - r.Right), Math.Max(r.Top - y, y - r.Bottom));
                    behind = Math.Min(behind, 0.25f + 0.75f * Smooth(0, 12 * dpi, o));
                }
                float a = master * life * wall * behind * p.Bright * (0.5f + 0.5f * blink);
                int level = (int)(Math.Min(1, a) * FireflySprites.Alphas + 0.5f) - 1;
                if (level < 0) continue;
                // fixed size per firefly; it pulses through its brightness only (size steps popped)
                var b = sprites.Get((int)(p.Size + 0.5f), level);
                g.DrawImage(b, new RectangleF(x - b.Width / 2f, y - b.Height / 2f, b.Width, b.Height));
            }
            g.Restore(state);
            watch.Stop(); pending += watch.Elapsed.TotalMilliseconds;
            ema = ema == 0 ? pending : ema * 0.9 + pending * 0.1; pending = 0;
        }
        Rectangle last; double pending;

        public void Dispose() { if (sprites != null) sprites.Dispose(); }
    }
}
