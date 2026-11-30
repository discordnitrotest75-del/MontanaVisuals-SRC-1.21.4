// Montana Launcher - visuals: version wallpaper scene, hero with the Play button, avatars, logo.
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Windows.Forms;
using WTimer = System.Windows.Forms.Timer;

namespace MontanaLauncher
{
    static class Ease
    {
        public static float Out(float t) { t = Math.Max(0, Math.Min(1, t)); return 1 - (1 - t) * (1 - t) * (1 - t); }
        public static float InOut(float t) { t = Math.Max(0, Math.Min(1, t)); return t < 0.5f ? 4 * t * t * t : 1 - (float)Math.Pow(-2 * t + 2, 3) / 2; }
    }

    static class Avatar
    {
        public static void Draw(Graphics g, Account a, RectangleF r, float rad)
        {
            using (var p = Ui.Round(r, Math.Min(rad, 4)))
            {
                Image img = a == null ? null : Heads.Get(a);
                if (img != null)
                {
                    var st = g.Save();
                    g.SetClip(p);
                    g.InterpolationMode = InterpolationMode.NearestNeighbor;
                    g.PixelOffsetMode = PixelOffsetMode.Half;
                    g.DrawImage(img, r);
                    g.Restore(st);
                }
                else
                {
                    using (var b = new SolidBrush(Color.White)) g.FillPath(b, p);
                    string ch = a == null || string.IsNullOrEmpty(a.Name) ? "?" : a.Name.Substring(0, 1).ToUpperInvariant();
                    Pixel.Draw(g, ch, Math.Max(1, (float)Math.Floor(r.Height / 12)), Color.Black, r, StringAlignment.Center);
                }
            }
        }
    }

    // Pixel "M" logo, solid white
    static class Logo
    {
        static readonly string[] M = { "X.....X", "XX...XX", "X.X.X.X", "X..X..X", "X.....X" };
        public static float Width(float h) { return h / 5f * 7f; }
        public static void Draw(Graphics g, float x, float y, float h) { Draw(g, x, y, h, Color.White); }
        public static void Draw(Graphics g, float x, float y, float h, Color color)
        {
            float c = Math.Max(1, (float)Math.Round(h / 5f));
            x = (float)Math.Round(x); y = (float)Math.Round(y);
            var old = g.SmoothingMode; g.SmoothingMode = SmoothingMode.None;
            using (var b = new SolidBrush(color))
                for (int i = 0; i < 5; i++)
                    for (int j = 0; j < 7; j++)
                        if (M[i][j] == 'X') g.FillRectangle(b, x + j * c, y + i * c, c, c);
            g.SmoothingMode = old;
        }
    }

    // Icon keys for Icons.Draw (PixelUI.cs).
    static class Glyphs
    {
        public const string Home = "home", Mods = "layers", Gear = "gear", Folder = "folder", User = "user", Add = "add",
            Close = "close", Min = "min", Max = "max", Key = "key", Check = "check", Delete = "delete", Refresh = "refresh",
            Search = "search", Down = "down", Right = "right", Globe = "globe", Game = "game", Paste = "paste", Doc = "doc",
            Brush = "image", Send = "send", Versions = "layers", Play = "play";
    }

    class Flake { public float X, Y, R, Speed, Drift, Phase; public int A; }

    // Wallpapers: one per Minecraft version the launcher supports, plus an optional custom image.
    static class Artwork
    {
        // Embedded by build-launcher.ps1 as art/winter.jpg; now the monochrome forest wallpaper for 1.21.4.
        public static readonly Image Winter = Load("art/winter.jpg");
        static readonly string[][] VersionArt = { new[] { Cfg.McVersion, "art/winter.jpg" } };
        static Image custom;
        public static int Revision;
        public static bool HasCustom { get { return custom != null; } }
        public static Image Selected(bool winter) { return custom ?? Winter; }
        // Built-in wallpaper of a version (custom wallpaper is not applied to version cards).
        public static Image ForVersion(string version)
        {
            foreach (var v in VersionArt) if (v[0] == version) return v[1] == "art/winter.jpg" ? Winter : Load(v[1]) ?? Winter;
            return Winter;
        }
        public static void SetCustom(bool enabled)
        {
            Image next = null;
            if (enabled) try
            {
                string path = System.IO.Path.Combine(Cfg.Root, "wallpaper.png");
                if (System.IO.File.Exists(path) && new System.IO.FileInfo(path).Length <= 16L * 1024 * 1024)
                using (var stream = System.IO.File.OpenRead(path)) using (var image = Image.FromStream(stream))
                { if (image.Width <= 4096 && image.Height <= 4096) next = new Bitmap(image); }
            } catch { }
            if (next == null && custom == null) return; // nothing changed: avoid rebuilding the scene
            var old = custom; custom = next; Revision++; if (old != null) old.Dispose();
        }
        static Image Load(string name)
        {
            using (var stream = System.Reflection.Assembly.GetExecutingAssembly().GetManifestResourceStream(name))
            { if (stream == null) return null; using (var image = Image.FromStream(stream)) return new Bitmap(image); }
        }
        public static void Cover(Graphics g, Image image, RectangleF rect)
        {
            if (image == null || rect.Width <= 0 || rect.Height <= 0) return;
            float scale = Math.Max(rect.Width / image.Width, rect.Height / image.Height);
            float w = rect.Width / scale, h = rect.Height / scale;
            g.DrawImage(image, rect, new RectangleF((image.Width - w) / 2, (image.Height - h) / 2, w, h), GraphicsUnit.Pixel);
        }
        // Black / white treatment for any image (custom wallpapers are shown in monochrome too).
        public static readonly ImageAttributes Mono = MakeMono();
        static ImageAttributes MakeMono()
        {
            var m = new ColorMatrix(new[] {
                new[] { 0.299f, 0.299f, 0.299f, 0, 0 }, new[] { 0.587f, 0.587f, 0.587f, 0, 0 }, new[] { 0.114f, 0.114f, 0.114f, 0, 0 },
                new[] { 0f, 0, 0, 1, 0 }, new[] { 0f, 0, 0, 0, 1 } });
            var a = new ImageAttributes(); a.SetColorMatrix(m); return a;
        }
        public static void CoverMono(Graphics g, Image image, RectangleF rect)
        {
            if (image == null || rect.Width <= 0 || rect.Height <= 0) return;
            float scale = Math.Max(rect.Width / image.Width, rect.Height / image.Height);
            float w = rect.Width / scale, h = rect.Height / scale;
            g.DrawImage(image, Rectangle.Round(rect), (image.Width - w) / 2, (image.Height - h) / 2, w, h, GraphicsUnit.Pixel, Mono);
        }
    }

    // Wallpaper scene: static layers are pre-rendered once per size; each frame only draws the cached bitmap and particles.
    class Scene : IDisposable
    {
        Bitmap background;
        Size size;
        bool winter, builtWinter; int builtArtworkRevision = -1;
        public bool Snow;   // "particles" setting: slow drifting dust in the light
        public bool Winter { get { return winter; } set { if (winter != value) { winter = value; Build(); } } }
        readonly List<Flake> flakes = new List<Flake>();
        readonly Random random = new Random(17);
        public void Dispose() { if (background != null) background.Dispose(); }
        public void Resize(Size value) { if (size == value) return; size = value; Build(); }
        void Build()
        {
            if (size.Width < 20 || size.Height < 20) return;
            if (background != null) background.Dispose();
            background = new Bitmap(size.Width, size.Height, PixelFormat.Format32bppPArgb); builtWinter = winter; builtArtworkRevision = Artwork.Revision;
            using (var g = Graphics.FromImage(background))
            {
                g.Clear(Theme.Bg); g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                var rect = new RectangleF(0, 0, size.Width, size.Height);
                Artwork.CoverMono(g, Artwork.Selected(winter), rect);
                // readable left side and bottom, light kept on the right
                var left = new RectangleF(0, 0, size.Width * 0.62f, size.Height);
                using (var shade = new LinearGradientBrush(new RectangleF(left.X - 1, 0, left.Width + 2, size.Height), Color.FromArgb(185, 0, 0, 0), Color.FromArgb(0, 0, 0, 0), 0f)) g.FillRectangle(shade, left);
                var bottom = new RectangleF(0, size.Height * 0.45f, size.Width, size.Height * 0.55f + 1);
                using (var shade = new LinearGradientBrush(new RectangleF(0, bottom.Y - 1, size.Width, bottom.Height + 2), Color.FromArgb(0, 0, 0, 0), Color.FromArgb(215, 0, 0, 0), 90f)) g.FillRectangle(shade, bottom);
            }
            flakes.Clear();
            for (int i = 0; i < 36; i++) flakes.Add(new Flake { X = (float)random.NextDouble() * size.Width, Y = (float)random.NextDouble() * size.Height, R = 1 + random.Next(2), Speed = 6 + random.Next(12), Drift = 4 + random.Next(8), Phase = random.Next(6), A = 40 + random.Next(110) });
        }
        public void Step(float dt)
        {
            if (!Snow) return;
            foreach (var f in flakes) { f.Y -= f.Speed * dt; f.Phase += dt * 0.6f; if (f.Y < -5) { f.Y = size.Height + 5; f.X = (float)random.NextDouble() * size.Width; } }
        }
        public void Draw(Graphics g, float t, bool animate)
        {
            if (background == null || builtWinter != winter || builtArtworkRevision != Artwork.Revision) Build();
            if (background != null) g.DrawImageUnscaled(background, 0, 0);
            if (Snow)
            {
                var mode = g.SmoothingMode; g.SmoothingMode = SmoothingMode.None;
                using (var brush = new SolidBrush(Color.White))
                    foreach (var f in flakes)
                    {
                        int a = (int)(f.A * (0.55 + 0.45 * Math.Sin(f.Phase * 2.3)));
                        brush.Color = Color.FromArgb(Math.Max(0, Math.Min(255, a)), 255, 255, 255);
                        g.FillRectangle(brush, (float)Math.Round(f.X + Math.Sin(f.Phase) * f.Drift), (float)Math.Round(f.Y), f.R * 2, f.R * 2);
                    }
                g.SmoothingMode = mode;
            }
        }
    }

    class HeroPanel : Fx
    {
        public readonly Scene Scene = new Scene();
        public bool Animated = true, StatusError, Busy;
        public string Title = "ИГРАТЬ", Sub = "", Status = "";
        public double Progress = -1;
        public event Action PlayClick, GearClick;
        readonly WTimer timer = new WTimer();
        readonly Stopwatch clock = Stopwatch.StartNew();
        float last, hover, hoverGear, intro = 0;
        bool hot, hotGear;
        public HeroPanel()
        {
            TabStop = true; AccessibleName = "Играть"; AccessibleRole = AccessibleRole.PushButton;
            timer.Interval = 33; timer.Tick += (s, e) => Frame();
        }
        public void SetFps(bool smooth) { timer.Interval = smooth ? 16 : 33; }
        RectangleF ButtonRect { get { return new RectangleF(32, Height - 104, Math.Min(260, Math.Max(120, Width - 132)), 52); } }
        RectangleF GearRect { get { var b = ButtonRect; return new RectangleF(b.Right + 8, b.Y, 52, 52); } }
        bool Moving { get { return Math.Abs((hot && !Busy ? 1 : 0) - hover) > 0.01f || Math.Abs((hotGear ? 1 : 0) - hoverGear) > 0.01f || intro < 1; } }
        public void UpdateAnimation()
        {
            var form = FindForm();
            bool show = Visible && form != null && form.Visible && form.WindowState != FormWindowState.Minimized;
            bool want = show && (Busy || (Animated && Scene.Snow) || Moving);
            if (want && !timer.Enabled) last = (float)clock.Elapsed.TotalSeconds;
            timer.Enabled = want;
        }
        protected override void OnVisibleChanged(EventArgs e) { base.OnVisibleChanged(e); UpdateAnimation(); }
        void Frame()
        {
            float now = (float)clock.Elapsed.TotalSeconds, dt = Math.Min(0.1f, now - last); last = now;
            var form = FindForm(); if (!Visible || form == null || !form.Visible || form.WindowState == FormWindowState.Minimized) { UpdateAnimation(); return; }
            bool introRunning = intro < 1;
            intro = Animated ? Math.Min(1, intro + dt / 0.45f) : 1;
            hover = Ui.Approach(hover, hot && !Busy ? 1 : 0, dt, 12);
            hoverGear = Ui.Approach(hoverGear, hotGear ? 1 : 0, dt, 12);
            if (Animated) Scene.Step(dt);
            if ((Animated && Scene.Snow) || introRunning) Invalidate();
            else Invalidate(Rectangle.Ceiling(RectangleF.Inflate(RectangleF.Union(ButtonRect, GearRect), 8, 8)));
            UpdateAnimation();
        }
        protected override void OnResize(EventArgs e) { base.OnResize(e); Scene.Resize(Size); Invalidate(); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            bool h = ButtonRect.Contains(e.Location), hg = GearRect.Contains(e.Location);
            if (h != hot || hg != hotGear) { hot = h; hotGear = hg; Cursor = (!Busy && hot) || hotGear ? Cursors.Hand : Cursors.Default; UpdateAnimation(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { hot = hotGear = false; Cursor = Cursors.Default; UpdateAnimation(); base.OnMouseLeave(e); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left) { if (hot && !Busy && PlayClick != null) PlayClick(); else if (hotGear && GearClick != null) GearClick(); }
            base.OnMouseClick(e);
        }
        protected override bool IsInputKey(Keys keyData) { return keyData == Keys.Space || keyData == Keys.Enter || base.IsInputKey(keyData); }
        protected override void OnKeyDown(KeyEventArgs e) { if ((e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) && !Busy && PlayClick != null) { PlayClick(); e.Handled = true; } base.OnKeyDown(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void Dispose(bool disposing) { if (disposing) { timer.Dispose(); Scene.Dispose(); } base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            if (Width < 5 || Height < 5) return;
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var rect = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            float k = Ease.Out(intro), lift = (1 - k) * 10;
            using (var path = Ui.Round(rect, 6))
            {
                var saved = g.Save(); g.SetClip(path); Scene.Draw(g, (float)clock.Elapsed.TotalSeconds, Animated);
                int ta = (int)(255 * k);
                var button = ButtonRect;
                float wordCell = Width > 760 ? 8 : 6;
                float wordY = button.Y - 28 - Pixel.Height(wordCell) + lift;
                Pixel.Draw(g, Sub, 2, Ui.Alpha(Color.White, (int)(150 * k)), new RectangleF(34, wordY - 30, Width - 68, 16), StringAlignment.Near);
                Pixel.Draw(g, "MONTANA", wordCell, Ui.Alpha(Color.White, ta), new RectangleF(32, wordY, Width - 64, Pixel.Height(wordCell)), StringAlignment.Near);

                // Play button: solid white; hover pushes the arrow and draws an outer ring.
                if (hover > 0.01f)
                    using (var ring = new Pen(Ui.Alpha(Color.White, (int)(110 * hover)), 1f))
                    using (var rp = Ui.Round(RectangleF.Inflate(button, 3 + 2 * hover, 3 + 2 * hover), 6)) g.DrawPath(ring, rp);
                using (var bp = Ui.Round(button, 4))
                {
                    using (var fill = new SolidBrush(Busy ? Color.FromArgb(230, 18, 18, 18) : Color.White)) g.FillPath(fill, bp);
                    string label = Busy ? "ПОДГОТОВКА" + (Progress >= 0 ? " " + (int)(Progress * 100) + "%" : "...") : Title;
                    var labelRect = new RectangleF(button.X + 22, button.Y, button.Width - 44, button.Height);
                    if (Busy)
                    {
                        float w = Progress < 0 ? button.Width * 0.3f : button.Width * (float)Math.Max(0, Math.Min(1, Progress));
                        float x = Progress < 0 ? button.X + ((float)clock.Elapsed.TotalSeconds * 160 % (button.Width * 1.3f)) - w : button.X;
                        var bar = new RectangleF(x, button.Y, w, button.Height);
                        Pixel.Draw(g, label, 2, Color.White, labelRect, StringAlignment.Near);
                        var state = g.Save(); g.SetClip(bp, CombineMode.Intersect); g.SetClip(bar, CombineMode.Intersect);
                        using (var fill = new SolidBrush(Color.White)) g.FillRectangle(fill, bar);
                        Pixel.Draw(g, label, 2, Color.Black, labelRect, StringAlignment.Near);
                        g.Restore(state);
                    }
                    else
                    {
                        Pixel.Draw(g, label, 3, Color.Black, labelRect, StringAlignment.Near);
                        Icons.Draw(g, Glyphs.Play, Color.Black, new RectangleF(button.Right - 40 + 4 * hover, button.Y, 18, button.Height), 2);
                    }
                    if (Focused && ShowFocusCues) using (var pen = new Pen(Busy ? Color.White : Color.Black)) using (var fp = Ui.Round(RectangleF.Inflate(button, -4, -4), 2)) g.DrawPath(pen, fp);
                }
                var gear = GearRect;
                using (var gp = Ui.Round(gear, 4))
                {
                    using (var fill = new SolidBrush(Color.FromArgb(150 + (int)(60 * hoverGear), 0, 0, 0))) g.FillPath(fill, gp);
                    using (var pen = new Pen(Ui.Alpha(Color.White, 60 + (int)(170 * hoverGear)))) g.DrawPath(pen, gp);
                }
                Icons.Draw(g, Glyphs.Gear, Color.White, gear, 2);
                if (Status.Length > 0) Fnt.Text(g, Status, Fnt.Small, StatusError ? Theme.Red : Color.FromArgb(200, 200, 200), new RectangleF(34, Height - 40, Width - 68, 22), Ui.Left);
                g.Restore(saved);
                using (var pen = new Pen(Color.FromArgb(40, 255, 255, 255))) g.DrawPath(pen, path);
            }
        }
    }

    // Waiting spinner: pixel blocks running around a square.
    static class Spinner
    {
        public static void Draw(Graphics g, PointF c, float r, float t)
        {
            int n = 8; float cell = Math.Max(3, (float)Math.Round(r / 3));
            var mode = g.SmoothingMode; g.SmoothingMode = SmoothingMode.None;
            for (int i = 0; i < n; i++)
            {
                double ang = i * Math.PI * 2 / n;
                float x = (float)Math.Round(c.X + Math.Cos(ang) * r - cell / 2), y = (float)Math.Round(c.Y + Math.Sin(ang) * r - cell / 2);
                float phase = (float)((t * 1.6 - i / (double)n) % 1.0); if (phase < 0) phase += 1;
                using (var b = new SolidBrush(Color.FromArgb(40 + (int)(215 * (1 - phase)), 255, 255, 255))) g.FillRectangle(b, x, y, cell, cell);
            }
            g.SmoothingMode = mode;
        }
    }
}
