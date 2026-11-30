// Montana Launcher - страницы и окна (главная, моды, настройки, аккаунты, вход).
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Linq;
using System.Text.RegularExpressions;
using System.Threading;
using System.Windows.Forms;
using WTimer = System.Windows.Forms.Timer;

namespace MontanaLauncher
{
    static class Fnt
    {
        public static readonly Font H1 = Theme.Semi(17f), H2 = Theme.Semi(11.5f), H3 = Theme.Semi(10f), Body = Theme.F(9.5f, false),
            Small = Theme.F(8.5f, false), Tiny = Theme.Semi(7.5f), Icon = Theme.Icon(12f), IconBig = Theme.Icon(16f);
        public static void Text(Graphics g, string s, Font f, Color c, RectangleF r, StringFormat fmt)
        {
            using (var b = new SolidBrush(c)) { if (fmt != null) g.DrawString(s, f, b, r, fmt); else g.DrawString(s, f, b, r); }
        }
        public static void Card(Graphics g, RectangleF r, float rad, Color fill)
        {
            using (var p = Ui.Round(r, rad))
            {
                using (var b = new SolidBrush(fill)) g.FillPath(b, p);
                using (var pen = new Pen(Theme.Line)) g.DrawPath(pen, p);
            }
        }
        public static void Open(string path)
        {
            try { Directory.CreateDirectory(path); Process.Start("explorer.exe", "\"" + path + "\""); } catch { }
        }
    }

    // ---------- боковая панель и верхняя плашка ----------

    class SideButton : Fx
    {
        public string Glyph = "";
        float hover, sel; bool over, selected;
        readonly WTimer anim = new WTimer();
        public bool Selected { get { return selected; } set { selected = value; anim.Start(); } }
        public SideButton()
        {
            Size = new Size(68, 54); Cursor = Cursors.Hand; BackColor = Theme.Side;
            anim.Interval = 15;
            anim.Tick += (s, e) =>
            {
                float th = over ? 1 : 0, ts = selected ? 1 : 0;
                hover += (th - hover) * 0.25f; sel += (ts - sel) * 0.25f;
                if (Math.Abs(th - hover) < 0.01f && Math.Abs(ts - sel) < 0.01f) { hover = th; sel = ts; anim.Stop(); }
                Invalidate();
            };
        }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(13, 5, 42, 42);
            using (var p = Ui.Round(r, 11))
            {
                if (hover > 0.01f) using (var b = new SolidBrush(Ui.Alpha(Theme.Card2, (int)(255 * hover)))) g.FillPath(b, p);
                if (sel > 0.01f)
                {
                    using (var b = new LinearGradientBrush(r, Ui.Alpha(Theme.A1, (int)(70 * sel)), Ui.Alpha(Theme.A2, (int)(40 * sel)), 45f)) g.FillPath(b, p);
                    using (var pen = new Pen(Ui.Alpha(Theme.A1, (int)(120 * sel)))) g.DrawPath(pen, p);
                }
            }
            if (sel > 0.01f)
                using (var p = Ui.Round(new RectangleF(0, 26 - 10 * sel, 3, 20 * sel), 1.5f))
                using (var b = new LinearGradientBrush(new RectangleF(0, 14, 3, 26), Theme.A1, Theme.A2, 90f)) g.FillPath(b, p);
            Fnt.Text(g, Glyph, Fnt.IconBig, Ui.Mix(Theme.Dim, Color.White, Math.Max(hover * 0.6f, sel)), r, Ui.Center);
        }
    }

    // Плашка в верхней панели: аккаунт (аватар + ник + зелёная точка) или статус ключа.
    class Pill : Fx
    {
        public bool ShowAccount;
        public Account Acc;
        public string Glyph = "";
        public Color Dot = Theme.Green;
        float hover; bool over;
        readonly WTimer anim = new WTimer();
        public Pill()
        {
            Height = 32; Cursor = Cursors.Hand; BackColor = Theme.Bar; Font = Fnt.H3;
            anim.Interval = 15;
            anim.Tick += (s, e) => { float t = over ? 1 : 0; hover += (t - hover) * 0.25f; if (Math.Abs(t - hover) < 0.01f) { hover = t; anim.Stop(); } Invalidate(); };
        }
        public int Preferred()
        {
            int tw = TextRenderer.MeasureText(Text ?? "", Font).Width;
            return tw + (ShowAccount ? 76 : 50);
        }
        protected override void OnMouseEnter(EventArgs e) { over = true; anim.Start(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { over = false; anim.Start(); base.OnMouseLeave(e); }
        protected override void Dispose(bool disposing) { if (disposing) anim.Dispose(); base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            var r = new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f);
            using (var p = Ui.Round(r, r.Height / 2))
            {
                using (var b = new SolidBrush(Ui.Mix(Theme.Card, Theme.Card2, hover))) g.FillPath(b, p);
                using (var pen = new Pen(Ui.Mix(Theme.Line, Theme.A1, hover * 0.6f))) g.DrawPath(pen, p);
            }
            float x;
            if (ShowAccount)
            {
                var ar = new RectangleF(4, 4, Height - 8, Height - 8);
                Avatar.Draw(g, Acc, ar, 6);
                using (var b = new SolidBrush(BackColor)) g.FillEllipse(b, ar.Right - 7, ar.Bottom - 7, 10, 10);
                using (var b = new SolidBrush(Dot)) g.FillEllipse(b, ar.Right - 5, ar.Bottom - 5, 7, 7);
                x = ar.Right + 8;
                Fnt.Text(g, Text, Font, Theme.Text, new RectangleF(x, 0, Width - x - 22, Height), Ui.Left);
                Fnt.Text(g, Glyphs.Down, Theme.InlineIcon(7f), Theme.Dim, new RectangleF(Width - 24, 0, 18, Height), Ui.Center);
            }
            else
            {
                Fnt.Text(g, Glyph, Theme.InlineIcon(10f), Dot, new RectangleF(8, 0, 22, Height), Ui.Center);
                Fnt.Text(g, Text, Font, Theme.Text, new RectangleF(32, 0, Width - 40, Height), Ui.Left);
            }
        }
    }

    // ---------- главная ----------

    class InfoRow { public string Glyph="", Title="", Value=""; public Color Color=System.Drawing.Color.Empty; public Action Click=null; }

    class InfoPanel : Fx
    {
        public readonly List<InfoRow> Rows = new List<InfoRow>();
        public string[] Notes = new string[0];
        int hot = -1;
        const int Top0 = 54, RowH = 56;
        public InfoPanel() { BackColor = Theme.Bg; }
        RectangleF RowRect(int i) { return new RectangleF(10, Top0 + i * RowH, Width - 20, RowH - 6); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            int h = -1;
            for (int i = 0; i < Rows.Count; i++) if (RowRect(i).Contains(e.Location) && Rows[i].Click != null) h = i;
            if (h != hot) { hot = h; Cursor = h >= 0 ? Cursors.Hand : Cursors.Default; Invalidate(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { hot = -1; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            for (int i = 0; i < Rows.Count; i++) if (RowRect(i).Contains(e.Location) && Rows[i].Click != null) { Rows[i].Click(); break; }
            base.OnMouseClick(e);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            Fnt.Card(g, new RectangleF(0.5f, 0.5f, Width - 1.5f, Height - 1.5f), 16, Theme.Card);
            Fnt.Text(g, "Статус", Fnt.H2, Theme.Text, new RectangleF(18, 14, Width - 36, 26), Ui.Left);
            for (int i = 0; i < Rows.Count; i++)
            {
                var row = Rows[i]; var r = RowRect(i);
                if (i == hot) using (var p = Ui.Round(r, 10)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                var ic = new RectangleF(r.X + 8, r.Y + (r.Height - 34) / 2, 34, 34);
                using (var p = Ui.Round(ic, 9)) using (var b = new SolidBrush(Ui.Alpha(row.Color, 38))) g.FillPath(b, p);
                Fnt.Text(g, row.Glyph, Fnt.Icon, row.Color, ic, Ui.Center);
                Fnt.Text(g, row.Title, Fnt.Small, Theme.Dim, new RectangleF(ic.Right + 10, r.Y + 6, r.Width - 60, 18), Ui.Left);
                Fnt.Text(g, row.Value, Fnt.H3, Theme.Text, new RectangleF(ic.Right + 10, r.Y + 23, r.Width - 60, 20), Ui.Left);
            }
            float y = Top0 + Rows.Count * RowH + 10;
            if (Notes.Length > 0 && y + 60 < Height)
            {
                using (var pen = new Pen(Theme.Line)) g.DrawLine(pen, 18, y, Width - 18, y);
                Fnt.Text(g, "Что нового в лаунчере", Fnt.H3, Theme.Text, new RectangleF(18, y + 12, Width - 36, 22), Ui.Left);
                y += 42;
                foreach (var n in Notes)
                {
                    if (y + 22 > Height - 10) break;
                    using (var b = new LinearGradientBrush(new RectangleF(20, y + 6, 6, 6), Theme.A1, Theme.A2, 45f)) g.FillRectangle(b, 20, y + 7, 5, 5);
                    Fnt.Text(g, n, Fnt.Small, Theme.Dim, new RectangleF(34, y, Width - 50, 20), Ui.Left);
                    y += 22;
                }
            }
        }
    }

    class HomePage : BufferedPanel
    {
        public readonly HeroPanel Hero = new HeroPanel();
        public readonly DashboardCard Profile = new DashboardCard(), Build = new DashboardCard();
        public string Nick = "";
        public HomePage()
        { BackColor = Theme.Bg; Hero.BackColor = Theme.Bg; Controls.AddRange(new Control[] { Hero, Profile, Build }); }
        protected override void OnLayout(LayoutEventArgs e)
        {
            base.OnLayout(e); if (Hero == null || Profile == null) return;
            int pad = 28, inner = Math.Max(100, Width - pad * 2);
            int heroHeight = Math.Max(280, Height - 220);
            Hero.Bounds = new Rectangle(pad, 88, inner, heroHeight);
            int cw = (inner - 16) / 2, y = Hero.Bottom + 16;
            Profile.Bounds = new Rectangle(pad, y, cw, 88);
            Build.Bounds = new Rectangle(pad + cw + 16, y, inner - cw - 16, 88);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e); var g = e.Graphics; Ui.Hq(g);
            Fnt.Text(g, "Главная", Fnt.H1, Theme.Text, new RectangleF(28, 20, Width - 56, 30), Ui.Left);
            Fnt.Text(g, Nick.Length == 0 ? "Войди в аккаунт и выбери настройки игры." : "Привет, " + Nick + ". Всё для твоего мира — здесь.", Fnt.Body, Theme.Dim, new RectangleF(28, 52, Width - 56, 22), Ui.Left);
        }
    }

    // ---------- моды ----------

    static class ModInfo
    {
        static readonly string[][] Known = {
            new[] { "montana", "Montana Visuals", "Визуалы, HUD, косметика и анимации" },
            new[] { "fabric-api", "Fabric API", "Библиотека, нужная почти всем модам" },
            new[] { "sodium-extra", "Sodium Extra", "Дополнительные настройки графики" },
            new[] { "reeses", "Reese's Sodium Options", "Удобное меню настроек графики" },
            new[] { "sodium", "Sodium", "Новый движок рендера — сильно поднимает FPS" },
            new[] { "iris", "Iris Shaders", "Поддержка шейдеров" },
            new[] { "lithium", "Lithium", "Оптимизация физики и мира" },
            new[] { "entityculling", "Entity Culling", "Не рисует то, чего не видно — больше FPS" },
            new[] { "ferritecore", "FerriteCore", "Меньше расход оперативной памяти" },
            new[] { "modernfix", "ModernFix", "Быстрее запуск и меньше фризов" },
            new[] { "immediatelyfast", "ImmediatelyFast", "Ускоряет отрисовку HUD и текста" },
            new[] { "moreculling", "More Culling", "Ещё больше оптимизации рендера" },
            new[] { "krypton", "Krypton", "Оптимизация сети" },
            new[] { "c2me", "C2ME", "Быстрая загрузка чанков" },
            new[] { "dynamic", "Dynamic FPS", "Снижает FPS в свёрнутой игре — ПК не греется" },
            new[] { "badoptimizations", "BadOptimizations", "Мелкие оптимизации рендера" },
            new[] { "cloth-config", "Cloth Config", "Библиотека настроек для других модов" },
            new[] { "modmenu", "Mod Menu", "Список модов прямо в игре" },
            new[] { "fastquit", "FastQuit", "Выход из мира без ожидания сохранения" },
            new[] { "bettertab", "Better Tab", "Список игроков" },
            new[] { "yet_another_config_lib_v3", "YACL", "Библиотека настроек" } };
        // зависимости: ребёнок -> родитель
        static readonly string[][] Deps = { new[] { "iris", "sodium" }, new[] { "sodium-extra", "sodium" }, new[] { "reeses", "sodium" }, new[] { "fastquit", "cloth-config" }, new[] { "moreculling", "cloth-config" }, new[] { "bettertab", "yet_another_config_lib_v3" } };

        public static string Key(string file)
        {
            string l = file.ToLowerInvariant();
            foreach (var k in Known) if (l.StartsWith(k[0])) return k[0];
            return l;
        }
        public static string Name(string file)
        {
            string l = file.ToLowerInvariant();
            foreach (var k in Known) if (l.StartsWith(k[0])) return k[1];
            string n = Path.GetFileNameWithoutExtension(file);
            var m = Regex.Match(n, @"^(.*?)[-_+ ]*(?:fabric[-_+]?)?(?:mc)?\d");
            if (m.Success && m.Groups[1].Value.Length > 1) n = m.Groups[1].Value;
            n = n.Replace('-', ' ').Replace('_', ' ').Trim();
            return n.Length > 0 ? char.ToUpperInvariant(n[0]) + n.Substring(1) : file;
        }
        public static string Desc(string file)
        {
            string l = file.ToLowerInvariant();
            foreach (var k in Known) if (l.StartsWith(k[0])) return k[2];
            return "Встроенный мод Montana";
        }
        public static void Toggle(List<string> all, string file)
        {
            lock (ModSync.Off)
            {
                bool turnOn = ModSync.Off.Contains(file);
                var pending = new Queue<string>(); var seen = new HashSet<string>(); pending.Enqueue(file);
                while (pending.Count > 0)
                {
                    string next = pending.Dequeue(); if (!seen.Add(next)) continue;
                    if (!ModSync.Required(next)) { if (turnOn) ModSync.Off.Remove(next); else ModSync.Off.Add(next); }
                    foreach (var d in Deps)
                        if (turnOn ? d[0] == Key(next) : d[1] == Key(next))
                            foreach (var candidate in all) if (Key(candidate) == (turnOn ? d[1] : d[0])) pending.Enqueue(candidate);
                }
            }
        }
    }

    class ModList : Fx
    {
        public List<string> All = new List<string>();
        public string Filter = "";
        public event Action Changed;
        List<string> view = new List<string>();
        float scroll; int hot = -1;
        const int RowH = 70, Gap = 8;
        public ModList() { BackColor = Theme.Bg; }
        public void Reload() { All = ModSync.Bundled(); Apply(); }
        public void Apply()
        {
            string f = (Filter ?? "").Trim().ToLowerInvariant();
            view = All.Where(m => f.Length == 0 || ModInfo.Name(m).ToLowerInvariant().Contains(f) || m.ToLowerInvariant().Contains(f)).ToList();
            Clamp(); Invalidate();
        }
        float MaxScroll { get { return Math.Max(0, view.Count * (RowH + Gap) - Gap - Height); } }
        void Clamp() { scroll = Math.Max(0, Math.Min(MaxScroll, scroll)); }
        int At(Point p) { int i = (int)((p.Y + scroll) / (RowH + Gap)); return i >= 0 && i < view.Count && (p.Y + scroll) - i * (RowH + Gap) < RowH ? i : -1; }
        protected override void OnMouseWheel(MouseEventArgs e) { scroll -= e.Delta * 0.6f; Clamp(); Invalidate(); base.OnMouseWheel(e); }
        protected override void OnMouseEnter(EventArgs e) { Focus(); base.OnMouseEnter(e); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            int h = At(e.Location);
            if (h != hot) { hot = h; Cursor = h >= 0 && !ModSync.Required(view[h]) ? Cursors.Hand : Cursors.Default; Invalidate(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { hot = -1; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            int i = At(e.Location);
            if (i >= 0 && !ModSync.Required(view[i])) { ModInfo.Toggle(All, view[i]); Invalidate(); if (Changed != null) Changed(); }
            base.OnMouseClick(e);
        }
        protected override void OnResize(EventArgs e) { base.OnResize(e); Clamp(); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            if (view.Count == 0) { Fnt.Text(g, All.Count == 0 ? "В эту сборку моды не встроены" : "Ничего не нашлось", Fnt.Body, Theme.Dim, new RectangleF(0, 20, Width, 30), Ui.Center); return; }
            float wList = Width - (MaxScroll > 0 ? 14 : 0);
            for (int i = 0; i < view.Count; i++)
            {
                float y = i * (RowH + Gap) - scroll;
                if (y > Height || y + RowH < 0) continue;
                string m = view[i];
                bool req = ModSync.Required(m), on = req || !ModSync.Off.Contains(m);
                var r = new RectangleF(0.5f, y + 0.5f, wList - 1.5f, RowH - 1);
                Fnt.Card(g, r, 12, i == hot && !req ? Theme.Card2 : Theme.Card);
                string nm = ModInfo.Name(m);
                var tile = new RectangleF(14, y + 13, 44, 44);
                int hsh = nm.GetHashCode() & int.MaxValue;
                Color c1 = req ? Theme.A1 : Color.FromArgb(40 + hsh % 60, 70 + (hsh >> 3) % 90, 120 + (hsh >> 5) % 110);
                using (var p = Ui.Round(tile, 10)) using (var b = new LinearGradientBrush(tile, c1, Ui.Mix(c1, Theme.A2, 0.5f), 45f)) g.FillPath(b, p);
                if (ModInfo.Key(m) == "montana") Logo.Draw(g, tile.X + (44 - Logo.Width(16)) / 2, tile.Y + 14, 16);
                else Fnt.Text(g, nm.Substring(0, Math.Min(2, nm.Length)).ToUpperInvariant(), Fnt.H3, Color.White, tile, Ui.Center);
                Fnt.Text(g, nm, Fnt.H3, on ? Theme.Text : Theme.Dim, new RectangleF(72, y + 14, wList - 260, 22), Ui.Left);
                Fnt.Text(g, ModInfo.Desc(m), Fnt.Small, Theme.Dim, new RectangleF(72, y + 36, wList - 260, 20), Ui.Left);
                if (req)
                {
                    string t = "ОБЯЗАТЕЛЬНЫЙ";
                    var br = new RectangleF(wList - 140, y + 24, 120, 22);
                    using (var p = Ui.Round(br, 11)) using (var b = new SolidBrush(Ui.Alpha(Theme.A1, 45))) g.FillPath(b, p);
                    Fnt.Text(g, t, Fnt.Tiny, Theme.A2, br, Ui.Center);
                }
                else
                {
                    var sw = new RectangleF(wList - 70, y + 23, 46, 24);
                    using (var p = Ui.Round(sw, 12))
                    {
                        if (on) using (var b = new LinearGradientBrush(sw, Theme.A1, Theme.A2, 0f)) g.FillPath(b, p);
                        else using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                    }
                    using (var b = new SolidBrush(Color.White)) g.FillEllipse(b, on ? sw.Right - 21 : sw.X + 3, sw.Y + 3, 18, 18);
                }
            }
            if (MaxScroll > 0)
            {
                float total = view.Count * (RowH + Gap), th = Math.Max(30, Height * Height / total), ty = scroll / MaxScroll * (Height - th);
                using (var p = Ui.Round(new RectangleF(Width - 6, ty, 5, th), 2.5f)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
            }
        }
    }

    class ModsPage : BufferedPanel
    {
        public readonly ModList List = new ModList();
        readonly FxInput search = new FxInput();
        public ModsPage()
        {
            BackColor = Theme.Bg;
            search.Glyph = Glyphs.Search; search.Placeholder = "Поиск мода"; search.BackColor = Theme.Bg; search.Height = 40;
            search.Box.TextChanged += (s, e) => { List.Filter = search.Box.Text; List.Apply(); };
            Controls.Add(search); Controls.Add(List);
        }
        protected override void OnLayout(LayoutEventArgs e)
        {
            base.OnLayout(e);
            search.Bounds = new Rectangle(Width - 24 - 280, 26, 280, 40);
            List.Bounds = new Rectangle(24, 88, Width - 48, Height - 88 - 50);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g);
            Fnt.Text(g, "Моды", Fnt.H1, Theme.Text, new RectangleF(24, 18, 400, 30), Ui.Left);
            int on = List.All.Count(m => ModSync.Required(m) || !ModSync.Off.Contains(m));
            Fnt.Text(g, "Всё уже встроено в Montana — включай и выключай одним кликом · включено " + on + " из " + List.All.Count, Fnt.Small, Theme.Dim, new RectangleF(24, 50, Width - 340, 20), Ui.Left);
            Fnt.Text(g, "Изменения применятся при следующем запуске игры", Fnt.Small, Theme.Dim, new RectangleF(24, Height - 40, Width - 48, 24), Ui.Left);
        }
    }

    // ---------- окна поверх лаунчера (с размытым фоном, как у Lunar) ----------

    class Overlay : Fx
    {
        Bitmap shot;
        protected RectangleF Card;
        protected bool Blur = true;
        public bool Dismissable = true;
        public event Action Closed;
        bool closed;

        public void Open(Form f)
        {
            int w = Math.Max(1, f.ClientSize.Width), h = Math.Max(1, f.ClientSize.Height);
            var raw = new Bitmap(w, h);
            try { f.DrawToBitmap(raw, new Rectangle(0, 0, w, h)); } catch { }
            if (Blur)
            {
                shot = new Bitmap(w, h);
                using (var small = new Bitmap(Math.Max(1, w / 12), Math.Max(1, h / 12)))
                {
                    using (var g = Graphics.FromImage(small)) { g.InterpolationMode = InterpolationMode.HighQualityBilinear; g.DrawImage(raw, new Rectangle(0, 0, small.Width, small.Height)); }
                    using (var g = Graphics.FromImage(shot))
                    {
                        g.InterpolationMode = InterpolationMode.HighQualityBilinear; g.PixelOffsetMode = PixelOffsetMode.Half;
                        g.DrawImage(small, new Rectangle(0, 0, w, h));
                        using (var b = new SolidBrush(Color.FromArgb(150, 5, 6, 9))) g.FillRectangle(b, 0, 0, w, h);
                    }
                }
                raw.Dispose();
            }
            else shot = raw;
            Bounds = new Rectangle(0, 0, w, h);
            Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right | AnchorStyles.Bottom;
            f.Controls.Add(this);
            BringToFront();
            Arrange();
            Focus();
        }

        public void Close()
        {
            if (closed) return;
            closed = true;
            if (Parent != null) Parent.Controls.Remove(this);
            if (Closed != null) Closed();
            Dispose();
        }
        protected virtual void Arrange() { }
        protected virtual void PaintCard(Graphics g) { }
        protected override void OnResize(EventArgs e) { base.OnResize(e); if (shot != null) { Arrange(); Invalidate(); } }
        protected override void OnMouseDown(MouseEventArgs e)
        {
            if (Dismissable && !Card.Contains(e.Location)) { Close(); return; }
            base.OnMouseDown(e);
        }
        protected override void Dispose(bool disposing) { if (disposing && shot != null) { shot.Dispose(); shot = null; } base.Dispose(disposing); }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics;
            if (shot != null) { g.InterpolationMode = InterpolationMode.Low; g.DrawImage(shot, new Rectangle(0, 0, Width, Height)); }
            Ui.Hq(g);
            for (int i = 4; i >= 1; i--)
                using (var p = Ui.Round(RectangleF.Inflate(Card, i * 4, i * 4), 16 + i * 4)) using (var b = new SolidBrush(Color.FromArgb(Blur ? 16 : 22, 0, 0, 0))) g.FillPath(b, p);
            using (var p = Ui.Round(Card, 16))
            {
                using (var b = new SolidBrush(Theme.Card)) g.FillPath(b, p);
                using (var pen = new Pen(Theme.Line)) g.DrawPath(pen, p);
            }
            PaintCard(g);
        }
        protected static FxButton Button(string text, string glyph, bool primary)
        {
            var b = new FxButton(); b.Text = text; b.Glyph = glyph; b.Primary = primary; b.BackColor = Theme.Card; b.Size = new Size(200, 42);
            return b;
        }
    }

    // Список аккаунтов (в настройках)
    class AccountList : Fx
    {
        public event Action Changed;
        int hot = -1; bool hotDel;
        const int RowH = 60;
        public AccountList() { BackColor = Theme.Card; }
        RectangleF Del(int i) { return new RectangleF(Width - 46, i * RowH + 14, 32, 32); }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            int h = e.Y / RowH; if (h >= Accounts.All.Count) h = -1;
            bool d = h >= 0 && Del(h).Contains(e.Location);
            if (h != hot || d != hotDel) { hot = h; hotDel = d; Cursor = h >= 0 ? Cursors.Hand : Cursors.Default; Invalidate(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseLeave(EventArgs e) { hot = -1; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            int i = e.Y / RowH;
            if (i >= 0 && i < Accounts.All.Count)
            {
                if (Del(i).Contains(e.Location))
                {
                    try { Accounts.Remove(Accounts.All[i]); }
                    catch (Exception ex) { MessageBox.Show(this, ex.Message, "Montana Launcher", MessageBoxButtons.OK, MessageBoxIcon.Warning); return; }
                }
                else { Accounts.Selected = i; Accounts.Save(); }
                Invalidate(); if (Changed != null) Changed();
            }
            base.OnMouseClick(e);
        }
        protected override void OnPaint(PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g); g.Clear(BackColor);
            if (Accounts.All.Count == 0) { Fnt.Text(g, "Пока нет аккаунтов — войди через Microsoft или добавь ник", Fnt.Body, Theme.Dim, new RectangleF(0, 0, Width, 50), Ui.Left); return; }
            for (int i = 0; i < Accounts.All.Count; i++)
            {
                var a = Accounts.All[i]; bool sel = i == Accounts.Selected;
                var r = new RectangleF(0.5f, i * RowH + 0.5f, Width - 1.5f, RowH - 7);
                using (var p = Ui.Round(r, 11))
                {
                    using (var b = new SolidBrush(i == hot ? Theme.Card2 : Ui.Mix(Theme.Card, Theme.Card2, 0.5f))) g.FillPath(b, p);
                    using (var pen = new Pen(sel ? Ui.Alpha(Theme.A1, 160) : Theme.Line)) g.DrawPath(pen, p);
                }
                Avatar.Draw(g, a, new RectangleF(10, r.Y + 8, 37, 37), 8);
                Fnt.Text(g, a.Name, Fnt.H3, Theme.Text, new RectangleF(58, r.Y + 7, Width - 200, 22), Ui.Left);
                Fnt.Text(g, a.IsMs ? "Microsoft · лицензия" : "По нику · офлайн", Fnt.Small, Theme.Dim, new RectangleF(58, r.Y + 28, Width - 200, 18), Ui.Left);
                if (sel)
                {
                    var br = new RectangleF(Width - 150, r.Y + 15, 90, 22);
                    using (var p = Ui.Round(br, 11)) using (var b = new SolidBrush(Ui.Alpha(Theme.A1, 45))) g.FillPath(b, p);
                    Fnt.Text(g, "ВЫБРАН", Fnt.Tiny, Theme.A2, br, Ui.Center);
                }
                if (i == hot)
                {
                    var d = Del(i);
                    if (hotDel) using (var p = Ui.Round(d, 8)) using (var b = new SolidBrush(Ui.Alpha(Theme.Red, 40))) g.FillPath(b, p);
                    Fnt.Text(g, Glyphs.Delete, Fnt.Icon, hotDel ? Theme.Red : Theme.Dim, d, Ui.Center);
                }
            }
        }
    }

    class SettingsOverlay : Overlay
    {
        public const int Game = 0, Key = 1, Accs = 2, Launcher = 3, Storage = 4;
        static readonly string[] Names = { "Игра", "", "Аккаунты", "Лаунчер", "Хранилище" };
        static readonly int[] VisibleCats = { Game, Accs, Launcher, Storage };
        static readonly string[] Icons = { Glyphs.Game, Glyphs.Key, Glyphs.User, Glyphs.Brush, Glyphs.Folder };
        readonly Settings S;
        int cat, hotCat = -1; bool hotX;
        public event Action RepairRequested, MsRequested, NickRequested, Changed;
        readonly FxSlider ram = new FxSlider();
        readonly FxToggle hide = new FxToggle(), anim = new FxToggle(), snow = new FxToggle(), smooth = new FxToggle(), winter = new FxToggle(), fullscreen = new FxToggle();
        readonly FxButton resolution = Button("", Glyphs.Game, false);
        readonly FxButton repair, check, paste, ms, nick, oGame, oLogs, oShots, oCache, ownWallpaper, defaultWallpaper;
        readonly FxInput key = new FxInput();
        readonly AccountList accs = new AccountList();
        string keyMsg = ""; Color keyColor = Theme.Dim; bool keyOk;
        readonly List<Control>[] groups = new List<Control>[5];

        public SettingsOverlay(Settings s, int startCat)
        {
            S = s; cat = startCat;
            for (int i = 0; i < 5; i++) groups[i] = new List<Control>();
            ram.Min = 1024; ram.Max = SysInfo.MaxRamMb(); ram.Step = 512; ram.Value = S.Ram > 0 ? S.Ram : SysInfo.DefaultRamMb();
            ram.ValueChanged += (o, e) => { S.Ram = ram.Value; S.Save(); Invalidate(); Fire(); };
            Toggle(hide, "Скрывать лаунчер, пока идёт игра", S.HideOnPlay, v => S.HideOnPlay = v, Game);
            repair = Button("Проверить и починить файлы игры", Glyphs.Refresh, false); repair.Width = 330;
            repair.Click += (o, e) => { if (RepairRequested != null) RepairRequested(); };
            Add(ram, Game); Add(repair, Game);
            resolution.Text = S.WindowWidth + " × " + S.WindowHeight;
            resolution.Click += (o, e) =>
            {
                int[] ws = { 854, 1280, 1600, 1920, 2560 }, hs = { 480, 720, 900, 1080, 1440 };
                int index = Array.IndexOf(ws, S.WindowWidth); index = (index + 1) % ws.Length;
                S.WindowWidth = ws[index]; S.WindowHeight = hs[index]; resolution.Text = S.WindowWidth + " × " + S.WindowHeight;
                S.Save(); resolution.Invalidate(); Fire();
            };
            Add(resolution, Game); Toggle(fullscreen, "Полноэкранный режим", S.Fullscreen, v => S.Fullscreen = v, Game);

            key.Glyph = Glyphs.Key; key.Placeholder = "Вставь сюда ключ"; key.BackColor = Theme.Card; key.Box.Text = S.Key ?? "";
            key.Box.KeyDown += (o, e) => { if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; DoCheck(); } };
            check = Button("Проверить", Glyphs.Check, true); check.Width = 170; check.Click += (o, e) => DoCheck();
            paste = Button("Вставить и проверить", Glyphs.Paste, false); paste.Width = 240;
            paste.Click += (o, e) => { try { if (Clipboard.ContainsText()) key.Box.Text = Clipboard.GetText(); } catch { } DoCheck(); };
            Add(key, Key); Add(check, Key); Add(paste, Key);
            if (!string.IsNullOrWhiteSpace(S.Key)) ShowKey(LicenseKey.Check(S.Key));
            else { keyMsg = Cfg.NeedsKey ? "Ключ ещё не введён" : "Этой сборке ключ не нужен"; keyColor = Theme.Dim; }

            accs.Changed += Fire;
            ms = Button("Войти через Microsoft", Glyphs.Globe, true); ms.Width = 250; ms.Click += (o, e) => { if (MsRequested != null) MsRequested(); };
            nick = Button("Добавить по нику", Glyphs.Add, false); nick.Width = 210; nick.Click += (o, e) => { if (NickRequested != null) NickRequested(); };
            Add(accs, Accs); Add(ms, Accs); Add(nick, Accs);

            ownWallpaper = Button("Свои обои…", Glyphs.Brush, false);
            ownWallpaper.Click += (o, e) => {
                using (var dialog = new OpenFileDialog { Filter = "Изображения PNG/JPEG|*.png;*.jpg;*.jpeg", CheckFileExists = true })
                {
                    if (dialog.ShowDialog(this) != DialogResult.OK) return;
                    string temp = null;
                    try {
                        if (new FileInfo(dialog.FileName).Length > 16L * 1024 * 1024) throw new IOException("Файл должен быть не больше 16 МиБ.");
                        Directory.CreateDirectory(Cfg.Root); temp = Path.Combine(Cfg.Root, "wallpaper-" + Guid.NewGuid().ToString("N") + ".tmp");
                        using (var image = Image.FromFile(dialog.FileName)) {
                            if (image.Width > 4096 || image.Height > 4096) throw new IOException("Максимальный размер: 4096×4096.");
                            using (var bitmap = new Bitmap(image)) bitmap.Save(temp, System.Drawing.Imaging.ImageFormat.Png);
                        }
                        if (new FileInfo(temp).Length > 16L * 1024 * 1024) throw new IOException("PNG после импорта превышает 16 МиБ.");
                        File.Copy(temp, Path.Combine(Cfg.Root, "wallpaper.png"), true); S.CustomWallpaper = true; S.Save(); Fire();
                    } catch (Exception ex) { MessageBox.Show(this, ex.Message, "Свои обои", MessageBoxButtons.OK, MessageBoxIcon.Warning); }
                    finally { if (temp != null && File.Exists(temp)) try { File.Delete(temp); } catch { } }
                }
            };
            defaultWallpaper = Button("Зимняя деревня Minecraft", Glyphs.Brush, false);
            defaultWallpaper.Click += (o, e) => { S.Winter = true; S.CustomWallpaper = false; S.Save(); Fire(); };
            Add(ownWallpaper, Launcher); Add(defaultWallpaper, Launcher);
            Toggle(anim, "Анимации фона", S.Anim, v => S.Anim = v, Launcher);
            Toggle(snow, "Снегопад", S.Snow, v => S.Snow = v, Launcher);
            Toggle(smooth, "Плавные эффекты (до 60 FPS)", S.Smooth, v => S.Smooth = v, Launcher);

            oGame = Button("Папка игры", Glyphs.Folder, false); oGame.Click += (o, e) => Fnt.Open(Cfg.GameDir);
            oLogs = Button("Логи", Glyphs.Doc, false); oLogs.Click += (o, e) => Fnt.Open(Path.Combine(Cfg.GameDir, "logs"));
            oShots = Button("Скриншоты", Glyphs.Brush, false); oShots.Click += (o, e) => Fnt.Open(Path.Combine(Cfg.GameDir, "screenshots"));
            oCache = Button("Очистить кэш лаунчера", Glyphs.Delete, false);
            oCache.Click += (o, e) => { try { if (Directory.Exists(Cfg.Cache)) Directory.Delete(Cfg.Cache, true); oCache.Text = "Кэш очищен ✓"; oCache.Invalidate(); } catch { } };
            Add(oGame, Storage); Add(oLogs, Storage); Add(oShots, Storage); Add(oCache, Storage);
            Show(cat);
        }

        void Fire() { if (Changed != null) Changed(); }
        void Add(Control c, int group) { if (c.BackColor != Theme.Card) c.BackColor = Theme.Card; groups[group].Add(c); Controls.Add(c); }
        void Toggle(FxToggle t, string text, bool value, Action<bool> set, int group)
        {
            t.Text = text; t.Checked = value; t.BackColor = Theme.Card;
            t.Changed += (o, e) => { set(t.Checked); S.Save(); Fire(); };
            Add(t, group);
        }
        void Show(int c)
        {
            if(c==Key)c=Game;
            cat = c;
            for (int i = 0; i < 5; i++) foreach (var ctl in groups[i]) ctl.Visible = i == c;
            Arrange(); Invalidate();
            if (c == Key) key.Box.Focus();
            if (c == Game) repair.Focus();
        }
        public void ShowKey(KeyResult r)
        {
            keyOk = r.Ok; keyMsg = r.Message; keyColor = r.Ok ? Theme.Green : Theme.Red; Invalidate();
        }
        void DoCheck()
        {
            var r = LicenseKey.Check(key.Box.Text);
            if (r.Ok)
            {
                try
                {
                    LicenseKey.Install(r.Clean);
                    S.Key = r.Clean; S.Save(); key.Box.Text = r.Clean;
                }
                catch (Exception ex) { r.Ok = false; r.Message = "Ключ действителен, но не удалось сохранить файл игры: " + ex.Message; }
            }
            ShowKey(r); Fire();
        }

        float X0 { get { return Card.X + 250; } }
        float CW { get { return Card.Right - 32 - X0; } }
        float Y0 { get { return Card.Y + 82; } }
        RectangleF CatRect(int i) { return new RectangleF(Card.X + 14, Card.Y + 74 + Array.IndexOf(VisibleCats, i) * 48, 210, 38); }
        RectangleF XRect { get { return new RectangleF(Card.Right - 46, Card.Y + 16, 30, 30); } }

        protected override void Arrange()
        {
            float w = Math.Min(920, Width - 48), h = Math.Min(590, Height - 32);
            Card = new RectangleF((Width - w) / 2f, (Height - h) / 2f, w, h);
            int x = (int)X0, cw = (int)CW, y = (int)Y0;
            ram.Bounds = new Rectangle(x, y + 30, cw, 28);
            resolution.Bounds = new Rectangle(x, y + 120, Math.Min(cw, 230), 40);
            fullscreen.Bounds = new Rectangle(x, y + 178, cw, 32);
            hide.Bounds = new Rectangle(x, y + 226, cw, 32);
            repair.Location = new Point(x, y + 288);
            key.Bounds = new Rectangle(x, y + 52, cw, 46);
            check.Location = new Point(x, y + 112); paste.Location = new Point(x + 182, y + 112);
            accs.Bounds = new Rectangle(x, y, cw, Math.Max(60, (int)(Card.Bottom - 90 - y)));
            ms.Bounds = new Rectangle(x, (int)Card.Bottom - 70, (cw - 12) / 2, 42); nick.Bounds = new Rectangle(x + (cw + 12) / 2, (int)Card.Bottom - 70, (cw - 12) / 2, 42);
            winter.Bounds = new Rectangle(x, y, cw, 32); anim.Bounds = new Rectangle(x, y + 48, cw, 32); snow.Bounds = new Rectangle(x, y + 96, cw, 32); smooth.Bounds = new Rectangle(x, y + 144, cw, 32);
            ownWallpaper.Bounds = new Rectangle(x, y + 196, (cw - 12) / 2, 40); defaultWallpaper.Bounds = new Rectangle(x + (cw + 12) / 2, y + 196, (cw - 12) / 2, 40);
            int bw = (cw - 12) / 2;
            oGame.Bounds = new Rectangle(x, y + 44, bw, 44); oLogs.Bounds = new Rectangle(x + bw + 12, y + 44, bw, 44);
            oShots.Bounds = new Rectangle(x, y + 100, bw, 44); oCache.Bounds = new Rectangle(x + bw + 12, y + 100, bw, 44);
        }

        protected override void OnMouseMove(MouseEventArgs e)
        {
            int h = -1; foreach (int i in VisibleCats) if (CatRect(i).Contains(e.Location)) h = i;
            bool x = XRect.Contains(e.Location);
            if (h != hotCat || x != hotX) { hotCat = h; hotX = x; Cursor = h >= 0 || x ? Cursors.Hand : Cursors.Default; Invalidate(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            if (XRect.Contains(e.Location)) { Close(); return; }
            foreach (int i in VisibleCats) if (CatRect(i).Contains(e.Location)) { Show(i); break; }
            base.OnMouseClick(e);
        }

        protected override void PaintCard(Graphics g)
        {
            // левая колонка
            var left = new RectangleF(Card.X, Card.Y, 238, Card.Height);
            using (var p = Ui.Round(left, 16)) using (var b = new SolidBrush(Ui.Mix(Theme.Card, Theme.Side, 0.45f))) g.FillPath(b, p);
            using (var pen = new Pen(Theme.Line)) g.DrawLine(pen, left.Right, Card.Y + 1, left.Right, Card.Bottom - 1);
            Logo.Draw(g, Card.X + 22, Card.Y + 28, 15);
            Fnt.Text(g, "Настройки", Fnt.H2, Theme.Text, new RectangleF(Card.X + 54, Card.Y + 20, 170, 30), Ui.Left);
            foreach (int i in VisibleCats)
            {
                var r = CatRect(i); bool sel = i == cat;
                if (sel || i == hotCat)
                    using (var p = Ui.Round(r, 10))
                    {
                        if (sel) using (var b = new LinearGradientBrush(r, Ui.Alpha(Theme.A1, 70), Ui.Alpha(Theme.A2, 25), 0f)) g.FillPath(b, p);
                        else using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                    }
                Fnt.Text(g, Icons[i], Fnt.Icon, sel ? Theme.A2 : Theme.Dim, new RectangleF(r.X + 6, r.Y, 30, r.Height), Ui.Center);
                Fnt.Text(g, Names[i], Fnt.H3, sel ? Color.White : Theme.Text, new RectangleF(r.X + 42, r.Y, r.Width - 46, r.Height), Ui.Left);
            }
            Fnt.Text(g, Cfg.Brand + " " + Cfg.LauncherVersion, Fnt.Small, Theme.Dim, new RectangleF(Card.X + 22, Card.Bottom - 34, 200, 20), Ui.Left);
            // заголовок и крестик
            Fnt.Text(g, Names[cat], Fnt.H1, Theme.Text, new RectangleF(X0, Card.Y + 22, CW, 34), Ui.Left);
            var xr = XRect;
            if (hotX) using (var p = Ui.Round(xr, 8)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
            Fnt.Text(g, Glyphs.Close, Theme.InlineIcon(9f), hotX ? Color.White : Theme.Dim, xr, Ui.Center);
            float x = X0, y = Y0, cw = CW;
            if (cat == Game)
            {
                Fnt.Text(g, "Выделенная память", Fnt.H3, Theme.Text, new RectangleF(x, y, cw, 24), Ui.Left);
                string v = (ram.Value / 1024.0).ToString("0.#") + " ГБ";
                using (var f = Theme.Semi(11f)) using (var b = new LinearGradientBrush(new RectangleF(x + cw - 120, y, 120, 24), Theme.A1, Theme.A2, 0f))
                using (var sf = new StringFormat { Alignment = StringAlignment.Far, LineAlignment = StringAlignment.Center }) g.DrawString(v, f, b, new RectangleF(x, y, cw, 24), sf);
                Fnt.Text(g, "Рекомендуем " + (SysInfo.DefaultRamMb() / 1024.0).ToString("0.#") + " ГБ · всего в ПК " + (SysInfo.TotalRamMb() / 1024.0).ToString("0.#") + " ГБ", Fnt.Small, Theme.Dim, new RectangleF(x, y + 62, cw, 20), Ui.Left);
                using (var pen = new Pen(Theme.Line)) g.DrawLine(pen, x, y + 96, x + cw, y + 96);
                Fnt.Text(g, "Разрешение окна · нажми, чтобы выбрать", Fnt.Small, Theme.Dim, new RectangleF(x, y + 96, cw, 20), Ui.Left);
                Fnt.Text(g, "Проверка восстановит игру и Montana, не затрагивая миры.", Fnt.Small, Theme.Dim, new RectangleF(x, y + 340, cw, 20), Ui.Left);
            }
            else if (cat == Key)
            {
                Fnt.Text(g, "Вставь ключ, который выдал владелец Montana, и нажми «Проверить» — и всё. Можно вставить даже сообщение целиком: лаунчер сам найдёт в нём ключ.", Fnt.Body, Theme.Dim, new RectangleF(x, y - 4, cw, 46), null);
                if (keyMsg.Length > 0)
                {
                    var r = new RectangleF(x, y + 172, cw, 58);
                    using (var p = Ui.Round(r, 12))
                    {
                        using (var b = new SolidBrush(Ui.Alpha(keyColor, 26))) g.FillPath(b, p);
                        using (var pen = new Pen(Ui.Alpha(keyColor, 110))) g.DrawPath(pen, p);
                    }
                    Fnt.Text(g, keyOk ? Glyphs.Check : (keyColor == Theme.Red ? Glyphs.Close : Glyphs.Key), Fnt.IconBig, keyColor, new RectangleF(r.X + 8, r.Y, 44, r.Height), Ui.Center);
                    Fnt.Text(g, keyOk ? "Ключ подтверждён" : (keyColor == Theme.Red ? "Ключ не принят" : "Ключ"), Fnt.H3, Theme.Text, new RectangleF(r.X + 56, r.Y + 8, r.Width - 66, 22), Ui.Left);
                    Fnt.Text(g, keyMsg, Fnt.Small, Theme.Dim, new RectangleF(r.X + 56, r.Y + 29, r.Width - 66, 20), Ui.Left);
                }
            }
            else if (cat == Storage)
            {
                Fnt.Text(g, "Игра хранится отдельно от обычного Minecraft: " + Cfg.Root, Fnt.Small, Theme.Dim, new RectangleF(x, y, cw, 36), null);
            }
        }
    }

    // Меню аккаунта под плашкой сверху
    class AccountMenu : Overlay
    {
        public Point AnchorRight;
        public event Action MsRequested, NickRequested, ManageRequested, Changed;
        int hot = -1;
        const int RowH = 50, ActH = 40;
        public AccountMenu() { Blur = false; }
        int N { get { return Accounts.All.Count; } }
        protected override void Arrange()
        {
            float h = 14 + N * RowH + (N > 0 ? 12 : 0) + 3 * ActH + 10;
            Card = new RectangleF(AnchorRight.X - 300, AnchorRight.Y + 6, 300, h);
        }
        RectangleF Row(int i)
        {
            if (i < N) return new RectangleF(Card.X + 8, Card.Y + 8 + i * RowH, Card.Width - 16, RowH - 4);
            float y = Card.Y + 8 + N * RowH + (N > 0 ? 12 : 0) + (i - N) * ActH;
            return new RectangleF(Card.X + 8, y, Card.Width - 16, ActH - 4);
        }
        protected override void OnMouseMove(MouseEventArgs e)
        {
            int h = -1; for (int i = 0; i < N + 3; i++) if (Row(i).Contains(e.Location)) h = i;
            if (h != hot) { hot = h; Cursor = h >= 0 ? Cursors.Hand : Cursors.Default; Invalidate(); }
            base.OnMouseMove(e);
        }
        protected override void OnMouseClick(MouseEventArgs e)
        {
            for (int i = 0; i < N + 3; i++)
                if (Row(i).Contains(e.Location))
                {
                    Action act = null;
                    if (i < N) { Accounts.Selected = i; Accounts.Save(); act = Changed; }
                    else if (i == N) act = MsRequested; else if (i == N + 1) act = NickRequested; else act = ManageRequested;
                    Close(); if (act != null) act();
                    return;
                }
            base.OnMouseClick(e);
        }
        protected override void PaintCard(Graphics g)
        {
            for (int i = 0; i < N; i++)
            {
                var r = Row(i); var a = Accounts.All[i];
                if (i == hot) using (var p = Ui.Round(r, 9)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                Avatar.Draw(g, a, new RectangleF(r.X + 8, r.Y + 7, 32, 32), 7);
                Fnt.Text(g, a.Name, Fnt.H3, Theme.Text, new RectangleF(r.X + 50, r.Y + 4, r.Width - 90, 20), Ui.Left);
                Fnt.Text(g, a.IsMs ? "Microsoft" : "По нику", Fnt.Small, Theme.Dim, new RectangleF(r.X + 50, r.Y + 23, r.Width - 90, 18), Ui.Left);
                if (i == Accounts.Selected) Fnt.Text(g, Glyphs.Check, Fnt.Icon, Theme.A2, new RectangleF(r.Right - 36, r.Y, 30, r.Height), Ui.Center);
            }
            if (N > 0) { float y = Card.Y + 8 + N * RowH + 4; using (var pen = new Pen(Theme.Line)) g.DrawLine(pen, Card.X + 14, y, Card.Right - 14, y); }
            string[] t = { "Войти через Microsoft", "Добавить по нику", "Управление аккаунтами" };
            string[] gl = { Glyphs.Globe, Glyphs.Add, Glyphs.Gear };
            for (int k = 0; k < 3; k++)
            {
                var r = Row(N + k);
                if (N + k == hot) using (var p = Ui.Round(r, 9)) using (var b = new SolidBrush(Theme.Card2)) g.FillPath(b, p);
                Fnt.Text(g, gl[k], Fnt.Icon, k == 0 ? Theme.A2 : Theme.Dim, new RectangleF(r.X + 8, r.Y, 32, r.Height), Ui.Center);
                Fnt.Text(g, t[k], Fnt.H3, Theme.Text, new RectangleF(r.X + 50, r.Y, r.Width - 56, r.Height), Ui.Left);
            }
        }
    }

    // Вход через Microsoft: открываем браузер и ждём - лаунчер всё подтвердит сам.
    class MsLoginOverlay : Overlay
    {
        public event Action<Account> Done;
        readonly FxButton cancel, retry;
        readonly WTimer spin = new WTimer();
        readonly Stopwatch clock = Stopwatch.StartNew();
        volatile bool cancelled;
        string error = "", phase = "Открываем окно Microsoft…";
        public MsLoginOverlay()
        {
            Dismissable = false;
            cancel = Button("Отмена", null, false); cancel.Width = 150; cancel.Click += (o, e) => { cancelled = true; Close(); };
            retry = Button("Попробовать снова", Glyphs.Refresh, true); retry.Width = 230; retry.Visible = false; retry.Click += (o, e) => Start();
            Controls.Add(cancel); Controls.Add(retry);
            spin.Interval = 16; spin.Tick += (o, e) => Invalidate(new Rectangle((int)Card.X, (int)Card.Y + 120, (int)Card.Width, 90));
        }
        protected override void Dispose(bool disposing) { if (disposing) { cancelled = true; spin.Dispose(); } base.Dispose(disposing); }
        public void Start()
        {
            error = ""; phase = "Открываем окно Microsoft…"; retry.Visible = false; cancelled = false; clock.Restart(); spin.Start(); Arrange(); Invalidate();
            var th = new Thread(() =>
            {
                try
                {
                    var acc = MsAuth.LoginBrowser(() => cancelled, text =>
                    {
                        if (cancelled || IsDisposed || !IsHandleCreated) return;
                        try { BeginInvoke((Action)(() => { if (!IsDisposed) { phase = text; Invalidate(); } })); } catch { }
                    });
                    if (acc == null || cancelled) return;
                    BeginInvoke((Action)(() =>
                    {
                        if (cancelled || IsDisposed) return;
                        Accounts.AddOrUpdate(acc);
                        var f = FindForm();
                        if (f != null) { if (f.WindowState == FormWindowState.Minimized) f.WindowState = FormWindowState.Normal; f.TopMost = true; f.TopMost = false; f.Activate(); }
                        var h = Done; Close(); if (h != null) h(acc);
                    }));
                }
                catch (Exception ex)
                {
                    if (cancelled) return;
                    string msg = ex.Message;
                    try { BeginInvoke((Action)(() => { error = msg; spin.Stop(); retry.Visible = true; Arrange(); Invalidate(); })); } catch { }
                }
            });
            th.IsBackground = true; th.Start();
        }
        protected override void Arrange()
        {
            float w = 480, h = error.Length > 0 ? 340 : 320;
            Card = new RectangleF((Width - w) / 2f, (Height - h) / 2f, w, h);
            if (retry.Visible) { retry.Location = new Point((int)(Card.X + w / 2 - 195), (int)Card.Bottom - 66); cancel.Location = new Point(retry.Right + 10, retry.Top); }
            else cancel.Location = new Point((int)(Card.X + (w - cancel.Width) / 2), (int)Card.Bottom - 66);
        }
        protected override void PaintCard(Graphics g)
        {
            Logo.Draw(g, Card.X + (Card.Width - Logo.Width(18)) / 2, Card.Y + 30, 18);
            Fnt.Text(g, "Вход через Microsoft", Fnt.H1, Theme.Text, new RectangleF(Card.X, Card.Y + 58, Card.Width, 32), Ui.Center);
            if (error.Length == 0)
            {
                using (var sf = new StringFormat { Alignment = StringAlignment.Center })
                    Fnt.Text(g, "Войди в аккаунт в отдельном окне Microsoft.\nПосле входа профиль появится здесь автоматически.", Fnt.Body, Theme.Dim, new RectangleF(Card.X + 30, Card.Y + 94, Card.Width - 60, 44), sf);
                Spinner.Draw(g, new PointF(Card.X + Card.Width / 2, Card.Y + 178), 18, (float)clock.Elapsed.TotalSeconds);
                Fnt.Text(g, phase, Fnt.Small, Theme.Dim, new RectangleF(Card.X, Card.Y + 204, Card.Width, 20), Ui.Center);
            }
            else
            {
                var r = new RectangleF(Card.X + 30, Card.Y + 104, Card.Width - 60, 120);
                using (var p = Ui.Round(r, 12)) { using (var b = new SolidBrush(Ui.Alpha(Theme.Red, 24))) g.FillPath(b, p); using (var pen = new Pen(Ui.Alpha(Theme.Red, 100))) g.DrawPath(pen, p); }
                using (var sf = new StringFormat { Alignment = StringAlignment.Center, LineAlignment = StringAlignment.Center, Trimming = StringTrimming.EllipsisWord })
                    Fnt.Text(g, error, Fnt.Body, Theme.Text, RectangleF.Inflate(r, -14, -8), sf);
            }
        }
    }

    class NickOverlay : Overlay
    {
        public event Action<Account> Done;
        readonly FxInput input = new FxInput();
        readonly FxButton ok, cancel;
        string error = "";
        public NickOverlay()
        {
            input.Glyph = Glyphs.User; input.Placeholder = "Твой ник"; input.BackColor = Theme.Card; input.Box.MaxLength = 16;
            input.Box.KeyDown += (o, e) => { if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; Submit(); } };
            ok = Button("Добавить", Glyphs.Check, true); ok.Width = 170; ok.Click += (o, e) => Submit();
            cancel = Button("Отмена", null, false); cancel.Width = 130; cancel.Click += (o, e) => Close();
            Controls.Add(input); Controls.Add(ok); Controls.Add(cancel);
        }
        void Submit()
        {
            string n = input.Box.Text.Trim();
            if (!Regex.IsMatch(n, "^[A-Za-z0-9_]{3,16}$")) { error = "Ник: 3–16 символов, только латиница, цифры и _"; Invalidate(); return; }
            var a = Accounts.Offline(n);
            Accounts.AddOrUpdate(a);
            var h = Done; Close(); if (h != null) h(a);
        }
        protected override void Arrange()
        {
            float w = 440, h = 270;
            Card = new RectangleF((Width - w) / 2f, (Height - h) / 2f, w, h);
            input.Bounds = new Rectangle((int)Card.X + 30, (int)Card.Y + 96, (int)w - 60, 46);
            ok.Location = new Point((int)Card.X + 30, (int)Card.Bottom - 70);
            cancel.Location = new Point(ok.Right + 10, ok.Top);
            if (Visible && Parent != null) input.Box.Focus();
        }
        protected override void PaintCard(Graphics g)
        {
            Fnt.Text(g, "Вход по нику", Fnt.H1, Theme.Text, new RectangleF(Card.X + 30, Card.Y + 26, Card.Width - 60, 32), Ui.Left);
            Fnt.Text(g, "Офлайн-аккаунт для серверов без лицензии", Fnt.Small, Theme.Dim, new RectangleF(Card.X + 30, Card.Y + 60, Card.Width - 60, 20), Ui.Left);
            if (error.Length > 0) Fnt.Text(g, error, Fnt.Small, Theme.Red, new RectangleF(Card.X + 30, Card.Y + 148, Card.Width - 60, 20), Ui.Left);
        }
    }
}
