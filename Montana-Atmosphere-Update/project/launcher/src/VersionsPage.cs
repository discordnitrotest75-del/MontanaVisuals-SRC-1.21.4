using System;
using System.Drawing;
using System.Windows.Forms;

namespace MontanaLauncher
{
    // Versions the engine and payload actually support, each with its own wallpaper.
    class VersionsPage : BufferedPanel
    {
        readonly VersionCard card = new VersionCard();
        readonly FxButton play = new FxButton(), settings = new FxButton();
        public event Action PlayRequested, SettingsRequested;
        public VersionsPage()
        {
            BackColor = Theme.Bg;
            card.Version = Cfg.McVersion; card.Detail = "FABRIC " + Cfg.LoaderVersion + " · JAVA 21";
            card.BackColor = Theme.Bg;
            play.Text = "Играть"; play.Glyph = Glyphs.Play; play.Primary = true; play.BackColor = Theme.Card;
            play.Click += (s, e) => { if (PlayRequested != null) PlayRequested(); };
            settings.Text = "Настройки"; settings.Glyph = Glyphs.Gear; settings.BackColor = Theme.Card;
            settings.Click += (s, e) => { if (SettingsRequested != null) SettingsRequested(); };
            card.Controls.Add(play); card.Controls.Add(settings);
            Controls.Add(card);
        }
        protected override void OnLayout(LayoutEventArgs e)
        {
            base.OnLayout(e); if (card == null || play == null) return;
            int pad = 24;
            card.Bounds = new Rectangle(pad, 84, Math.Max(300, Width - pad * 2), 240);
            int x = card.TextLeft;
            play.Bounds = new Rectangle(x, card.Height - 70, 170, 44);
            settings.Bounds = new Rectangle(x + 182, card.Height - 70, 160, 44);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e); var g = e.Graphics; Ui.Hq(g);
            Pixel.Draw(g, "ВЕРСИИ", 3, Theme.Text, new RectangleF(24, 26, 400, 24), StringAlignment.Near);
            Fnt.Text(g, "Другие версии появятся, когда для них выйдет совместимый Montana.", Fnt.Small, Theme.Dim, new RectangleF(24, 54, Width - 48, 20), Ui.Left);
        }
    }

    class VersionCard : Fx
    {
        public string Version = "", Detail = "";
        public int TextLeft { get { return Math.Min(380, Width / 2) + 28; } }
        protected override void OnResize(EventArgs e) { base.OnResize(e); Invalidate(); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            using (var p = Ui.Round(r, 6))
            {
                using (var b = new SolidBrush(Theme.Card)) g.FillPath(b, p);
                var art = new RectangleF(r.X, r.Y, TextLeft - 28, r.Height);
                var st = g.Save(); g.SetClip(p); g.SetClip(art, System.Drawing.Drawing2D.CombineMode.Intersect);
                Artwork.CoverMono(g, Artwork.ForVersion(Version), art);
                using (var shade = new System.Drawing.Drawing2D.LinearGradientBrush(new RectangleF(art.X, art.Y - 1, art.Width, art.Height + 2), Color.FromArgb(0, 0, 0, 0), Color.FromArgb(170, 0, 0, 0), 90f)) g.FillRectangle(shade, art);
                Pixel.Draw(g, Version, 4, Color.White, new RectangleF(art.X + 20, art.Bottom - 52, art.Width - 40, 32), StringAlignment.Near);
                g.Restore(st);
                using (var pen = new Pen(Theme.Line)) g.DrawPath(pen, p);
            }
            float x = TextLeft;
            var badge = new RectangleF(x, 28, 86, 20);
            using (var b = new SolidBrush(Color.White)) g.FillRectangle(b, badge);
            Pixel.Draw(g, "ВЫБРАНА", 1, Color.Black, badge, StringAlignment.Center);
            Pixel.Draw(g, "MINECRAFT " + Version, 3, Theme.Text, new RectangleF(x, 64, Width - x - 24, 24), StringAlignment.Near);
            Pixel.Draw(g, Detail, 1, Theme.Dim, new RectangleF(x, 98, Width - x - 24, 12), StringAlignment.Near);
            Fnt.Text(g, "Игра, Fabric и Java ставятся автоматически.", Fnt.Small, Theme.Dim, new RectangleF(x, 120, Width - x - 24, 20), Ui.Left);
        }
    }
}
