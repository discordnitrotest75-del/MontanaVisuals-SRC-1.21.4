// Montana Launcher - графика в стиле Montana HUD: анимированная сцена, кнопка «Играть», карточки, аватарки.
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Drawing.Text;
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
            using (var p = Ui.Round(r, rad))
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
                    using (var b = new LinearGradientBrush(r, Theme.A1, Theme.A2, 45f)) g.FillPath(b, p);
                    string ch = a == null || string.IsNullOrEmpty(a.Name) ? "?" : a.Name.Substring(0, 1).ToUpperInvariant();
                    using (var f = new Font("Segoe UI", Math.Max(6f, r.Height * 0.42f), FontStyle.Bold, GraphicsUnit.Pixel))
                    using (var b = new SolidBrush(Color.White)) g.DrawString(ch, f, b, r, Ui.Center);
                }
            }
        }
    }

    // Пиксельный логотип «M» с градиентом Montana
    static class Logo
    {
        static readonly string[] M = { "X.....X", "XX...XX", "X.X.X.X", "X..X..X", "X.....X" };
        public static float Width(float h) { return h / 5f * 7f; }
        public static void Draw(Graphics g, float x, float y, float h)
        {
            float c = h / 5f;
            var old = g.SmoothingMode; g.SmoothingMode = SmoothingMode.None;
            using (var b = new LinearGradientBrush(new RectangleF(x - 1, y - 1, c * 7 + 2, h + 2), Theme.A1, Theme.A2, 35f))
                for (int i = 0; i < 5; i++)
                    for (int j = 0; j < 7; j++)
                        if (M[i][j] == 'X') g.FillRectangle(b, x + j * c, y + i * c, c + 0.4f, c + 0.4f);
            g.SmoothingMode = old;
        }
    }

    static class Glyphs
    {
        public const string Home = "\uE80F", Mods = "\uEA86", Gear = "\uE713", Folder = "\uE8B7", User = "\uE77B", Add = "\uE710",
            Close = "\uE8BB", Min = "\uE921", Max = "\uE922", Key = "\uE8D7", Check = "\uE73E", Delete = "\uE74D", Refresh = "\uE72C",
            Search = "\uE721", Down = "\uE70D", Globe = "\uE774", Game = "\uE7FC", Paste = "\uE77F", Doc = "\uE8A5", Brush = "\uE790";
    }

    class Star { public float X=0, Y=0, S=0, Sp=0, Ph=0, A=0; }
    class Flake { public float X, Y, R, Speed, Drift, Phase; public int A; }

    // Ночная сцена Montana: небо, сияние, мерцающие звёзды, пиксельные горы, парящие блоки, снег.
    // Всё статичное рисуется один раз в битмапы, каждый кадр - только дешёвые слои.
    static class Artwork
    {
        public static readonly Image Winter = Load("art/winter.jpg");
        static Image custom;
        public static int Revision;
        public static Image Selected(bool winter) { return custom ?? Winter; }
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
    }

    class Scene : IDisposable
    {
        Bitmap background;
        Size size;
        bool winter, builtWinter; int builtArtworkRevision;
        public bool Snow;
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
                Artwork.Cover(g, Artwork.Selected(winter), rect);
                using (var shade = new LinearGradientBrush(rect, Color.FromArgb(45, 3, 8, 16), Color.FromArgb(12, 3, 8, 16), 0f)) g.FillRectangle(shade, rect);
                using (var shade = new LinearGradientBrush(rect, Color.FromArgb(0, 5, 9, 16), Color.FromArgb(175, 5, 9, 16), 90f)) g.FillRectangle(shade, rect);
            }
            flakes.Clear();
            for (int i = 0; i < 42; i++) flakes.Add(new Flake { X = (float)random.NextDouble() * size.Width, Y = (float)random.NextDouble() * size.Height, R = 1 + (float)random.NextDouble(), Speed = 12 + random.Next(18), Drift = 3 + random.Next(6), Phase = random.Next(6), A = 45 + random.Next(95) });
        }
        public void Step(float dt)
        {
            if (!Snow) return;
            foreach (var f in flakes) { f.Y += f.Speed * dt; f.Phase += dt * 0.7f; if (f.Y > size.Height + 5) f.Y = -5; }
        }
        public void Draw(Graphics g, float t, bool animate)
        {
            if (background == null || builtWinter != winter || builtArtworkRevision != Artwork.Revision) Build();
            if (background != null) g.DrawImageUnscaled(background, 0, 0);
            if (Snow) using (var brush = new SolidBrush(Color.White)) foreach (var f in flakes)
            { brush.Color = Color.FromArgb(f.A, 235, 243, 255); g.FillEllipse(brush, f.X + (float)Math.Sin(f.Phase) * f.Drift, f.Y, f.R * 2, f.R * 2); }
        }
    }

    class HeroPanel : Fx
    {
        public readonly Scene Scene = new Scene();
        public bool Animated = true, StatusError, Busy;
        public string Title = "ЗАПУСТИТЬ ИГРУ", Sub = "", Status = "";
        public double Progress = -1;
        public event Action PlayClick, GearClick;
        readonly WTimer timer = new WTimer();
        readonly Stopwatch clock = Stopwatch.StartNew();
        readonly Font wordmark = new Font("Segoe UI", 38, FontStyle.Bold, GraphicsUnit.Pixel);
        float last, hover;
        bool hot, hotGear;
        public HeroPanel()
        {
            TabStop = true; AccessibleName = "Запустить Montana"; AccessibleRole = AccessibleRole.PushButton;
            timer.Interval = 33; timer.Tick += (s, e) => Frame();
        }
        public void SetFps(bool smooth) { timer.Interval = smooth ? 16 : 33; }
        RectangleF ButtonRect { get { return new RectangleF(28, Height - 92, Math.Min(312, Width - 102), 56); } }
        RectangleF GearRect { get { var b = ButtonRect; return new RectangleF(b.Right + 10, b.Y, 52, 56); } }
        public void UpdateAnimation()
        {
            var form = FindForm();
            bool show = Visible && form != null && form.Visible && form.WindowState != FormWindowState.Minimized;
            timer.Enabled = show && (Busy || (Animated && Scene.Snow) || Math.Abs((hot && !Busy ? 1 : 0) - hover) > 0.01f);
        }
        protected override void OnVisibleChanged(EventArgs e) { base.OnVisibleChanged(e); UpdateAnimation(); }
        void Frame()
        {
            float now = (float)clock.Elapsed.TotalSeconds, dt = Math.Min(0.1f, now - last); last = now;
            var form = FindForm(); if (!Visible || form == null || !form.Visible || form.WindowState == FormWindowState.Minimized) return;
            float target = hot && !Busy ? 1 : 0; bool moving = Math.Abs(target - hover) > 0.01f;
            hover += (target - hover) * Math.Min(1, dt * 12);
            if (Animated) Scene.Step(dt);
            if (Animated && Scene.Snow) Invalidate();
            else if (Busy || moving) Invalidate(Rectangle.Ceiling(RectangleF.Inflate(ButtonRect, 3, 3)));
            UpdateAnimation();
        }
        protected override void OnResize(EventArgs e) { base.OnResize(e); Scene.Resize(Size); Invalidate(); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            hot = ButtonRect.Contains(e.Location); hotGear = GearRect.Contains(e.Location);
            Cursor = (!Busy && hot) || hotGear ? Cursors.Hand : Cursors.Default; UpdateAnimation(); Invalidate(Rectangle.Ceiling(RectangleF.Union(ButtonRect, GearRect))); base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { hot = hotGear = false; UpdateAnimation(); Invalidate(Rectangle.Ceiling(RectangleF.Union(ButtonRect, GearRect))); base.OnMouseLeave(e); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left) { if (hot && !Busy && PlayClick != null) PlayClick(); else if (hotGear && GearClick != null) GearClick(); }
            base.OnMouseClick(e);
        }
        protected override bool IsInputKey(Keys keyData) { return keyData == Keys.Space || keyData == Keys.Enter || base.IsInputKey(keyData); }
        protected override void OnKeyDown(KeyEventArgs e) { if ((e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) && !Busy && PlayClick != null) { PlayClick(); e.Handled = true; } base.OnKeyDown(e); }
        protected override void Dispose(bool disposing) { if (disposing) { timer.Dispose(); wordmark.Dispose(); Scene.Dispose(); } base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            if (Width < 5 || Height < 5) return;
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var rect = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            using (var path = Ui.Round(rect, 14))
            {
                var saved = g.Save(); g.SetClip(path); Scene.Draw(g, (float)clock.Elapsed.TotalSeconds, Animated);
                Fnt.Text(g, "JAVA EDITION", Fnt.Body, Theme.A2, new RectangleF(32, 26, Width - 64, 20), Ui.Left);
                Fnt.Text(g, "MONTANA", wordmark, Color.White, new RectangleF(28, 60, Width - 56, 64), null);

                Fnt.Text(g, "VISUALS / SNOW EDITION", Fnt.H2, Color.FromArgb(220, 231, 244), new RectangleF(32, 124, Width - 64, 30), Ui.Left);
                Fnt.Text(g, Sub, Fnt.Body, Color.FromArgb(215, 224, 237), new RectangleF(30, Height - 122, Width - 60, 22), Ui.Left);
                var button = ButtonRect;
                using (var bp = Ui.Round(button, 9))
                {
                    using (var fill = new SolidBrush(Busy ? Color.FromArgb(30, 42, 59) : Ui.Mix(Theme.A1, Color.FromArgb(178, 207, 255), hover))) g.FillPath(fill, bp);
                    if (Busy)
                    {
                        var state = g.Save(); g.SetClip(bp, CombineMode.Intersect);
                        float w = Progress < 0 ? button.Width * 0.3f : button.Width * (float)Math.Max(0, Math.Min(1, Progress));
                        float x = Progress < 0 ? button.X + ((float)clock.Elapsed.TotalSeconds * 100 % (button.Width * 1.3f)) - w : button.X;
                        using (var fill = new SolidBrush(Color.FromArgb(65, Theme.A1))) g.FillRectangle(fill, x, button.Y, w, button.Height);
                        g.Restore(state);
                    }
                    Fnt.Text(g, Busy ? "ПОДГОТОВКА" + (Progress >= 0 ? "  " + (int)(Progress * 100) + "%" : "…") : Title, Fnt.H2, Busy ? Color.White : Color.FromArgb(5, 18, 34), button, Ui.Center);
                    if (Focused) using (var pen = new Pen(Theme.A2)) g.DrawPath(pen, bp);
                }
                var gear = GearRect;
                using (var gp = Ui.Round(gear, 9)) using (var fill = new SolidBrush(Color.FromArgb(hotGear ? 230 : 190, 17, 24, 35))) g.FillPath(fill, gp);
                Fnt.Text(g, Glyphs.Gear, Fnt.Icon, Color.White, gear, Ui.Center);
                if (Status.Length > 0) Fnt.Text(g, Status, Fnt.Small, StatusError ? Theme.Red : Color.FromArgb(207, 219, 233), new RectangleF(30, Height - 29, Width - 60, 21), Ui.Left);
                g.Restore(saved);
                using (var pen = new Pen(Color.FromArgb(36, 255, 255, 255))) g.DrawPath(pen, path);
            }
        }
    }

    // Карточка новости (как Latest News у Lunar), картинка рисуется кодом.
    class NewsCard : Fx
    {
        public string Badge = "", Body = "", Glyph = Glyphs.Brush;
        public int Style = 0;
        public Action OnOpen;
        float hover; bool over;
        readonly WTimer anim = new WTimer();
        readonly Font fTitle = Theme.Semi(10.5f), fBody = Theme.F(8.8f, false), fTag = Theme.Semi(7.5f);
        public NewsCard()
        {
            Cursor = Cursors.Hand;
            anim.Interval = 15;
            anim.Tick += (s, e) => { float tg = over ? 1 : 0; hover += (tg - hover) * 0.25f; if (Math.Abs(tg - hover) < 0.01f) { hover = tg; anim.Stop(); } Invalidate(); };
        }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void OnClick(EventArgs e) { if (OnOpen != null) OnOpen(); base.OnClick(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }

        static readonly Color[][] Pal = {
            new[] { Color.FromArgb(24, 60, 140), Color.FromArgb(20, 150, 190) },
            new[] { Color.FromArgb(30, 40, 90), Color.FromArgb(110, 70, 200) },
            new[] { Color.FromArgb(12, 70, 80), Color.FromArgb(30, 160, 120) },
            new[] { Color.FromArgb(80, 24, 40), Color.FromArgb(200, 60, 80) } };

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            using (var p = Ui.Round(r, 12))
            {
                using (var b = new SolidBrush(Theme.Card)) g.FillPath(b, p);
                var st = g.Save(); g.SetClip(p);
                var art = new RectangleF(r.X, r.Y, r.Width, r.Height * 0.40f);
                Artwork.Cover(g, Artwork.Winter, art);
                using (var shade = new SolidBrush(Color.FromArgb(Style == 2 ? 155 : 50, 9, 17, 30))) g.FillRectangle(shade, art);
                if (Style == 2) Fnt.Text(g, "FPS +", Fnt.H1, Theme.A2, art, Ui.Center);
                g.Restore(st);
                using (var pen = new Pen(Ui.Mix(Theme.Line, Theme.A1, hover * 0.8f), 1f)) g.DrawPath(pen, p);
            }
            float y = Height * 0.40f + 10;
            if (Badge.Length > 0)
            {
                float tw = g.MeasureString(Badge, fTag).Width + 12;
                var tr = new RectangleF(12, y, tw, 18);
                using (var p = Ui.Round(tr, 9)) using (var b = new SolidBrush(Ui.Alpha(Theme.A1, 50))) g.FillPath(b, p);
                using (var b = new SolidBrush(Theme.A2)) g.DrawString(Badge, fTag, b, tr, Ui.Center);
                y += 24;
            }
            using (var b = new SolidBrush(Theme.Text)) g.DrawString(Text, fTitle, b, new RectangleF(12, y, Width - 24, 20), Ui.Left);
            using (var b = new SolidBrush(Theme.Dim)) g.DrawString(Body, fBody, b, new RectangleF(12, y + 21, Width - 24, Math.Max(10, Height - y - 25)));
        }
    }

    // Крутилка ожидания
    static class Spinner
    {
        public static void Draw(Graphics g, PointF c, float r, float t)
        {
            var rect = new RectangleF(c.X - r, c.Y - r, r * 2, r * 2);
            using (var pen = new Pen(Theme.Card2, 4f)) g.DrawEllipse(pen, rect);
            using (var b = new LinearGradientBrush(rect, Theme.A1, Theme.A2, t * 200f))
            using (var pen = new Pen(b, 4f)) { pen.StartCap = pen.EndCap = LineCap.Round; g.DrawArc(pen, rect, t * 300f % 360, 110 + 60 * (float)Math.Sin(t * 2)); }
        }
    }
}
