// Montana Launcher - home hero: wallpaper scene and the flat glowing Play and gear buttons.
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
        public bool Animated = true, StatusError, Busy;
        public string Title = "ИГРАТЬ", Sub = "", Status = "";
        public double Progress = -1;
        public event Action PlayClick, GearClick;
        readonly WTimer timer = new WTimer();
        readonly Stopwatch clock = Stopwatch.StartNew();
        readonly GlowAnim playFx = new GlowAnim(), gearFx = new GlowAnim();
        float last, intro = 0;
        bool hot, hotGear, downPlay, downGear, fxMoving;
        public HeroPanel()
        {
            TabStop = true; AccessibleName = "Играть"; AccessibleRole = AccessibleRole.PushButton;
            timer.Interval = 33; timer.Tick += (s, e) => Frame();
        }
        public void SetFps(bool smooth) { timer.Interval = smooth ? 16 : 33; }
        RectangleF ButtonRect { get { return new RectangleF(32, Height - 104, Math.Min(260, Math.Max(120, Width - 132)), 52); } }
        RectangleF GearRect { get { var b = ButtonRect; return new RectangleF(b.Right + 8, b.Y, 52, 52); } }
        Rectangle ButtonsDirty { get { return Rectangle.Ceiling(RectangleF.Inflate(RectangleF.Union(ButtonRect, GearRect), 14, 14)); } }
        bool Moving { get { return fxMoving || intro < 1; } }
        bool Shown { get { var form = FindForm(); return Visible && form != null && form.Visible && form.WindowState != FormWindowState.Minimized; } }
        public void UpdateAnimation()
        {
            bool want = Shown && (Busy || Moving);
            if (want && !timer.Enabled) last = (float)clock.Elapsed.TotalSeconds;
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
            fxMoving = playFx.Step(dt, hot && !Busy, downPlay && !Busy) | gearFx.Step(dt, hotGear, downGear);
            if (introRunning) Invalidate();
            else if (wasMoving || fxMoving || Busy) Invalidate(ButtonsDirty);
            UpdateAnimation();
        }
        protected override void OnResize(EventArgs e) { base.OnResize(e); Scene.Resize(Size); Invalidate(); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            bool h = ButtonRect.Contains(e.Location), hg = GearRect.Contains(e.Location);
            if (h != hot || hg != hotGear) { hot = h; hotGear = hg; Cursor = (!Busy && hot) || hotGear ? Cursors.Hand : Cursors.Default; Kick(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { hot = hotGear = downPlay = downGear = false; Cursor = Cursors.Default; Kick(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left)
            {
                downPlay = hot && !Busy; downGear = hotGear;
                if (downPlay) playFx.Pulse(); if (downGear) gearFx.Pulse();
                Kick();
            }
            base.OnMouseDown(e);
        }
        protected override void OnMouseUp(MouseEventArgs e) { downPlay = downGear = false; Kick(); base.OnMouseUp(e); }
        // input changed: run the clock until the button states settle
        void Kick() { fxMoving = true; UpdateAnimation(); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left) { if (hot && !Busy && PlayClick != null) PlayClick(); else if (hotGear && GearClick != null) GearClick(); }
            base.OnMouseClick(e);
        }
        protected override bool IsInputKey(Keys keyData) { return keyData == Keys.Space || keyData == Keys.Enter || base.IsInputKey(keyData); }
        protected override void OnKeyDown(KeyEventArgs e) { if ((e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) && !Busy && PlayClick != null) { playFx.Pulse(); Kick(); PlayClick(); e.Handled = true; } base.OnKeyDown(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void Dispose(bool disposing)
        {
            if (disposing) { timer.Dispose(); Scene.Dispose(); }
            base.Dispose(disposing);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            if (Width < 5 || Height < 5) return;
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var rect = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            float k = Ease.Out(intro), lift = (1 - k) * 10;
            {
                var saved = g.Save(); g.SetClip(rect); Scene.Draw(g);
                int ta = (int)(255 * k);
                var button = ButtonRect;
                float wordCell = Width > 760 ? 8 : 6;
                float wordY = button.Y - 28 - Pixel.Height(wordCell) + lift;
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
                var gear = GearRect;
                Glow.Paint(g, gear, gearFx, true, false, 8);
                Icons.Draw(g, Glyphs.Gear, Glow.Label(true, gearFx.Hover), gear, 2);
                if (Status.Length > 0) Fnt.Text(g, Status, Fnt.Small, StatusError ? Theme.Red : Color.FromArgb(200, 200, 200), new RectangleF(34, Height - 40, Width - 68, 22), Ui.Left);
                g.Restore(saved);
                using (var pen = new Pen(Color.FromArgb(40, 255, 255, 255))) g.DrawRectangle(pen, rect.X, rect.Y, rect.Width, rect.Height);
            }
        }
    }
}
