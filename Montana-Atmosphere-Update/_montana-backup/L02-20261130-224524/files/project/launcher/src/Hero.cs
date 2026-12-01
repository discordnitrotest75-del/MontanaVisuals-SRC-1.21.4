// Montana Launcher - home hero: wallpaper scene, glowing particles, the Play and gear buttons.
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
        public readonly GlowField Particles = new GlowField();
        public bool Animated = true, StatusError, Busy;
        public string Title = "ИГРАТЬ", Sub = "", Status = "";
        public double Progress = -1;
        public event Action PlayClick, GearClick;
        readonly WTimer timer = new WTimer();
        readonly Stopwatch clock = Stopwatch.StartNew();
        float last, hover, hoverGear, intro = 0, dpi = 1;
        bool hot, hotGear;
        Form host;
        public HeroPanel()
        {
            TabStop = true; AccessibleName = "Играть"; AccessibleRole = AccessibleRole.PushButton;
            timer.Interval = 33; timer.Tick += (s, e) => Frame();
        }
        public void SetFps(bool smooth) { timer.Interval = smooth ? 16 : 33; }
        RectangleF ButtonRect { get { return new RectangleF(32, Height - 104, Math.Min(260, Math.Max(120, Width - 132)), 52); } }
        RectangleF GearRect { get { var b = ButtonRect; return new RectangleF(b.Right + 8, b.Y, 52, 52); } }
        Rectangle ButtonsDirty { get { return Rectangle.Ceiling(RectangleF.Inflate(RectangleF.Union(ButtonRect, GearRect), 8, 8)); } }
        bool Moving { get { return Math.Abs((hot && !Busy ? 1 : 0) - hover) > 0.01f || Math.Abs((hotGear ? 1 : 0) - hoverGear) > 0.01f || intro < 1; } }
        bool Shown { get { var form = FindForm(); return Visible && form != null && form.Visible && form.WindowState != FormWindowState.Minimized; } }
        // Particles pause while another window has focus; they resume from the current time without a jump.
        bool Drifting { get { return Animated && Scene.Snow && host != null && Form.ActiveForm == host; } }
        public void UpdateAnimation()
        {
            bool want = Shown && (Busy || Drifting || Moving);
            if (want && !timer.Enabled) last = (float)clock.Elapsed.TotalSeconds;
            timer.Enabled = want;
        }
        protected override void OnVisibleChanged(EventArgs e) { base.OnVisibleChanged(e); UpdateAnimation(); }
        protected override void OnHandleCreated(EventArgs e) { base.OnHandleCreated(e); Hook(); LayoutParticles(); }
        protected override void OnParentChanged(EventArgs e) { base.OnParentChanged(e); Hook(); }
        void Hook()
        {
            var form = FindForm(); if (form == host) return;
            if (host != null) { host.Activated -= HostFocus; host.Deactivate -= HostFocus; }
            host = form;
            if (host != null) { host.Activated += HostFocus; host.Deactivate += HostFocus; }
        }
        void HostFocus(object sender, EventArgs e) { UpdateAnimation(); }
        void Frame()
        {
            float now = (float)clock.Elapsed.TotalSeconds, dt = Math.Min(0.1f, now - last); last = now;
            if (!Shown) { UpdateAnimation(); return; }
            bool introRunning = intro < 1;
            intro = Animated ? Math.Min(1, intro + dt / 0.45f) : 1;
            hover = Ui.Approach(hover, hot && !Busy ? 1 : 0, dt, 12);
            hoverGear = Ui.Approach(hoverGear, hotGear ? 1 : 0, dt, 12);
            bool drift = Drifting;
            if (drift) Particles.Step(dt);
            if (introRunning) Invalidate();
            else { Invalidate(ButtonsDirty); if (drift) Invalidate(Particles.Bounds); }
            UpdateAnimation();
        }
        void LayoutParticles()
        {
            if (IsHandleCreated) using (var g = CreateGraphics()) dpi = Math.Max(1, g.DpiX / 96f);
            Particles.Layout(RectangleF.Union(ButtonRect, GearRect), Size, dpi);
        }
        protected override void OnResize(EventArgs e) { base.OnResize(e); Scene.Resize(Size); LayoutParticles(); Invalidate(); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            Particles.MouseMove(e.Location);
            bool h = ButtonRect.Contains(e.Location), hg = GearRect.Contains(e.Location);
            if (h != hot || hg != hotGear) { hot = h; hotGear = hg; Cursor = (!Busy && hot) || hotGear ? Cursors.Hand : Cursors.Default; UpdateAnimation(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { Particles.MouseLeave(); hot = hotGear = false; Cursor = Cursors.Default; UpdateAnimation(); base.OnMouseLeave(e); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            if (e.Button == MouseButtons.Left) { if (hot && !Busy && PlayClick != null) PlayClick(); else if (hotGear && GearClick != null) GearClick(); }
            base.OnMouseClick(e);
        }
        protected override bool IsInputKey(Keys keyData) { return keyData == Keys.Space || keyData == Keys.Enter || base.IsInputKey(keyData); }
        protected override void OnKeyDown(KeyEventArgs e) { if ((e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) && !Busy && PlayClick != null) { PlayClick(); e.Handled = true; } base.OnKeyDown(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void Dispose(bool disposing)
        {
            if (disposing) { if (host != null) { host.Activated -= HostFocus; host.Deactivate -= HostFocus; } timer.Dispose(); Scene.Dispose(); Particles.Dispose(); }
            base.Dispose(disposing);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            if (Width < 5 || Height < 5) return;
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var rect = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            float k = Ease.Out(intro), lift = (1 - k) * 10;
            using (var path = Ui.Round(rect, 6))
            {
                var saved = g.Save(); g.SetClip(path); Scene.Draw(g);
                if (Scene.Snow) Particles.Draw(g, Animated, k);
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
}
