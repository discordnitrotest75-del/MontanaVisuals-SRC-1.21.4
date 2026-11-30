using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows.Forms;

namespace MontanaLauncher
{
    // Sidebar item: pixel icon + pixel label; animated hover and selection marker.
    class NavItem : Fx
    {
        public string Glyph = "";
        bool selected;
        public bool Selected { get { return selected; } set { if (selected != value) { selected = value; anim.Start(); } } }
        bool hot;
        float h, s;
        readonly Tween anim;
        public NavItem()
        {
            BackColor = Theme.Side; Cursor = Cursors.Hand; TabStop = true; AccessibleRole = AccessibleRole.PushButton;
            anim = new Tween(dt =>
            {
                h = Ui.Approach(h, hot ? 1 : 0, dt, 14); s = Ui.Approach(s, selected ? 1 : 0, dt, 14); Invalidate();
                return h != (hot ? 1 : 0) || s != (selected ? 1 : 0);
            });
        }
        protected override void OnMouseEnter(EventArgs e) { hot = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hot = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void OnKeyDown(KeyEventArgs e) { if (e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) { OnClick(EventArgs.Empty); e.Handled = true; } base.OnKeyDown(e); }
        protected override bool IsInputKey(Keys key) { return key == Keys.Enter || key == Keys.Space || base.IsInputKey(key); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            float k = Math.Max(h * 0.6f, s);
            if (k > 0.01f) using (var b = new SolidBrush(Ui.Alpha(Color.White, (int)(14 * k)))) g.FillRectangle(b, 0, 0, Width, Height);
            if (s > 0.01f) using (var b = new SolidBrush(Color.White)) { float bh = (Height - 16) * Ease.Out(s); g.FillRectangle(b, 0, (Height - bh) / 2, 2, bh); }
            Color fg = Ui.Mix(Theme.Dim, Color.White, k);
            Icons.Draw(g, Glyph, fg, new RectangleF(14 + 2 * h, 0, 20, Height), 2);
            Pixel.Draw(g, Text, 1, fg, new RectangleF(46 + 2 * h, 0, Width - 52, Height), StringAlignment.Near);
            if (Focused && ShowFocusCues) using (var pen = new Pen(Theme.Dim) { DashStyle = System.Drawing.Drawing2D.DashStyle.Dot }) g.DrawRectangle(pen, 1, 1, Width - 3, Height - 3);
        }
    }

    class DashboardCard : Fx
    {
        public string Title = "", Detail = "", Glyph = "";
        public Action OnOpen;
        bool hot;
        float h;
        readonly Tween anim;
        public DashboardCard()
        {
            BackColor = Theme.Bg; Cursor = Cursors.Hand; TabStop = true; AccessibleRole = AccessibleRole.PushButton;
            anim = new Tween(dt => { h = Ui.Approach(h, hot ? 1 : 0, dt, 14); Invalidate(); return h != (hot ? 1 : 0); });
        }
        protected override void OnMouseEnter(EventArgs e) { hot = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hot = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void OnClick(EventArgs e) { if (OnOpen != null) OnOpen(); base.OnClick(e); }
        protected override bool IsInputKey(Keys key) { return key == Keys.Enter || key == Keys.Space || base.IsInputKey(key); }
        protected override void OnKeyDown(KeyEventArgs e) { if (e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) { OnClick(EventArgs.Empty); e.Handled = true; } base.OnKeyDown(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            using (var p = Ui.Round(r, 6))
            {
                using (var b = new SolidBrush(Ui.Mix(Theme.Card, Theme.Card2, h))) g.FillPath(b, p);
                using (var pen = new Pen(Ui.Mix(Theme.Line, Color.FromArgb(150, 150, 150), h))) g.DrawPath(pen, p);
            }
            float cy = Height / 2f;
            var icon = new RectangleF(18, cy - 20, 40, 40);
            using (var pen = new Pen(Theme.Line)) g.DrawRectangle(pen, icon.X, icon.Y, icon.Width, icon.Height);
            Icons.Draw(g, Glyph, Color.White, icon, 2);
            Fnt.Text(g, Title, Fnt.H3, Theme.Text, new RectangleF(74, cy - 20, Width - 120, 22), Ui.Left);
            Fnt.Text(g, Detail, Fnt.Small, Theme.Dim, new RectangleF(74, cy + 1, Width - 120, 20), Ui.Left);
            Icons.Draw(g, Glyphs.Right, Ui.Mix(Theme.Dim, Color.White, h), new RectangleF(Width - 40 + 3 * h, 0, 18, Height), 1);
            if (Focused && ShowFocusCues) using (var path = Ui.Round(new RectangleF(3, 3, Width - 6, Height - 6), 4)) using (var pen = new Pen(Theme.Dim)) g.DrawPath(pen, path);
        }
    }

    static class ActivationGate
    {
        internal static bool CanEnter(Settings s)
        {
            if(s==null)return false;
            var key=LicenseKey.ReadInstalled();
            s.Key=key.Ok?key.Clean:"";
            return key.Ok;
        }
        public static bool Ensure(Settings settings, IWin32Window owner)
        {
            if (CanEnter(settings)) return true;
            using (var form = new ActivationForm(settings))
                return (owner == null ? form.ShowDialog() : form.ShowDialog(owner)) == DialogResult.OK && CanEnter(settings);
        }
    }

    // This is a separate startup window. The dashboard is not constructed until a real key is accepted.
    class ActivationForm : Form
    {
        readonly Settings settings;
        readonly FxInput input = new FxInput();
        readonly FxButton activate = new FxButton(), exit = new FxButton();
        string message = "Введи ключ из админ-панели Montana. Проверка локальная: без HWID и сервера.";
        bool error;
        public ActivationForm(Settings s)
        {
            settings = s; Text = "Montana / Активация"; ClientSize = new Size(680, 540);
            FormBorderStyle = FormBorderStyle.FixedDialog; MaximizeBox = false; MinimizeBox = false;
            StartPosition = FormStartPosition.CenterScreen; BackColor = Theme.Bg; DoubleBuffered = true;
            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }
            input.Placeholder = "Вставь ключ Montana"; input.Glyph = Glyphs.Key; input.BackColor = Theme.Bg;
            input.Bounds = new Rectangle(52, 236, 576, 48); input.Box.MaxLength = 8192;
            input.Box.KeyDown += (sender, e) => { if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; Submit(); } };
            activate.Text = "АКТИВИРОВАТЬ"; activate.Primary = true; activate.BackColor = Theme.Bg;
            activate.Bounds = new Rectangle(52, 366, 382, 48); activate.Click += (sender, e) => Submit();
            exit.Text = "Закрыть"; exit.BackColor = Theme.Bg; exit.Bounds = new Rectangle(450, 366, 178, 48);
            exit.Click += (sender, e) => { DialogResult = DialogResult.Cancel; Close(); };
            Controls.AddRange(new Control[] { input, activate, exit });
            var previous=LicenseKey.Check(s.Key);
            if(!string.IsNullOrWhiteSpace(s.Key)&&!previous.Ok){message=previous.Message+". Введи новый ключ.";error=true;}
            Shown += (sender, e) => input.Box.Focus();
        }
        bool submitting;
        void Submit(){
            if(submitting)return;var key=LicenseKey.Check(input.Box.Text);
            if(!key.Ok){error=true;message=key.Message;Invalidate();return;}
            submitting=true;
            try{LicenseKey.Install(key.Clean);settings.Key=key.Clean;settings.Save();DialogResult=DialogResult.OK;Close();}
            catch(Exception ex){error=true;message=ex.Message;Invalidate();}
            finally{submitting=false;}
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e); var g = e.Graphics; Ui.Hq(g);
            Logo.Draw(g, 52, 42, 23);
            Fnt.Text(g, "MONTANA VISUALS", Fnt.H2, Theme.Text, new RectangleF(102, 38, 460, 32), Ui.Left);
            Fnt.Text(g, "Твой пропуск в Montana", Fnt.H1, Theme.Text, new RectangleF(52, 112, 576, 40), Ui.Left);
            Fnt.Text(g, "Введи ключ один раз. После проверки откроется лаунчер.\nБез HWID. Активация сохраняется до удаления Montana.", Fnt.Body, Theme.Dim, new RectangleF(52, 166, 576, 54), null);
            Fnt.Text(g, message, Fnt.Body, error ? Theme.Red : Theme.Dim, new RectangleF(52, 300, 576, 54), null);
            Fnt.Text(g, "Ключ Montana не заменяет лицензию Minecraft: Java Edition.", Fnt.Small, Theme.Dim, new RectangleF(52, 492, 576, 24), Ui.Left);
        }
        internal void CaptureInvalidState() { input.Box.Text = "invalid-local-test"; Submit(); }
    }
}
