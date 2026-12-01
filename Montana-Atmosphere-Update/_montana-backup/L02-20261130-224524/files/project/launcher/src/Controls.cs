// Montana Launcher - controls in a black / white minimal style (buttons, slider, toggle, input, progress).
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
        public static readonly Color Bg = Color.FromArgb(0, 0, 0);
        public static readonly Color Side = Color.FromArgb(0, 0, 0);
        public static readonly Color Bar = Color.FromArgb(0, 0, 0);
        public static readonly Color Card = Color.FromArgb(10, 10, 10);
        public static readonly Color Card2 = Color.FromArgb(22, 22, 22);
        public static readonly Color Line = Color.FromArgb(38, 38, 38);
        public static readonly Color Text = Color.FromArgb(245, 245, 245);
        public static readonly Color Dim = Color.FromArgb(128, 128, 128);
        public static readonly Color A1 = Color.FromArgb(255, 255, 255);   // accent: white
        public static readonly Color A2 = Color.FromArgb(214, 214, 214);   // accent: light grey
        public static readonly Color Red = Color.FromArgb(232, 90, 90);    // errors only
        public static readonly Color Green = Color.FromArgb(255, 255, 255);
        public static string IconFont = "Segoe MDL2 Assets";               // kept for compatibility; icons are drawn by Icons

        public static Font F(float size, bool bold) { return new Font("Segoe UI", size, bold ? FontStyle.Bold : FontStyle.Regular, GraphicsUnit.Point); }
        public static Font Semi(float size) { try { return new Font("Segoe UI Semibold", size, FontStyle.Regular, GraphicsUnit.Point); } catch { return F(size, true); } }
        public static Font Icon(float size) { return F(size, false); }
        public static Font InlineIcon(float size) { return Fnt.Small; }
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
        // Frame-rate independent easing step toward a target (used by every hover animation).
        public static float Approach(float value, float target, float dt, float speed)
        {
            float next = value + (target - value) * Math.Min(1f, dt * speed);
            return Math.Abs(target - next) < 0.01f ? target : next;
        }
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

    // Panel without flicker
    class BufferedPanel : Panel
    {
        public BufferedPanel()
        {
            SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);
        }
    }

    // A small animation clock shared by hover effects: runs only while something moves.
    class Tween
    {
        readonly WTimer timer = new WTimer();
        readonly System.Diagnostics.Stopwatch clock = System.Diagnostics.Stopwatch.StartNew();
        double last;
        readonly Func<float, bool> step;
        public Tween(Func<float, bool> step) { this.step = step; timer.Interval = 15; timer.Tick += (s, e) => Tick(); }
        public void Start() { if (!timer.Enabled) { last = clock.Elapsed.TotalSeconds; timer.Start(); } }
        void Tick()
        {
            double now = clock.Elapsed.TotalSeconds; float dt = (float)Math.Min(0.05, now - last); last = now;
            if (!step(dt)) timer.Stop();
        }
        public void Dispose() { timer.Dispose(); }
    }

    // Button. Primary = solid white with black label; default = outline; Ghost = window buttons.
    class FxButton : Fx
    {
        public bool Primary;
        public bool Ghost;
        public bool Danger;
        public string Glyph = "";       // key from Glyphs
        public string Sub = "";
        public float Radius = 4;
        float hover, press;
        bool over, down;
        readonly Tween anim;

        public FxButton()
        {
            Cursor = Cursors.Hand;
            Font = Theme.Semi(9.75f);
            anim = new Tween(dt =>
            {
                hover = Ui.Approach(hover, over && Enabled ? 1f : 0f, dt, 14f);
                press = Ui.Approach(press, down ? 1f : 0f, dt, 24f);
                Invalidate();
                return hover != (over && Enabled ? 1f : 0f) || press != (down ? 1f : 0f);
            });
        }

        public void StartIdle() { Invalidate(); }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; down = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { if (e.Button == MouseButtons.Left) { down = true; anim.Start(); } base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { down = false; anim.Start(); base.OnMouseUp(e); }
        protected override void OnEnabledChanged(EventArgs e) { anim.Start(); Invalidate(); base.OnEnabledChanged(e); }
        protected override void OnTextChanged(EventArgs e) { Invalidate(); base.OnTextChanged(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override bool IsInputKey(Keys key) { return key == Keys.Enter || key == Keys.Space || base.IsInputKey(key); }
        protected override void OnKeyDown(KeyEventArgs e) { if (e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) { OnClick(EventArgs.Empty); e.Handled = true; } base.OnKeyDown(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            Ui.Hq(g);
            g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            if (press > 0.01f) r.Inflate(-1.5f * press, -1.5f * press);
            Color fg;
            using (var path = Ui.Round(r, Radius))
            {
                if (Primary)
                {
                    Color fill = Enabled ? Ui.Mix(Color.White, Color.FromArgb(205, 205, 205), hover * 0.6f + press * 0.4f) : Theme.Card2;
                    using (var b = new SolidBrush(fill)) g.FillPath(b, path);
                    fg = Enabled ? Color.Black : Theme.Dim;
                }
                else if (Ghost)
                {
                    if (hover > 0.01f)
                        using (var b = new SolidBrush(Ui.Alpha(Danger ? Theme.Red : Color.White, (int)((Danger ? 230 : 22) * hover)))) g.FillPath(b, path);
                    fg = Enabled ? Ui.Mix(Theme.Dim, Color.White, hover) : Theme.Line;
                }
                else
                {
                    using (var b = new SolidBrush(Ui.Mix(Theme.Card, Theme.Card2, hover))) g.FillPath(b, path);
                    using (var pen = new Pen(Ui.Mix(Theme.Line, Color.FromArgb(170, 170, 170), hover), 1f)) g.DrawPath(pen, path);
                    fg = Enabled ? ForeColor : Theme.Dim;
                }
                if (Focused && ShowFocusCues && !Ghost)
                    using (var pen = new Pen(Primary ? Color.Black : Color.White, 1f)) { var fr = RectangleF.Inflate(r, -3, -3); using (var fp = Ui.Round(fr, Math.Max(0, Radius - 2))) g.DrawPath(pen, fp); }
            }

            float cell = Height >= 40 ? 2 : 1;
            if (!string.IsNullOrEmpty(Glyph) && string.IsNullOrEmpty(Text)) { Icons.Draw(g, Glyph, fg, r, Ghost ? 1 : cell); return; }
            using (var b = new SolidBrush(fg))
            {
                if (!string.IsNullOrEmpty(Glyph))
                {
                    var sz = g.MeasureString(Text, Font);
                    float iconW = 9 * cell, total = sz.Width + iconW + 10;
                    float gx = r.X + Math.Max(8, (r.Width - total) / 2);
                    Icons.Draw(g, Glyph, fg, new RectangleF(gx, r.Y, iconW, r.Height), cell);
                    g.DrawString(Text, Font, b, new RectangleF(gx + iconW + 10, r.Y, Math.Max(10, r.Right - gx - iconW - 14), r.Height), Ui.Left);
                    return;
                }
                if (string.IsNullOrEmpty(Sub)) g.DrawString(Text, Font, b, r, Ui.Center);
                else
                {
                    var top = new RectangleF(r.X, r.Y + r.Height * 0.12f, r.Width, r.Height * 0.5f);
                    var bot = new RectangleF(r.X, r.Y + r.Height * 0.55f, r.Width, r.Height * 0.32f);
                    g.DrawString(Text, Font, b, top, Ui.Center);
                    using (var b2 = new SolidBrush(Ui.Alpha(fg, 170))) g.DrawString(Sub, Fnt.Small, b2, bot, Ui.Center);
                }
            }
        }
    }

    class FxSlider : Fx
    {
        public int Min = 1024, Max = 8192, Step = 512;
        int v = 4096;
        bool drag, over;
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
        public FxSlider() { Cursor = Cursors.Hand; Height = 28; TabStop = true; }
        void SetX(int x) { double f = (x - 10.0) / Math.Max(1, Width - 20.0); Value = (int)Math.Round(Min + f * (Max - Min)); }
        protected override void OnMouseDown(MouseEventArgs e) { drag = true; Focus(); SetX(e.X); base.OnMouseDown(e); }
        protected override void OnMouseMove(MouseEventArgs e) { if (drag) SetX(e.X); base.OnMouseMove(e); }
        protected override void OnMouseUp(MouseEventArgs e) { drag = false; Invalidate(); base.OnMouseUp(e); }
        protected override void OnMouseEnter(EventArgs e) { over = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; Invalidate(); base.OnMouseLeave(e); }
        protected override bool IsInputKey(Keys key) { return key == Keys.Left || key == Keys.Right || base.IsInputKey(key); }
        protected override void OnKeyDown(KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Left) { Value = v - Step; e.Handled = true; }
            else if (e.KeyCode == Keys.Right) { Value = v + Step; e.Handled = true; }
            base.OnKeyDown(e);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            float cy = (float)Math.Round(Height / 2f);
            float f = Max > Min ? (float)(v - Min) / (Max - Min) : 0;
            float kx = (float)Math.Round(10 + f * (Width - 20));
            g.SmoothingMode = SmoothingMode.None;
            using (var b = new SolidBrush(Theme.Line)) g.FillRectangle(b, 10, cy - 1, Width - 20, 2);
            using (var b = new SolidBrush(Color.White)) g.FillRectangle(b, 10, cy - 1, kx - 10, 2);
            int k = drag || over ? 7 : 6;
            using (var b = new SolidBrush(Color.White)) g.FillRectangle(b, kx - k, cy - k, k * 2, k * 2);
            using (var b = new SolidBrush(Color.Black)) g.FillRectangle(b, kx - 2, cy - 2, 4, 4);
        }
    }

    class FxToggle : Fx
    {
        bool on, over;
        float a, h;
        readonly Tween anim;
        public event EventHandler Changed;
        public bool Checked { get { return on; } set { on = value; a = on ? 1 : 0; Invalidate(); } }
        public FxToggle()
        {
            Cursor = Cursors.Hand; Height = 32; Font = Theme.F(10f, false); TabStop = true;
            anim = new Tween(dt =>
            {
                a = Ui.Approach(a, on ? 1 : 0, dt, 16f); h = Ui.Approach(h, over ? 1 : 0, dt, 14f); Invalidate();
                return a != (on ? 1 : 0) || h != (over ? 1 : 0);
            });
        }
        protected override void OnClick(EventArgs e)
        {
            on = !on; anim.Start();
            if (Changed != null) Changed(this, EventArgs.Empty);
            base.OnClick(e);
        }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; anim.Start(); base.OnMouseLeave(e); }
        protected override bool IsInputKey(Keys key) { return key == Keys.Space || base.IsInputKey(key); }
        protected override void OnKeyDown(KeyEventArgs e) { if (e.KeyCode == Keys.Space) { OnClick(EventArgs.Empty); e.Handled = true; } base.OnKeyDown(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            using (var b = new SolidBrush(Ui.Mix(Theme.Text, Color.White, h))) g.DrawString(Text, Font, b, new RectangleF(0, 0, Width - 60, Height), Ui.Left);
            g.SmoothingMode = SmoothingMode.None;
            var sw = new Rectangle(Width - 46, Height / 2 - 10, 42, 20);
            using (var b = new SolidBrush(Ui.Mix(Theme.Card2, Color.White, a))) g.FillRectangle(b, sw);
            using (var pen = new Pen(Ui.Mix(Theme.Line, Color.White, Math.Max(a, h * 0.6f)))) g.DrawRectangle(pen, sw.X, sw.Y, sw.Width - 1, sw.Height - 1);
            float kx = sw.X + 3 + a * (sw.Width - 20);
            using (var b = new SolidBrush(Ui.Mix(Theme.Dim, Color.Black, a))) g.FillRectangle(b, kx, sw.Y + 3, 14, 14);
            if (Focused && ShowFocusCues) using (var pen = new Pen(Theme.Dim) { DashStyle = DashStyle.Dot }) g.DrawRectangle(pen, sw.X - 3, sw.Y - 3, sw.Width + 5, sw.Height + 5);
        }
    }

    // Input field with frame and pixel icon
    class FxInput : Fx
    {
        public readonly TextBox Box = new TextBox();
        public string Glyph = "";
        public string Placeholder = "";
        public FxInput()
        {
            Height = 46;
            Box.BorderStyle = BorderStyle.None;
            Box.BackColor = Theme.Card;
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
            using (var p = Ui.Round(r, 4))
            {
                using (var b = new SolidBrush(Theme.Card)) g.FillPath(b, p);
                using (var pn = new Pen(Box.Focused ? Color.White : Theme.Line, 1f)) g.DrawPath(pn, p);
            }
            if (!string.IsNullOrEmpty(Glyph)) Icons.Draw(g, Glyph, Box.Focused ? Color.White : Theme.Dim, new RectangleF(8, 0, 30, Height), 2);
            if (Box.TextLength == 0 && !Box.Focused && Placeholder.Length > 0)
            {
                // placeholder is painted over the empty TextBox (same colour)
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
            Height = 4;
            anim.Interval = 16;
            anim.Tick += (s, e) => { t += 0.015f; if (t > 1.3f) t = -0.3f; Invalidate(); };
        }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; g.Clear(BackColor);
            using (var b = new SolidBrush(Theme.Line)) g.FillRectangle(b, 0, 0, Width, Height);
            RectangleF fr = v < 0 ? new RectangleF(t * Width - Width * 0.15f, 0, Width * 0.3f, Height) : new RectangleF(0, 0, (float)(Width * Math.Min(1, v)), Height);
            if (fr.Width >= 1) using (var b = new SolidBrush(Color.White)) g.FillRectangle(b, fr);
        }
    }
}
