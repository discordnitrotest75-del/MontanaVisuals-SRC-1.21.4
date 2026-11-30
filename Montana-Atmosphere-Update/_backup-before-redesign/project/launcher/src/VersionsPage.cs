using System;
using System.Drawing;
using System.Windows.Forms;

namespace MontanaLauncher
{
    // Only advertise versions that the engine and payload actually support.
    class VersionsPage : BufferedPanel
    {
        readonly NewsCard card = new NewsCard();
        readonly FxButton play = new FxButton(), settings = new FxButton();
        public event Action PlayRequested, SettingsRequested;
        public VersionsPage()
        {
            BackColor = Theme.Bg;
            card.Text = "Minecraft " + Cfg.McVersion; card.Badge = "MONTANA · FABRIC";
            card.Body = "Montana " + Cfg.ModVersion + "\nFabric " + Cfg.LoaderVersion + " · Java 21";
            card.OnOpen = () => { if (SettingsRequested != null) SettingsRequested(); };
            card.BackColor = Theme.Bg;
            play.Text = "ИГРАТЬ"; play.Primary = true; play.BackColor = Theme.Bg;
            play.Click += (s, e) => { if (PlayRequested != null) PlayRequested(); };
            settings.Text = "Настройки игры"; settings.Glyph = Glyphs.Gear; settings.BackColor = Theme.Bg;
            settings.Click += (s, e) => { if (SettingsRequested != null) SettingsRequested(); };
            Controls.AddRange(new Control[] { card, play, settings });
        }
        protected override void OnLayout(LayoutEventArgs e)
        {
            base.OnLayout(e); if (card == null || play == null) return;
            card.Bounds = new Rectangle(28, 105, 280, 290);
            play.Bounds = new Rectangle(342, 302, 230, 44);
            settings.Bounds = new Rectangle(342, 358, 230, 40);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e); var g = e.Graphics; Ui.Hq(g);
            Fnt.Text(g, "Версии", Fnt.H1, Theme.Text, new RectangleF(28, 24, 500, 32), Ui.Left);
            Fnt.Text(g, "Поддерживаемая сборка Montana", Fnt.Body, Theme.Dim, new RectangleF(28, 62, Width - 56, 24), Ui.Left);
            Fnt.Text(g, "Minecraft " + Cfg.McVersion, Fnt.H1, Theme.Text, new RectangleF(342, 115, Width - 370, 34), Ui.Left);
            Fnt.Text(g, "Fabric " + Cfg.LoaderVersion + " / Montana " + Cfg.ModVersion, Fnt.Body, Theme.A2, new RectangleF(342, 160, Width - 370, 24), Ui.Left);
            Fnt.Text(g, "Игра, Fabric и Java устанавливаются автоматически.\nMontana и Fabric API проверяются перед запуском.\nМиры и настройки хранятся отдельно от обычного Minecraft.", Fnt.Body, Theme.Dim, new RectangleF(342, 204, Width - 380, 84), null);
            Fnt.Text(g, "Другие версии не показаны: для них в этой сборке нет совместимого мода Montana.", Fnt.Small, Theme.Dim, new RectangleF(28, 438, Width - 56, 50), null);
        }
    }
}
