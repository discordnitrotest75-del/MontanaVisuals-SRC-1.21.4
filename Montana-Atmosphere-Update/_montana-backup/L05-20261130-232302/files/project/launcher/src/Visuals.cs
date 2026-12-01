// Montana Launcher - visuals: version wallpaper scene, avatars, logo (the hero with the Play button is in Hero.cs).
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

    // Wallpaper scene: static layers are pre-rendered once per size into a bitmap with an overscan margin;
    // the "living" drift only moves that bitmap by whole pixels, so a frame stays a single unscaled blit.
    class Scene : IDisposable
    {
        Bitmap background;
        Size size; int margin;
        public int Margin { get { return margin; } }
        bool winter, builtWinter; int builtArtworkRevision = -1;
        public bool Winter { get { return winter; } set { if (winter != value) { winter = value; Build(); } } }
        public void Dispose() { if (background != null) background.Dispose(); }
        public void Resize(Size value, int overscan) { if (size == value && margin == overscan) return; size = value; margin = overscan; Build(); }
        void Build()
        {
            if (size.Width < 20 || size.Height < 20) return;
            if (background != null) background.Dispose();
            background = new Bitmap(size.Width + margin * 2, size.Height + margin * 2, PixelFormat.Format32bppPArgb); builtWinter = winter; builtArtworkRevision = Artwork.Revision;
            using (var g = Graphics.FromImage(background))
            {
                g.Clear(Theme.Bg); g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                Artwork.CoverMono(g, Artwork.Selected(winter), new RectangleF(0, 0, background.Width, background.Height));
                g.TranslateTransform(margin, margin);
                // readable left side and bottom, light kept on the right
                // the gradients cover the visible area; the overscan strips outside it keep the edge colour
                float m = margin;
                var left = new RectangleF(0, -m, size.Width * 0.62f, size.Height + m * 2);
                using (var shade = new LinearGradientBrush(new RectangleF(left.X - 1, 0, left.Width + 2, size.Height), Color.FromArgb(185, 0, 0, 0), Color.FromArgb(0, 0, 0, 0), 0f)) g.FillRectangle(shade, left);
                using (var edge = new SolidBrush(Color.FromArgb(185, 0, 0, 0))) g.FillRectangle(edge, -m, -m, m, size.Height + m * 2);
                var bottom = new RectangleF(-m, size.Height * 0.45f, size.Width + m * 2, size.Height * 0.55f + 1);
                using (var shade = new LinearGradientBrush(new RectangleF(0, bottom.Y - 1, size.Width, bottom.Height + 2), Color.FromArgb(0, 0, 0, 0), Color.FromArgb(215, 0, 0, 0), 90f)) g.FillRectangle(shade, bottom);
                using (var edge = new SolidBrush(Color.FromArgb(215, 0, 0, 0))) g.FillRectangle(edge, -m, size.Height + 1, size.Width + m * 2, m);
            }
        }
        // offset: drift in pixels, each axis within -Margin..Margin
        public void Draw(Graphics g, Point offset)
        {
            if (background == null || builtWinter != winter || builtArtworkRevision != Artwork.Revision) Build();
            if (background != null) g.DrawImageUnscaled(background, offset.X - margin, offset.Y - margin);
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
