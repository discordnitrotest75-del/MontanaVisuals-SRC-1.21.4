// Montana Launcher - свои красивые контролы (кнопки, ползунок, переключатель, поле ввода, прогресс).
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Text;
using System.Windows.Forms;
using WTimer = System.Windows.Forms.Timer;

namespace MontanaLauncher
{
    static class Theme
    {
        public static readonly Color Bg = Color.FromArgb(12, 16, 27);
        public static readonly Color Side = Color.FromArgb(9, 12, 21);
        public static readonly Color Bar = Color.FromArgb(9, 12, 21);
        public static readonly Color Card = Color.FromArgb(22, 27, 35);
        public static readonly Color Card2 = Color.FromArgb(30, 37, 48);
        public static readonly Color Line = Color.FromArgb(44, 53, 67);
        public static readonly Color Text = Color.FromArgb(242, 244, 248);
        public static readonly Color Dim = Color.FromArgb(161, 172, 190);
        public static readonly Color A1 = Color.FromArgb(143, 207, 255);   // Montana HUD: синий
        public static readonly Color A2 = Color.FromArgb(215, 239, 255);   // Montana HUD: бирюзовый
        public static readonly Color Red = Color.FromArgb(240, 82, 92);
        public static readonly Color Green = Color.FromArgb(52, 211, 120);
        public static string IconFont = "Segoe MDL2 Assets";

        public static Font F(float size, bool bold) { return new Font("Segoe UI", size, bold ? FontStyle.Bold : FontStyle.Regular, GraphicsUnit.Point); }
        public static Font Semi(float size) { try { return new Font("Segoe UI Semibold", size, FontStyle.Regular, GraphicsUnit.Point); } catch { return F(size, true); } }
        static readonly System.Collections.Generic.Dictionary<string, Font> inlineIcons = new System.Collections.Generic.Dictionary<string, Font>();
        public static Font Icon(float size) { return new Font(IconFont, size, FontStyle.Regular, GraphicsUnit.Point); }
        public static Font InlineIcon(float size)
        {
            lock (inlineIcons)
            {
                string key = IconFont + ":" + size.ToString(System.Globalization.CultureInfo.InvariantCulture); Font font;
                if (!inlineIcons.TryGetValue(key, out font)) { font = new Font(IconFont, size, FontStyle.Regular, GraphicsUnit.Point); inlineIcons[key] = font; }
                return font;
            }
        }
    }

    static class Ui
    {
        public static GraphicsPath Round(RectangleF r, float rad)
        {
            var p = new GraphicsPath();
            float d = Math.Min(rad * 2, Math.Min(r.Width, r.Height));
            if (d <= 0.5f) { p.AddRectangle(r); return p; }
            p.AddArc(r.X, r.Y, d, d, 180, 90);
            p.AddArc(r.Right - d, r.Y, d, d, 270, 90);
            p.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90);
            p.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
            p.CloseFigure();
            return p;
        }
        public static void Hq(Graphics g)
        {
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.TextRenderingHint = TextRenderingHint.AntiAliasGridFit;
            g.InterpolationMode = InterpolationMode.HighQualityBicubic;
            g.PixelOffsetMode = PixelOffsetMode.HighQuality;
        }
        public static Color Mix(Color a, Color b, float t)
        {
            t = Math.Max(0, Math.Min(1, t));
            return Color.FromArgb((int)(a.A + (b.A - a.A) * t), (int)(a.R + (b.R - a.R) * t), (int)(a.G + (b.G - a.G) * t), (int)(a.B + (b.B - a.B) * t));
        }
        public static Color Alpha(Color c, int a) { return Color.FromArgb(Math.Max(0, Math.Min(255, a)), c); }
        public static readonly StringFormat Center = new StringFormat { Alignment = StringAlignment.Center, LineAlignment = StringAlignment.Center, Trimming = StringTrimming.EllipsisCharacter, FormatFlags = StringFormatFlags.NoWrap };
        public static readonly StringFormat Left = new StringFormat { Alignment = StringAlignment.Near, LineAlignment = StringAlignment.Center, Trimming = StringTrimming.EllipsisCharacter, FormatFlags = StringFormatFlags.NoWrap };
    }

    class Fx : Control
    {
        public Fx()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
            ForeColor = Theme.Text;
        }
    }

    // Панель без мерцания
    class BufferedPanel : Panel
    {
        public BufferedPanel()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
        }
    }

    // Анимированная кнопка. Primary = градиентная "ИГРАТЬ".
    class FxButton : Fx
    {
        public bool Primary;
        public bool Ghost;          // прозрачная (для кнопок окна)
        public bool Danger;         // красная подсветка (закрыть)
        public string Glyph = "";        // иконка Segoe MDL2
        public string Sub = "";          // вторая строка мелким шрифтом
        public float Radius = 10;
        float hover, shine;
        bool over, down;
        readonly WTimer anim = new WTimer();

        public FxButton()
        {
            Cursor = Cursors.Hand;
            Font = Theme.Semi(10f);
            anim.Interval = 15;
            anim.Tick += (s, e) =>
            {
                float target = over && Enabled ? 1f : 0f;
                hover += (target - hover) * 0.22f;
                if (Primary && Enabled) { shine += 0.012f; if (shine > 1.6f) shine = -0.6f; }
                if (Math.Abs(target - hover) < 0.01f) { hover = target; anim.Stop(); }
                Invalidate();
            };
        }

        public void StartIdle() { Invalidate(); }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; down = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { down = true; Invalidate(); base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { down = false; Invalidate(); base.OnMouseUp(e); }
        protected override void OnEnabledChanged(EventArgs e) { anim.Start(); Invalidate(); base.OnEnabledChanged(e); }
        protected override void OnTextChanged(EventArgs e) { Invalidate(); base.OnTextChanged(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            Ui.Hq(g);
            g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            if (down) r.Inflate(-1.5f, -1.5f);
            using (var path = Ui.Round(r, Radius))
            {
                if (Primary)
                {
                    Color c1 = Enabled ? Ui.Mix(Theme.A1, Color.White, hover * 0.12f) : Theme.Card2;
                    Color c2 = Enabled ? Ui.Mix(Theme.A2, Color.White, hover * 0.12f) : Theme.Card2;
                    using (var b = new LinearGradientBrush(r, c1, c2, 0f)) g.FillPath(b, path);
                    if (Enabled)
                    {
                        // бегущий блик
                        float x = r.X + shine * r.Width;
                        var sr = new RectangleF(x - 60, r.Y, 120, r.Height);
                        using (var sb = new LinearGradientBrush(sr, Color.FromArgb(0, 255, 255, 255), Color.FromArgb(0, 255, 255, 255), 0f))
                        {
                            var cb = new ColorBlend();
                            cb.Positions = new[] { 0f, 0.5f, 1f };
                            cb.Colors = new[] { Color.FromArgb(0, 255, 255, 255), Color.FromArgb(55, 255, 255, 255), Color.FromArgb(0, 255, 255, 255) };
                            sb.InterpolationColors = cb;
                            var old = g.Clip; g.SetClip(path); g.FillRectangle(sb, sr); g.Clip = old;
                        }
                    }
                }
                else if (Ghost)
                {
                    if (hover > 0.01f)
                        using (var b = new SolidBrush(Ui.Alpha(Danger ? Theme.Red : Color.White, (int)((Danger ? 220 : 26) * hover)))) g.FillPath(b, path);
                }
                else
                {
                    using (var b = new SolidBrush(Ui.Mix(Theme.Card2, Ui.Mix(Theme.Card2, Theme.A1, 0.55f), hover))) g.FillPath(b, path);
                    using (var pen = new Pen(Ui.Mix(Theme.Line, Theme.A1, hover), 1f)) g.DrawPath(pen, path);
                }
            }

            Color fg = Enabled ? (Primary ? Color.FromArgb(5, 18, 34) : ForeColor) : Theme.Dim;
            if (!string.IsNullOrEmpty(Glyph) && string.IsNullOrEmpty(Text))
            {
                using (var f = Theme.Icon(Height > 40 ? 14f : 10f)) using (var b = new SolidBrush(fg)) g.DrawString(Glyph, f, b, r, Ui.Center);
                return;
            }
            float textLeft = r.X, textW = r.Width;
            if (!string.IsNullOrEmpty(Glyph))
            {
                using (var f = Theme.Icon(Font.Size + 1)) using (var b = new SolidBrush(fg))
                {
                    var sz = g.MeasureString(Text, Font);
                    float total = sz.Width + 26;
                    float gx = r.X + (r.Width - total) / 2;
                    g.DrawString(Glyph, f, b, new RectangleF(gx, r.Y, 22, r.Height), Ui.Center);
                    textLeft = gx + 26; textW = sz.Width + 4;
                    g.DrawString(Text, Font, b, new RectangleF(textLeft, r.Y, textW, r.Height), Ui.Left);
                }
                return;
            }
            using (var b = new SolidBrush(fg))
            {
                if (string.IsNullOrEmpty(Sub)) g.DrawString(Text, Font, b, r, Ui.Center);
                else
                {
                    var top = new RectangleF(r.X, r.Y + r.Height * 0.12f, r.Width, r.Height * 0.5f);
                    var bot = new RectangleF(r.X, r.Y + r.Height * 0.55f, r.Width, r.Height * 0.32f);
                    g.DrawString(Text, Font, b, top, Ui.Center);
                    using (var f2 = Theme.F(8.5f, false)) using (var b2 = new SolidBrush(Ui.Alpha(fg, 200))) g.DrawString(Sub, f2, b2, bot, Ui.Center);
                }
            }
        }
    }

    // Кнопка бокового меню
    class NavButton : Fx
    {
        public string Glyph = "";
        bool sel, over;
        float hl;
        readonly WTimer anim = new WTimer();
        public bool Selected { get { return sel; } set { sel = value; anim.Start(); } }
        public NavButton()
        {
            Cursor = Cursors.Hand;
            Size = new Size(72, 64);
            Font = Theme.F(7.5f, false);
            anim.Interval = 15;
            anim.Tick += (s, e) =>
            {
                float t = sel ? 1f : (over ? 0.5f : 0f);
                hl += (t - hl) * 0.25f;
                if (Math.Abs(t - hl) < 0.01f) { hl = t; anim.Stop(); }
                Invalidate();
            };
        }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var box = new RectangleF(12, 6, Width - 24, Height - 12);
            if (hl > 0.01f)
                using (var p = Ui.Round(box, 12)) using (var b = new SolidBrush(Ui.Alpha(Theme.A1, (int)(48 * hl)))) g.FillPath(b, p);
            if (sel)
                using (var p = Ui.Round(new RectangleF(0, Height / 2f - 14, 4, 28), 2)) using (var b = new LinearGradientBrush(new RectangleF(0, Height / 2f - 14, 4, 28), Theme.A1, Theme.A2, 90f)) g.FillPath(b, p);
            Color fg = Ui.Mix(Theme.Dim, Theme.Text, Math.Max(hl, sel ? 1 : 0));
            using (var f = Theme.Icon(15f)) using (var b = new SolidBrush(fg)) g.DrawString(Glyph, f, b, new RectangleF(0, 8, Width, 30), Ui.Center);
            using (var b = new SolidBrush(fg)) g.DrawString(Text, Font, b, new RectangleF(0, 38, Width, 18), Ui.Center);
        }
    }

    class FxSlider : Fx
    {
        public int Min = 1024, Max = 8192, Step = 512;
        int v = 4096;
        bool drag;
        public event EventHandler ValueChanged;
        public int Value
        {
            get { return v; }
            set
            {
                int n = (int)Math.Round((double)value / Step) * Step;
                n = Math.Max(Min, Math.Min(Max, n));
                if (n == v) return;
                v = n; Invalidate();
                if (ValueChanged != null) ValueChanged(this, EventArgs.Empty);
            }
        }
        public FxSlider() { Cursor = Cursors.Hand; Height = 28; }
        void SetX(int x) { double f = (x - 10.0) / Math.Max(1, Width - 20.0); Value = (int)(Min + f * (Max - Min)); }
        protected override void OnMouseDown(MouseEventArgs e) { drag = true; SetX(e.X); base.OnMouseDown(e); }
        protected override void OnMouseMove(MouseEventArgs e) { if (drag) SetX(e.X); base.OnMouseMove(e); }
        protected override void OnMouseUp(MouseEventArgs e) { drag = false; base.OnMouseUp(e); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            float cy = Height / 2f;
            var track = new RectangleF(10, cy - 3, Width - 20, 6);
            using (var p = Ui.Round(track, 3)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
            float f = Max > Min ? (float)(v - Min) / (Max - Min) : 0;
            float kx = 10 + f * (Width - 20);
            var fill = new RectangleF(10, cy - 3, Math.Max(6, kx - 10), 6);
            using (var p = Ui.Round(fill, 3)) using (var b = new LinearGradientBrush(new RectangleF(10, 0, Width - 20, 6), Theme.A1, Theme.A2, 0f)) g.FillPath(b, p);
            using (var b = new SolidBrush(Ui.Alpha(Theme.A1, 70))) g.FillEllipse(b, kx - 12, cy - 12, 24, 24);
            using (var b = new SolidBrush(Color.White)) g.FillEllipse(b, kx - 8, cy - 8, 16, 16);
        }
    }

    class FxToggle : Fx
    {
        bool on;
        float a;
        readonly WTimer anim = new WTimer();
        public event EventHandler Changed;
        public bool Checked { get { return on; } set { on = value; a = on ? 1 : 0; Invalidate(); } }
        public FxToggle()
        {
            Cursor = Cursors.Hand; Height = 32; Font = Theme.F(10f, false);
            anim.Interval = 15;
            anim.Tick += (s, e) => { float t = on ? 1 : 0; a += (t - a) * 0.3f; if (Math.Abs(t - a) < 0.01f) { a = t; anim.Stop(); } Invalidate(); };
        }
        protected override void OnClick(EventArgs e)
        {
            on = !on; anim.Start();
            if (Changed != null) Changed(this, EventArgs.Empty);
            base.OnClick(e);
        }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            using (var b = new SolidBrush(ForeColor)) g.DrawString(Text, Font, b, new RectangleF(0, 0, Width - 60, Height), Ui.Left);
            var sw = new RectangleF(Width - 48, Height / 2f - 12, 46, 24);
            using (var p = Ui.Round(sw, 12))
            {
                using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                if (a > 0.01f)
                    using (var b = new LinearGradientBrush(sw, Ui.Alpha(Theme.A1, (int)(255 * a)), Ui.Alpha(Theme.A2, (int)(255 * a)), 0f)) g.FillPath(b, p);
            }
            float kx = sw.X + 3 + a * (sw.Width - 24);
            using (var b = new SolidBrush(Color.White)) g.FillEllipse(b, kx, sw.Y + 3, 18, 18);
        }
    }

    // Поле ввода с скруглённой рамкой и иконкой
    class FxInput : Fx
    {
        public readonly TextBox Box = new TextBox();
        public string Glyph = "";
        public string Placeholder = "";
        public FxInput()
        {
            Height = 46;
            Box.BorderStyle = BorderStyle.None;
            Box.BackColor = Theme.Card2;
            Box.ForeColor = Theme.Text;
            Box.Font = Theme.F(11f, false);
            Controls.Add(Box);
            Box.GotFocus += (s, e) => Invalidate();
            Box.LostFocus += (s, e) => Invalidate();
            Box.TextChanged += (s, e) => Invalidate();
            Cursor = Cursors.IBeam;
        }
        protected override void OnClick(EventArgs e) { Box.Visible = true; Box.Focus(); base.OnClick(e); }
        protected override void OnLayout(LayoutEventArgs e)
        {
            base.OnLayout(e);
            int left = string.IsNullOrEmpty(Glyph) ? 14 : 40;
            Box.Location = new Point(left, (Height - Box.Height) / 2);
            Box.Width = Math.Max(10, Width - left - 14);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            using (var p = Ui.Round(r, 10))
            {
                using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                if (Box.Focused) using (var pen = new LinearGradientBrush(r, Theme.A1, Theme.A2, 0f)) using (var pn = new Pen(pen, 1.6f)) g.DrawPath(pn, p);
                else using (var pn = new Pen(Theme.Line, 1f)) g.DrawPath(pn, p);
            }
            if (!string.IsNullOrEmpty(Glyph))
                using (var f = Theme.Icon(12f)) using (var b = new SolidBrush(Box.Focused ? Theme.A2 : Theme.Dim)) g.DrawString(Glyph, f, b, new RectangleF(8, 0, 32, Height), Ui.Center);
            if (Box.TextLength == 0 && !Box.Focused && Placeholder.Length > 0)
            {
                // подсказка рисуется поверх пустого TextBox (он того же цвета)
                Box.Visible = false;
                using (var b = new SolidBrush(Theme.Dim)) g.DrawString(Placeholder, Box.Font, b, new RectangleF(Box.Left - 2, 0, Width - Box.Left, Height), Ui.Left);
            }
            else Box.Visible = true;
        }
    }

    class FxProgress : Fx
    {
        double v = 0;
        float t;
        readonly WTimer anim = new WTimer();
        public double Value { get { return v; } set { v = value; if (v < 0) anim.Start(); else anim.Stop(); Invalidate(); } }
        public FxProgress()
        {
            Height = 6;
            anim.Interval = 16;
            anim.Tick += (s, e) => { t += 0.015f; if (t > 1.3f) t = -0.3f; Invalidate(); };
        }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(0, 0, Width, Height);
            using (var p = Ui.Round(r, Height / 2f)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
            RectangleF fr;
            if (v < 0) fr = new RectangleF(t * Width - Width * 0.15f, 0, Width * 0.3f, Height);
            else fr = new RectangleF(0, 0, (float)(Width * Math.Min(1, v)), Height);
            if (fr.Width < 1) return;
            var old = g.Clip;
            using (var clip = Ui.Round(r, Height / 2f)) g.SetClip(clip);
            using (var p = Ui.Round(fr, Height / 2f)) using (var b = new LinearGradientBrush(new RectangleF(0, 0, Width, Height), Theme.A1, Theme.A2, 0f)) g.FillPath(b, p);
            g.Clip = old;
        }
    }
}
