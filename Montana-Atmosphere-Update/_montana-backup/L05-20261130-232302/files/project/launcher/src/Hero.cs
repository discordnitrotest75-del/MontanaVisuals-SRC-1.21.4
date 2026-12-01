// Montana Launcher - home hero: living wallpaper (slow drift + mouse parallax), fireflies and the flat glowing Play button.
using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows.Forms;
using WTimer = System.Windows.Forms.Timer;

namespace MontanaLauncher
{
    class HeroPanel : Fx
    {
        public readonly Scene Scene = new Scene();
        public readonly Fireflies Flies = new Fireflies();
        public bool Animated = true, FirefliesOn = true, StatusError, Busy;
        public string Title = "ИГРАТЬ", Sub = "", Status = "";
        public double Progress = -1;
        public event Action PlayClick;
        readonly WTimer timer = new WTimer();
        readonly Stopwatch clock = Stopwatch.StartNew();
        readonly GlowAnim playFx = new GlowAnim();
        float last, intro = 0;
        bool hot, downPlay, fxMoving;
        int fps = 30;
        Point drift; PointF parallax, aim;
        public HeroPanel()
        {
            TabStop = true; AccessibleName = "Играть"; AccessibleRole = AccessibleRole.PushButton;
            timer.Interval = 33; timer.Tick += (s, e) => Frame();
        }
        public void SetFps(bool smooth) { fps = smooth ? 60 : 30; }
        RectangleF ButtonRect { get { return new RectangleF(32, Height - 104, Math.Min(260, Math.Max(120, Width - 132)), 52); } }
        Rectangle ButtonsDirty { get { return Rectangle.Ceiling(RectangleF.Inflate(ButtonRect, 14, 14)); } }
        bool Flying { get { return Animated && FirefliesOn; } }
        // the wallpaper drifts while animations are on
        bool Moving { get { return fxMoving || intro < 1; } }
        bool Shown { get { var form = FindForm(); return Visible && form != null && form.Visible && form.WindowState != FormWindowState.Minimized; } }
        public void UpdateAnimation()
        {
            bool want = Shown && (Busy || Moving || Animated);
            if (want && !timer.Enabled) last = (float)clock.Elapsed.TotalSeconds;
            // only the fireflies left and the launcher in the background: 15 fps is enough
            int rate = !Busy && !Moving && Form.ActiveForm == null ? 15 : fps;
            if (timer.Interval != 1000 / rate) timer.Interval = 1000 / rate;
            timer.Enabled = want;
        }
        protected override void OnVisibleChanged(EventArgs e) { base.OnVisibleChanged(e); UpdateAnimation(); }
        void Frame()
        {
            float now = (float)clock.Elapsed.TotalSeconds, dt = Math.Min(0.1f, now - last); last = now;
            if (!Shown) { UpdateAnimation(); return; }
            bool introRunning = intro < 1;
            intro = Animated ? Math.Min(1, intro + dt / 0.45f) : 1;
            bool wasMoving = fxMoving;
            fxMoving = playFx.Step(dt, hot && !Busy, downPlay && !Busy);
            if (Flying) Flies.Step(dt);
            var was = drift; drift = Drift(now, dt);
            if (introRunning || drift != was) Invalidate();
            else
            {
                if (wasMoving || fxMoving || Busy) Invalidate(ButtonsDirty);
                if (Flying) Invalidate(Flies.Dirty);
            }
            UpdateAnimation();
        }
        // slow Lissajous float (periods 53 s / 41 s) plus a little parallax toward the cursor, in whole pixels
        Point Drift(float now, float dt)
        {
            if (!Animated) return Point.Empty;
            float m = Scene.Margin, k = Math.Min(1, dt * 2.5f);
            parallax.X += (aim.X - parallax.X) * k; parallax.Y += (aim.Y - parallax.Y) * k;
            double w = Math.PI * 2 * now;
            float x = m * 0.65f * (float)Math.Sin(w / 53) - parallax.X * m * 0.35f, y = m * 0.45f * (float)Math.Sin(w / 41 + 1) - parallax.Y * m * 0.35f;
            return new Point((int)Math.Round(Math.Max(-m, Math.Min(m, x))), (int)Math.Round(Math.Max(-m, Math.Min(m, y))));
        }
        protected override void OnResize(EventArgs e)
        {
            base.OnResize(e);
            float dpi = 1; if (IsHandleCreated) using (var g = CreateGraphics()) dpi = g.DpiX / 96f;
            Scene.Resize(Size, (int)Math.Round(18 * dpi)); Flies.Layout(Size, dpi); Invalidate();
        }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            Flies.MouseMove(e.Location);
            if (Width > 0 && Height > 0) aim = new PointF(e.X * 2f / Width - 1, e.Y * 2f / Height - 1);
            bool h = ButtonRect.Contains(e.Location);
            if (h != hot) { hot = h; Cursor = !Busy && hot ? Cursors.Hand : Cursors.Default; Kick(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { Flies.MouseLeave(); aim = PointF.Empty; hot = downPlay = false; Cursor = Cursors.Default; Kick(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left)
            {
                downPlay = hot && !Busy;
                if (downPlay) playFx.Pulse();
                Kick();
            }
            base.OnMouseDown(e);
        }
        protected override void OnMouseUp(MouseEventArgs e) { downPlay = false; Kick(); base.OnMouseUp(e); }
        // input changed: run the clock until the button states settle
        void Kick() { fxMoving = true; UpdateAnimation(); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left && hot && !Busy && PlayClick != null) PlayClick();
            base.OnMouseClick(e);
        }
        protected override bool IsInputKey(Keys keyData) { return keyData == Keys.Space || keyData == Keys.Enter || base.IsInputKey(keyData); }
        protected override void OnKeyDown(KeyEventArgs e) { if ((e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) && !Busy && PlayClick != null) { playFx.Pulse(); Kick(); PlayClick(); e.Handled = true; } base.OnKeyDown(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void Dispose(bool disposing)
        {
            if (disposing) { timer.Dispose(); Scene.Dispose(); Flies.Dispose(); }
            base.Dispose(disposing);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            if (Width < 5 || Height < 5) return;
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var rect = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            float k = Ease.Out(intro), lift = (1 - k) * 10;
            {
                var saved = g.Save(); g.SetClip(rect); Scene.Draw(g, drift);
                int ta = (int)(255 * k);
                var button = ButtonRect;
                float wordCell = Width > 760 ? 8 : 6;
                float wordY = button.Y - 28 - Pixel.Height(wordCell) + lift;
                if (Flying)
                {
                    Flies.Avoid(button, new RectangleF(32, wordY - 30, Pixel.Measure("MONTANA", wordCell), Pixel.Height(wordCell) + 30));
                    Flies.Draw(g, k);
                }
                Pixel.Draw(g, Sub, 2, Ui.Alpha(Color.White, (int)(150 * k)), new RectangleF(34, wordY - 30, Width - 68, 16), StringAlignment.Near);
                Pixel.Draw(g, "MONTANA", wordCell, Ui.Alpha(Color.White, ta), new RectangleF(32, wordY, Width - 64, Pixel.Height(wordCell)), StringAlignment.Near);

                var play = button;
                Glow.Paint(g, play, playFx, true, true, 8);
                string label = Busy ? "ПОДГОТОВКА" + (Progress >= 0 ? " " + (int)(Progress * 100) + "%" : "...") : Title;
                var labelRect = new RectangleF(button.X + 24, button.Y, button.Width - 48, button.Height);
                if (Busy)
                {
                    float w = Progress < 0 ? button.Width * 0.3f : button.Width * (float)Math.Max(0, Math.Min(1, Progress));
                    float x = Progress < 0 ? button.X + ((float)clock.Elapsed.TotalSeconds * 160 % (button.Width * 1.3f)) - w : button.X;
                    var bar = new RectangleF(x, button.Y, w, button.Height);
                    Pixel.Draw(g, label, 2, Color.White, labelRect, StringAlignment.Near);
                    var state = g.Save(); g.SetClip(play, CombineMode.Intersect); g.SetClip(bar, CombineMode.Intersect);
                    using (var fill = new SolidBrush(Color.FromArgb(235, 255, 255, 255))) g.FillRectangle(fill, bar);
                    Pixel.Draw(g, label, 2, Color.Black, labelRect, StringAlignment.Near);
                    g.Restore(state);
                }
                else
                {
                    var fg = Glow.Label(true, playFx.Hover);
                    Pixel.Draw(g, label, 3, fg, labelRect, StringAlignment.Near);
                    Icons.Draw(g, Glyphs.Play, fg, new RectangleF(button.Right - 44 + 4 * playFx.Hover, button.Y, 18, button.Height), 2);
                }
                if (Focused && ShowFocusCues)
                    using (var pen = new Pen(Color.FromArgb(170, 255, 255, 255)) { DashStyle = DashStyle.Dot })
                    g.DrawRectangle(pen, play.X + 4, play.Y + 4, play.Width - 8, play.Height - 8);
                if (Status.Length > 0) Fnt.Text(g, Status, Fnt.Small, StatusError ? Theme.Red : Color.FromArgb(200, 200, 200), new RectangleF(34, Height - 40, Width - 68, 22), Ui.Left);
                g.Restore(saved);
                using (var pen = new Pen(Color.FromArgb(40, 255, 255, 255))) g.DrawRectangle(pen, rect.X, rect.Y, rect.Width, rect.Height);
            }
        }
    }
}
