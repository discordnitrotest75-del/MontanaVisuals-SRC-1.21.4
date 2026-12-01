// Montana Launcher - button: flat dark square with a hover glow (Primary = brighter border); Ghost = window buttons.
using System;
using System.Drawing;
using System.Windows.Forms;

namespace MontanaLauncher
{
    class FxButton : Fx
    {
        public bool Primary;
        public bool Ghost;
        public bool Danger;
        public string Glyph = "";       // key from Glyphs
        public string Sub = "";
        public float Radius = 4;        // unused: corners are square; kept for existing callers
        const int Spread = 4;           // glow width; the body is inset by it so the glow stays inside the bounds
        readonly GlowAnim fx = new GlowAnim();
        bool over, down;
        readonly Tween anim;

        public FxButton()
        {
            Cursor = Cursors.Hand;
            Font = Theme.Semi(9.75f);
            anim = new Tween(dt => { bool moving = fx.Step(dt, over && Enabled, down && Enabled); Invalidate(); return moving; });
        }

        public void StartIdle() { Invalidate(); }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; down = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { if (e.Button == MouseButtons.Left) { down = true; if (Enabled) fx.Pulse(); anim.Start(); } base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { down = false; anim.Start(); base.OnMouseUp(e); }
        protected override void OnEnabledChanged(EventArgs e) { anim.Start(); Invalidate(); base.OnEnabledChanged(e); }
        protected override void OnTextChanged(EventArgs e) { Invalidate(); base.OnTextChanged(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override bool IsInputKey(Keys key) { return key == Keys.Enter || key == Keys.Space || base.IsInputKey(key); }
        protected override void OnKeyDown(KeyEventArgs e) { if (e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) { fx.Pulse(); anim.Start(); OnClick(EventArgs.Empty); e.Handled = true; } base.OnKeyDown(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }

        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            Ui.Hq(g);
            g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            Color fg;
            if (Ghost)
            {
                float hover = fx.Hover;
                if (fx.Press > 0.01f) r.Inflate(-1.5f * fx.Press, -1.5f * fx.Press);
                if (hover > 0.01f)
                    using (var b = new SolidBrush(Ui.Alpha(Danger ? Theme.Red : Color.White, (int)((Danger ? 230 : 22) * hover)))) g.FillRectangle(b, r);
                fg = Enabled ? Ui.Mix(Theme.Dim, Color.White, hover) : Theme.Line;
            }
            else
            {
                r = new RectangleF(Spread + 0.5f, Spread + 0.5f, Width - 2 * Spread - 1, Height - 2 * Spread - 1);
                Glow.Paint(g, r, fx, Enabled, Primary, Spread);
                fg = Glow.Label(Enabled, fx.Hover);
                if (Focused && ShowFocusCues)
                    using (var pen = new Pen(Color.FromArgb(170, 255, 255, 255), 1f) { DashStyle = System.Drawing.Drawing2D.DashStyle.Dot })
                    { var f = RectangleF.Inflate(r, -3, -3); g.DrawRectangle(pen, f.X, f.Y, f.Width, f.Height); }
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
}
